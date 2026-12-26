package com.autocare360.service;

import com.autocare360.dto.ReportDtos.*;
import com.autocare360.dto.ServiceDtos.ServiceRequestResponse;
import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.repository.*;
import com.autocare360.util.MoneyUtil;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final AppointmentRepository appointmentRepository;
    private final ServiceRequestRepository srRepository;
    private final ServiceRequestService srService;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final SparePartRepository partRepository;
    private final PartsUsageRepository partsUsageRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final MaintenanceReminderRepository reminderRepository;
    private final FeedbackRepository feedbackRepository;

    public ReportService(
            UserRepository userRepository,
            VehicleRepository vehicleRepository,
            AppointmentRepository appointmentRepository,
            ServiceRequestRepository srRepository,
            ServiceRequestService srService,
            MechanicProfileRepository mechanicProfileRepository,
            SparePartRepository partRepository,
            PartsUsageRepository partsUsageRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            MaintenanceReminderRepository reminderRepository,
            FeedbackRepository feedbackRepository
    ) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.appointmentRepository = appointmentRepository;
        this.srRepository = srRepository;
        this.srService = srService;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.partRepository = partRepository;
        this.partsUsageRepository = partsUsageRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.reminderRepository = reminderRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional(readOnly = true)
    public CustomerDashboardSummary getCustomerDashboard(Long customerId) {
        long vehicles = vehicleRepository.countByOwnerIdAndArchivedFalse(customerId);
        long upcomingAppts = appointmentRepository.countByCustomerIdAndStatusIn(
                customerId, EnumSet.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN));
        long activeSR = srRepository.countByCustomerIdAndStatusIn(customerId, EnumSet.of(
                ServiceRequestStatus.CREATED, ServiceRequestStatus.INSPECTION_IN_PROGRESS,
                ServiceRequestStatus.ESTIMATE_PENDING, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL,
                ServiceRequestStatus.APPROVED, ServiceRequestStatus.ASSIGNED,
                ServiceRequestStatus.IN_PROGRESS, ServiceRequestStatus.WAITING_FOR_PARTS,
                ServiceRequestStatus.SERVICE_COMPLETED, ServiceRequestStatus.QUALITY_CHECK,
                ServiceRequestStatus.READY_FOR_DELIVERY));
        long completed = srRepository.countByCustomerIdAndStatus(customerId, ServiceRequestStatus.DELIVERED);
        long pendingInvoices = invoiceRepository.countByCustomerIdAndPaymentStatusIn(
                customerId, EnumSet.of(PaymentStatus.UNPAID, PaymentStatus.PARTIALLY_PAID));
        long reminders = reminderRepository.countByCustomerIdAndStatusIn(
                customerId, EnumSet.of(ReminderStatus.UPCOMING, ReminderStatus.DUE, ReminderStatus.OVERDUE));

        List<ServiceRequestResponse> recent = srRepository
                .searchRequests(customerId, null, null, null, PageRequest.of(0, 5))
                .getContent().stream().map(srService::buildResponse).toList();

        return new CustomerDashboardSummary(vehicles, upcomingAppts, activeSR, completed, pendingInvoices, reminders, recent);
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummary getAdminDashboard() {
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);
        long totalVehicles = vehicleRepository.countByArchivedFalse();
        long todaysAppts = appointmentRepository.countByAppointmentDateAndStatusNotIn(
                LocalDate.now(ZONE), EnumSet.of(AppointmentStatus.CANCELLED, AppointmentStatus.REJECTED));

        List<ServiceRequest> allSr = srRepository.findAll();
        long activeSr = allSr.stream().filter(s -> s.getStatus() != ServiceRequestStatus.DELIVERED
                && s.getStatus() != ServiceRequestStatus.CANCELLED).count();
        long completedSr = allSr.stream().filter(s -> s.getStatus() == ServiceRequestStatus.DELIVERED).count();
        long pendingSr = allSr.stream().filter(s -> EnumSet.of(
                ServiceRequestStatus.CREATED, ServiceRequestStatus.INSPECTION_IN_PROGRESS,
                ServiceRequestStatus.ESTIMATE_PENDING, ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL)
                .contains(s.getStatus())).count();

        double avgHours = allSr.stream()
                .filter(s -> s.getActualStartTime() != null && s.getActualCompletionTime() != null)
                .mapToDouble(s -> Duration.between(s.getActualStartTime(), s.getActualCompletionTime()).toMinutes() / 60.0)
                .average().orElse(0.0);

        Instant monthStart = LocalDate.now(ZONE).withDayOfMonth(1).atStartOfDay(ZONE).toInstant();
        Instant now = Instant.now();
        BigDecimal monthlyRev = MoneyUtil.scale(paymentRepository.sumCompletedRevenueBetween(monthStart, now));
        BigDecimal outstanding = MoneyUtil.scale(invoiceRepository.sumOutstandingAmount());
        long availMechanics = mechanicProfileRepository.countByAvailableTrue();
        long lowStock = partRepository.countLowStockParts();
        double avgRating = round1(Optional.ofNullable(feedbackRepository.findAverageRating()).orElse(0.0));

        return new AdminDashboardSummary(
                totalCustomers, totalVehicles, todaysAppts, activeSr, completedSr, pendingSr,
                availMechanics, monthlyRev, outstanding, lowStock, avgRating, round1(avgHours)
        );
    }

    @Transactional(readOnly = true)
    public RevenueReport getRevenueReport(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now(ZONE).minusDays(29);
        LocalDate end = to != null ? to : LocalDate.now(ZONE);
        Instant startInstant = start.atStartOfDay(ZONE).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(ZONE).toInstant().minusNanos(1);

        List<Payment> payments = paymentRepository.findByPaidAtBetweenAndStatusOrderByPaidAtAsc(startInstant, endInstant, "COMPLETED");
        List<Invoice> invoices = invoiceRepository.findAll();

        Map<LocalDate, BigDecimal> collectedByDate = new TreeMap<>();
        for (Payment p : payments) {
            LocalDate d = p.getPaidAt().atZone(ZONE).toLocalDate();
            collectedByDate.merge(d, p.getAmount(), BigDecimal::add);
        }

        Map<LocalDate, BigDecimal> invoicedByDate = new TreeMap<>();
        BigDecimal totalInvoiced = BigDecimal.ZERO;
        Map<String, Long> statusDist = new LinkedHashMap<>();
        for (PaymentStatus ps : PaymentStatus.values()) {
            statusDist.put(ps.name(), 0L);
        }
        for (Invoice inv : invoices) {
            statusDist.merge(inv.getPaymentStatus().name(), 1L, Long::sum);
            if (!inv.getInvoiceDate().isBefore(start) && !inv.getInvoiceDate().isAfter(end)) {
                invoicedByDate.merge(inv.getInvoiceDate(), inv.getGrandTotal(), BigDecimal::add);
                totalInvoiced = totalInvoiced.add(inv.getGrandTotal());
            }
        }

        BigDecimal totalCollected = payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = MoneyUtil.scale(invoiceRepository.sumOutstandingAmount());

        Set<LocalDate> allDates = new TreeSet<>();
        allDates.addAll(collectedByDate.keySet());
        allDates.addAll(invoicedByDate.keySet());
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");

        List<RevenuePoint> series = allDates.stream()
                .map(d -> new RevenuePoint(
                        d.format(fmt),
                        MoneyUtil.scale(collectedByDate.getOrDefault(d, BigDecimal.ZERO)),
                        MoneyUtil.scale(invoicedByDate.getOrDefault(d, BigDecimal.ZERO))))
                .toList();

        return new RevenueReport(
                MoneyUtil.scale(totalCollected), MoneyUtil.scale(totalInvoiced), totalOutstanding, series, statusDist
        );
    }

    @Transactional(readOnly = true)
    public ServiceReport getServiceReport(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now(ZONE).minusDays(29);
        LocalDate end = to != null ? to : LocalDate.now(ZONE);

        List<ServiceRequest> allSr = srRepository.findAll().stream()
                .filter(sr -> {
                    LocalDate d = sr.getCreatedAt().atZone(ZONE).toLocalDate();
                    return !d.isBefore(start) && !d.isAfter(end);
                }).toList();

        Map<String, Long> byStatus = allSr.stream()
                .collect(Collectors.groupingBy(s -> s.getStatus().name(), LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> byType = allSr.stream()
                .collect(Collectors.groupingBy(s -> s.getServiceType().getName(), LinkedHashMap::new, Collectors.counting()));

        List<Appointment> appts = appointmentRepository.findByAppointmentDateBetween(start, end);
        Map<LocalDate, Long> apptByDate = appts.stream()
                .collect(Collectors.groupingBy(Appointment::getAppointmentDate, TreeMap::new, Collectors.counting()));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");

        return new ServiceReport(
                allSr.size(),
                byStatus.entrySet().stream().map(e -> new NameValuePoint(e.getKey(), e.getValue())).toList(),
                byType.entrySet().stream().map(e -> new NameValuePoint(e.getKey(), e.getValue())).toList(),
                apptByDate.entrySet().stream().map(e -> new NameValuePoint(e.getKey().format(fmt), e.getValue())).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<MechanicMetric> getMechanicReport() {
        List<ServiceRequest> allSr = srRepository.findAll();
        return mechanicProfileRepository.findAll().stream().map(p -> {
            Long uid = p.getUser().getId();
            long active = allSr.stream().filter(s -> s.getMechanic() != null && s.getMechanic().getId().equals(uid)
                    && ServiceRequestService.ACTIVE_JOB_STATUSES.contains(s.getStatus())).count();
            long done = allSr.stream().filter(s -> s.getMechanic() != null && s.getMechanic().getId().equals(uid)
                    && (s.getStatus() == ServiceRequestStatus.DELIVERED
                    || s.getStatus() == ServiceRequestStatus.SERVICE_COMPLETED
                    || s.getStatus() == ServiceRequestStatus.READY_FOR_DELIVERY)).count();
            return new MechanicMetric(p.getUser().getFullName(), p.getSpecialization().name(), active, done, p.isAvailable());
        }).toList();
    }

    @Transactional(readOnly = true)
    public InventoryReport getInventoryReport() {
        List<SparePart> parts = partRepository.findAll();
        long low = parts.stream().filter(p -> p.isActive() && p.getAvailableQuantity() <= p.getReorderLevel()).count();
        long out = parts.stream().filter(p -> p.isActive() && p.getAvailableQuantity() == 0).count();
        BigDecimal purchaseVal = parts.stream()
                .map(p -> p.getPurchasePrice().multiply(BigDecimal.valueOf(p.getAvailableQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal retailVal = parts.stream()
                .map(p -> p.getSellingPrice().multiply(BigDecimal.valueOf(p.getAvailableQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PartConsumptionPoint> top = partsUsageRepository.findMostConsumedParts().stream()
                .limit(10)
                .map(row -> new PartConsumptionPoint(
                        (Long) row[0], (String) row[1], (String) row[2], ((Number) row[3]).longValue()))
                .toList();

        return new InventoryReport(parts.size(), low, out, MoneyUtil.scale(purchaseVal), MoneyUtil.scale(retailVal), top);
    }

    @Transactional(readOnly = true)
    public FeedbackReport getFeedbackReport() {
        List<Feedback> list = feedbackRepository.findAll();
        Map<Integer, Long> dist = new TreeMap<>();
        for (int i = 1; i <= 5; i++) dist.put(i, 0L);
        for (Feedback f : list) dist.merge(f.getOverallRating(), 1L, Long::sum);

        return new FeedbackReport(
                list.size(),
                round1(list.stream().mapToInt(Feedback::getOverallRating).average().orElse(0)),
                round1(list.stream().mapToInt(Feedback::getServiceQualityRating).average().orElse(0)),
                round1(list.stream().mapToInt(Feedback::getStaffBehaviorRating).average().orElse(0)),
                round1(list.stream().mapToInt(Feedback::getTimelinessRating).average().orElse(0)),
                dist.entrySet().stream().map(e -> new NameValuePoint(e.getKey() + " Stars", e.getValue())).toList()
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(String type) {
        StringBuilder sb = new StringBuilder();
        switch (type == null ? "services" : type.toLowerCase()) {
            case "revenue", "invoices" -> {
                sb.append("InvoiceNumber,ServiceRequest,Customer,Vehicle,Date,Subtotal,Tax,GrandTotal,Paid,Outstanding,Status\n");
                for (Invoice inv : invoiceRepository.findAll()) {
                    sb.append(csv(inv.getInvoiceNumber())).append(',')
                            .append(csv(inv.getServiceRequest().getRequestNumber())).append(',')
                            .append(csv(inv.getCustomer().getFullName())).append(',')
                            .append(csv(inv.getVehicle().getRegistrationNumber())).append(',')
                            .append(inv.getInvoiceDate()).append(',')
                            .append(inv.getSubtotal()).append(',')
                            .append(inv.getTaxAmount()).append(',')
                            .append(inv.getGrandTotal()).append(',')
                            .append(inv.getAmountPaid()).append(',')
                            .append(inv.getOutstandingAmount()).append(',')
                            .append(inv.getPaymentStatus()).append('\n');
                }
            }
            case "inventory" -> {
                sb.append("SKU,Name,Category,Available,Reserved,ReorderLevel,PurchasePrice,SellingPrice\n");
                for (SparePart p : partRepository.findAll()) {
                    sb.append(csv(p.getSku())).append(',')
                            .append(csv(p.getName())).append(',')
                            .append(p.getCategory()).append(',')
                            .append(p.getAvailableQuantity()).append(',')
                            .append(p.getReservedQuantity()).append(',')
                            .append(p.getReorderLevel()).append(',')
                            .append(p.getPurchasePrice()).append(',')
                            .append(p.getSellingPrice()).append('\n');
                }
            }
            default -> {
                sb.append("RequestNumber,Customer,Vehicle,ServiceType,Status,Mechanic,Mileage,EstimatedTotal\n");
                for (ServiceRequest sr : srRepository.findAll()) {
                    sb.append(csv(sr.getRequestNumber())).append(',')
                            .append(csv(sr.getCustomer().getFullName())).append(',')
                            .append(csv(sr.getVehicle().getRegistrationNumber())).append(',')
                            .append(csv(sr.getServiceType().getName())).append(',')
                            .append(sr.getStatus()).append(',')
                            .append(csv(sr.getMechanic() != null ? sr.getMechanic().getFullName() : "Unassigned")).append(',')
                            .append(sr.getCurrentMileage()).append(',')
                            .append(sr.getEstimatedTotalCost()).append('\n');
                }
            }
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csv(String v) {
        if (v == null) return "";
        String escaped = v.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private double round1(double val) {
        return BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}

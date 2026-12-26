package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.CoreDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.*;
import com.autocare360.enums.AppointmentStatus;
import com.autocare360.enums.Role;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AppointmentService {

    private static final Set<AppointmentStatus> ACTIVE_STATUSES =
            EnumSet.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.CHECKED_IN);
    private static final int DEFAULT_SLOT_CAPACITY = 3;

    private final AppointmentRepository appointmentRepository;
    private final AppointmentSlotRepository slotRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            AppointmentSlotRepository slotRepository,
            VehicleRepository vehicleRepository,
            ServiceTypeRepository serviceTypeRepository,
            ServiceRequestRepository serviceRequestRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.appointmentRepository = appointmentRepository;
        this.slotRepository = slotRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional
    public List<AvailableSlotResponse> getAvailableSlots(LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }
        if (date.isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot query appointment slots for past dates.");
        }
        ensureSlotsForDate(date);
        List<AppointmentSlot> slots = slotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(date);
        LocalTime nowTime = LocalTime.now();
        boolean isToday = date.equals(LocalDate.now());
        return slots.stream().map(s -> {
            int remaining = Math.max(0, s.getMaxCapacity() - s.getBookedCount());
            boolean notPast = !isToday || s.getStartTime().isAfter(nowTime);
            return new AvailableSlotResponse(
                    s.getId(), s.getSlotDate(), s.getStartTime(), s.getEndTime(),
                    s.getMaxCapacity(), s.getBookedCount(), remaining,
                    s.isActive() && remaining > 0 && notPast
            );
        }).toList();
    }

    @Transactional
    public AppointmentResponse bookAppointment(CustomUserDetails user, CreateAppointmentRequest req) {
        if (req.appointmentDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Appointments cannot be booked in the past.");
        }
        if (req.appointmentDate().equals(LocalDate.now()) && !req.startTime().isAfter(LocalTime.now())) {
            throw new BadRequestException("Selected time slot has already passed for today.");
        }
        validateOperatingHours(req.startTime());

        Vehicle vehicle = vehicleRepository.findById(req.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        if (user.getRole() == Role.CUSTOMER && !vehicle.getOwner().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only book appointments for your own vehicles.");
        }
        if (vehicle.isArchived()) {
            throw new BadRequestException("Cannot book a service appointment for an archived vehicle.");
        }

        if (appointmentRepository.existsByVehicleIdAndStatusIn(vehicle.getId(), ACTIVE_STATUSES)) {
            throw new ConflictException("This vehicle already has an active appointment. Please wait or cancel it first.");
        }

        ServiceType serviceType = serviceTypeRepository.findById(req.serviceTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found."));
        if (!serviceType.isActive()) {
            throw new BadRequestException("Selected service type is currently inactive.");
        }

        ensureSlotsForDate(req.appointmentDate());
        // Acquire pessimistic write lock to prevent concurrent overbooking of the slot.
        AppointmentSlot slot = slotRepository.findForUpdate(req.appointmentDate(), req.startTime())
                .orElseThrow(() -> new BadRequestException("Selected time slot is not available."));
        if (!slot.isActive() || slot.getBookedCount() >= slot.getMaxCapacity()) {
            throw new ConflictException("Selected appointment slot is full. Please choose another time.");
        }

        slot.setBookedCount(slot.getBookedCount() + 1);
        slotRepository.save(slot);

        User customer = vehicle.getOwner();
        Appointment appt = new Appointment();
        appt.setBookingReference(generateReference("APT"));
        appt.setCustomer(customer);
        appt.setVehicle(vehicle);
        appt.setServiceType(serviceType);
        appt.setSlot(slot);
        appt.setAppointmentDate(slot.getSlotDate());
        appt.setStartTime(slot.getStartTime());
        appt.setEndTime(slot.getEndTime());
        appt.setStatus(AppointmentStatus.PENDING);
        appt.setIssueDescription(req.issueDescription());
        appt.setAdditionalRequirements(req.additionalRequirements());
        appt = appointmentRepository.save(appt);

        notificationService.notifyUser(customer, "APPOINTMENT_BOOKED",
                "Appointment Booked (" + appt.getBookingReference() + ")",
                "Your booking for " + vehicle.getRegistrationNumber() + " on " + appt.getAppointmentDate()
                        + " at " + appt.getStartTime() + " is pending confirmation.",
                "APPOINTMENT", appt.getId(), "/customer/appointments");
        notificationService.notifyRole(Role.SERVICE_ADVISOR, "APPOINTMENT_BOOKED",
                "New Appointment Pending",
                customer.getFullName() + " booked " + serviceType.getName() + " (" + appt.getBookingReference() + ").",
                "APPOINTMENT", appt.getId(), "/advisor/appointments");

        return mapper.toAppointmentResponse(appt, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> listAppointments(CustomUserDetails user, AppointmentStatus status,
                                                              LocalDate date, String search, Pageable pageable) {
        Long customerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Appointment> page = appointmentRepository.searchAppointments(customerFilter, status, date, cleanSearch, pageable);
        return PageResponse.from(page.map(a -> {
            Long srId = serviceRequestRepository.findByAppointmentId(a.getId()).map(ServiceRequest::getId).orElse(null);
            return mapper.toAppointmentResponse(a, srId);
        }));
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(CustomUserDetails user, Long id) {
        Appointment a = findAndAuthorize(user, id);
        Long srId = serviceRequestRepository.findByAppointmentId(a.getId()).map(ServiceRequest::getId).orElse(null);
        return mapper.toAppointmentResponse(a, srId);
    }

    @Transactional
    public AppointmentResponse confirm(CustomUserDetails actor, Long id, AppointmentDecisionRequest req) {
        Appointment a = findOrThrow(id);
        if (a.getStatus() != AppointmentStatus.PENDING) {
            throw new BadRequestException("Only PENDING appointments can be confirmed.");
        }
        a.setStatus(AppointmentStatus.CONFIRMED);
        a.setAdvisorRemarks(req != null ? req.remarks() : null);
        a = appointmentRepository.save(a);

        notificationService.notifyUser(a.getCustomer(), "APPOINTMENT_CONFIRMED",
                "Appointment Confirmed",
                "Booking " + a.getBookingReference() + " for " + a.getAppointmentDate() + " at "
                        + a.getStartTime() + " has been confirmed.",
                "APPOINTMENT", a.getId(), "/customer/appointments");
        auditService.log(actor.getId(), actor.getEmail(), "APPOINTMENT_CONFIRMED", "APPOINTMENT", a.getId(),
                "Confirmed booking " + a.getBookingReference());
        return mapper.toAppointmentResponse(a, null);
    }

    @Transactional
    public AppointmentResponse reject(CustomUserDetails actor, Long id, AppointmentDecisionRequest req) {
        Appointment a = findOrThrow(id);
        if (a.getStatus() != AppointmentStatus.PENDING && a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BadRequestException("Cannot reject an appointment in status " + a.getStatus());
        }
        releaseSlot(a.getSlot());
        a.setStatus(AppointmentStatus.REJECTED);
        a.setRejectionReason(req != null ? req.remarks() : "Rejected by service advisor.");
        a = appointmentRepository.save(a);

        notificationService.notifyUser(a.getCustomer(), "APPOINTMENT_REJECTED",
                "Appointment Rejected",
                "Booking " + a.getBookingReference() + " was rejected. Reason: " + a.getRejectionReason(),
                "APPOINTMENT", a.getId(), "/customer/appointments");
        auditService.log(actor.getId(), actor.getEmail(), "APPOINTMENT_REJECTED", "APPOINTMENT", a.getId(),
                "Rejected booking " + a.getBookingReference());
        return mapper.toAppointmentResponse(a, null);
    }

    @Transactional
    public AppointmentResponse cancel(CustomUserDetails actor, Long id, AppointmentDecisionRequest req) {
        Appointment a = findAndAuthorize(actor, id);
        if (a.getStatus() != AppointmentStatus.PENDING && a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BadRequestException("Appointments can only be cancelled before check-in.");
        }
        releaseSlot(a.getSlot());
        a.setStatus(AppointmentStatus.CANCELLED);
        a.setAdvisorRemarks(req != null ? req.remarks() : "Cancelled");
        a = appointmentRepository.save(a);

        auditService.log(actor.getId(), actor.getEmail(), "APPOINTMENT_CANCELLED", "APPOINTMENT", a.getId(),
                "Cancelled booking " + a.getBookingReference());
        return mapper.toAppointmentResponse(a, null);
    }

    @Transactional
    public AppointmentResponse reschedule(CustomUserDetails actor, Long id, RescheduleAppointmentRequest req) {
        Appointment a = findAndAuthorize(actor, id);
        if (a.getStatus() != AppointmentStatus.PENDING && a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BadRequestException("Only PENDING or CONFIRMED appointments can be rescheduled.");
        }
        if (req.appointmentDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot reschedule to a past date.");
        }
        validateOperatingHours(req.startTime());
        ensureSlotsForDate(req.appointmentDate());

        AppointmentSlot newSlot = slotRepository.findForUpdate(req.appointmentDate(), req.startTime())
                .orElseThrow(() -> new BadRequestException("Target slot is not available."));
        if (!newSlot.getId().equals(a.getSlot().getId())) {
            if (!newSlot.isActive() || newSlot.getBookedCount() >= newSlot.getMaxCapacity()) {
                throw new ConflictException("Target appointment slot is full.");
            }
            releaseSlot(a.getSlot());
            newSlot.setBookedCount(newSlot.getBookedCount() + 1);
            slotRepository.save(newSlot);
            a.setSlot(newSlot);
        }
        a.setAppointmentDate(newSlot.getSlotDate());
        a.setStartTime(newSlot.getStartTime());
        a.setEndTime(newSlot.getEndTime());
        a.setAdvisorRemarks(req.remarks());
        a = appointmentRepository.save(a);

        notificationService.notifyUser(a.getCustomer(), "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled",
                "Booking " + a.getBookingReference() + " moved to " + a.getAppointmentDate() + " at " + a.getStartTime() + ".",
                "APPOINTMENT", a.getId(), "/customer/appointments");
        return mapper.toAppointmentResponse(a, null);
    }

    @Transactional
    public AppointmentResponse checkIn(CustomUserDetails actor, Long id, CheckInRequest req) {
        Appointment a = findOrThrow(id);
        if (a.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BadRequestException("Only CONFIRMED appointments can be checked in.");
        }
        Vehicle v = a.getVehicle();
        if (req.currentMileage() < v.getOdometerReading()) {
            throw new BadRequestException("Check-in mileage cannot be lower than last recorded odometer ("
                    + v.getOdometerReading() + " km).");
        }
        v.setOdometerReading(req.currentMileage());
        vehicleRepository.save(v);

        a.setStatus(AppointmentStatus.CHECKED_IN);
        a.setCheckedInAt(Instant.now());
        a.setCheckInMileage(req.currentMileage());
        a.setVehicleCondition(req.vehicleCondition());
        a.setAdvisorRemarks(req.remarks());
        a = appointmentRepository.save(a);

        notificationService.notifyUser(a.getCustomer(), "VEHICLE_CHECKED_IN",
                "Vehicle Checked In",
                v.getRegistrationNumber() + " has been checked in for " + a.getServiceType().getName() + ".",
                "APPOINTMENT", a.getId(), "/customer/track");
        auditService.log(actor.getId(), actor.getEmail(), "VEHICLE_CHECKED_IN", "APPOINTMENT", a.getId(),
                "Checked in " + v.getRegistrationNumber() + " at " + req.currentMileage() + " km");
        return mapper.toAppointmentResponse(a, null);
    }

    private void ensureSlotsForDate(LocalDate date) {
        List<AppointmentSlot> existing = slotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(date);
        if (!existing.isEmpty()) {
            return;
        }
        int open = properties.getServiceCenter().getOpenHour();
        int close = properties.getServiceCenter().getCloseHour();
        for (int hour = open; hour < close; hour += 1) {
            LocalTime start = LocalTime.of(hour, 0);
            if (slotRepository.findBySlotDateAndStartTime(date, start).isEmpty()) {
                AppointmentSlot s = new AppointmentSlot();
                s.setSlotDate(date);
                s.setStartTime(start);
                s.setEndTime(start.plusHours(1));
                s.setMaxCapacity(DEFAULT_SLOT_CAPACITY);
                s.setBookedCount(0);
                s.setActive(true);
                slotRepository.save(s);
            }
        }
    }

    private void validateOperatingHours(LocalTime startTime) {
        int open = properties.getServiceCenter().getOpenHour();
        int close = properties.getServiceCenter().getCloseHour();
        if (startTime.getHour() < open || startTime.getHour() >= close) {
            throw new BadRequestException(String.format(
                    "Appointments are only accepted during operating hours (%02d:00 - %02d:00).", open, close));
        }
    }

    private void releaseSlot(AppointmentSlot slotRef) {
        slotRepository.findByIdForUpdate(slotRef.getId()).ifPresent(slot -> {
            slot.setBookedCount(Math.max(0, slot.getBookedCount() - 1));
            slotRepository.save(slot);
        });
    }

    private Appointment findOrThrow(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
    }

    private Appointment findAndAuthorize(CustomUserDetails user, Long id) {
        Appointment a = findOrThrow(id);
        if (user.getRole() == Role.CUSTOMER && !a.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to access this appointment.");
        }
        return a;
    }

    private String generateReference(String prefix) {
        int year = LocalDate.now().getYear();
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String ref = prefix + "-" + year + "-" + suffix;
        while (appointmentRepository.existsByBookingReference(ref)) {
            ref = prefix + "-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        }
        return ref;
    }
}

package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.BillingDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.*;
import com.autocare360.enums.PaymentStatus;
import com.autocare360.enums.Role;
import com.autocare360.enums.ServiceRequestStatus;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.util.MoneyUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class BillingService {

    private static final Set<ServiceRequestStatus> INVOICEABLE_STATES = EnumSet.of(
            ServiceRequestStatus.SERVICE_COMPLETED,
            ServiceRequestStatus.QUALITY_CHECK,
            ServiceRequestStatus.READY_FOR_DELIVERY,
            ServiceRequestStatus.DELIVERED
    );

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ServiceRequestService srService;
    private final PartsUsageRepository partsUsageRepository;
    private final UserRepository userRepository;
    private final InvoicePdfService pdfService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public BillingService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            ServiceRequestService srService,
            PartsUsageRepository partsUsageRepository,
            UserRepository userRepository,
            InvoicePdfService pdfService,
            NotificationService notificationService,
            AuditService auditService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.srService = srService;
        this.partsUsageRepository = partsUsageRepository;
        this.userRepository = userRepository;
        this.pdfService = pdfService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional
    public InvoiceResponse generateInvoice(CustomUserDetails actor, Long srId, GenerateInvoiceRequest req) {
        ServiceRequest sr = srService.findOrThrow(srId);
        if (!INVOICEABLE_STATES.contains(sr.getStatus())) {
            throw new BadRequestException(
                    "Invoice cannot be finalized before service work is completed. Current status: " + sr.getStatus());
        }
        boolean previewOnly = req != null && req.previewOnly();
        if (!previewOnly && invoiceRepository.existsByServiceRequestId(srId)) {
            throw new ConflictException("An invoice has already been generated for service request " + sr.getRequestNumber() + ".");
        }

        BigDecimal defaultTax = (req != null && req.defaultTaxRate() != null)
                ? MoneyUtil.scale(req.defaultTaxRate())
                : (sr.getServiceType().getTaxRate() != null
                ? MoneyUtil.scale(sr.getServiceType().getTaxRate())
                : MoneyUtil.scale(properties.getBilling().getDefaultTaxRate()));

        BigDecimal labor = (req != null && req.laborCharges() != null)
                ? MoneyUtil.scale(req.laborCharges())
                : (sr.getEstimatedLaborCharges().compareTo(BigDecimal.ZERO) > 0
                ? MoneyUtil.scale(sr.getEstimatedLaborCharges())
                : MoneyUtil.scale(sr.getServiceType().getBasePrice()));
        BigDecimal additional = (req != null && req.additionalCharges() != null)
                ? MoneyUtil.scale(req.additionalCharges())
                : MoneyUtil.ZERO;
        BigDecimal discount = (req != null && req.discountAmount() != null)
                ? MoneyUtil.scale(req.discountAmount())
                : MoneyUtil.ZERO;

        Invoice inv = new Invoice();
        inv.setInvoiceNumber(previewOnly ? "PREVIEW" : generateInvoiceNumber());
        inv.setServiceRequest(sr);
        inv.setCustomer(sr.getCustomer());
        inv.setVehicle(sr.getVehicle());
        inv.setInvoiceDate(LocalDate.now());
        inv.setFinalized(!previewOnly);
        inv.setNotes(req != null ? req.notes() : null);

        AppProperties.ServiceCenter sc = properties.getServiceCenter();
        inv.setServiceCenterName(sc.getName());
        inv.setServiceCenterAddress(sc.getAddress());
        inv.setServiceCenterPhone(sc.getPhone());
        inv.setServiceCenterTaxId(sc.getTaxId());

        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal partsTotal = BigDecimal.ZERO;

        if (labor.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal laborTax = MoneyUtil.taxOf(labor, defaultTax);
            addItem(inv, "LABOR", sr.getServiceType().getName() + " (Labor)", 1, labor, defaultTax, laborTax, labor);
            totalTax = totalTax.add(laborTax);
        }

        // Snapshot prices from actual net consumed parts (never current catalog price!)
        List<PartsUsage> usages = partsUsageRepository.findByServiceRequestIdOrderByCreatedAtAsc(srId);
        for (PartsUsage u : usages) {
            int netQty = u.getNetQuantity();
            if (netQty <= 0) continue;
            BigDecimal lineSub = MoneyUtil.lineSubtotal(u.getUnitPriceSnapshot(), netQty);
            BigDecimal lineTax = MoneyUtil.taxOf(lineSub, u.getTaxRateSnapshot());
            addItem(inv, "PART", u.getSparePart().getName() + " [" + u.getSparePart().getSku() + "]",
                    netQty, u.getUnitPriceSnapshot(), u.getTaxRateSnapshot(), lineTax, lineSub);
            partsTotal = partsTotal.add(lineSub);
            totalTax = totalTax.add(lineTax);
        }

        if (additional.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal addTax = MoneyUtil.taxOf(additional, defaultTax);
            addItem(inv, "ADDITIONAL", "Additional Workshop Charges", 1, additional, defaultTax, addTax, additional);
            totalTax = totalTax.add(addTax);
        }

        BigDecimal grossSubtotal = MoneyUtil.scale(labor.add(partsTotal).add(additional));
        if (discount.compareTo(grossSubtotal) > 0) {
            throw new BadRequestException("Discount cannot exceed gross subtotal (" + grossSubtotal + ").");
        }
        BigDecimal netSubtotal = MoneyUtil.scale(grossSubtotal.subtract(discount));
        // Adjust tax proportionally only if discount > 0
        if (discount.compareTo(BigDecimal.ZERO) > 0 && grossSubtotal.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal ratio = netSubtotal.divide(grossSubtotal, 6, java.math.RoundingMode.HALF_UP);
            totalTax = MoneyUtil.scale(totalTax.multiply(ratio));
        } else {
            totalTax = MoneyUtil.scale(totalTax);
        }
        BigDecimal grandTotal = MoneyUtil.scale(netSubtotal.add(totalTax));

        inv.setLaborCharges(labor);
        inv.setPartsCharges(MoneyUtil.scale(partsTotal));
        inv.setAdditionalCharges(additional);
        inv.setDiscountAmount(discount);
        inv.setSubtotal(netSubtotal);
        inv.setTaxAmount(totalTax);
        inv.setGrandTotal(grandTotal);
        inv.setAmountPaid(MoneyUtil.ZERO);
        inv.setOutstandingAmount(grandTotal);
        inv.setPaymentStatus(grandTotal.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.PAID : PaymentStatus.UNPAID);

        if (previewOnly) {
            return mapper.toInvoiceResponse(inv);
        }

        inv = invoiceRepository.save(inv);

        notificationService.notifyUser(sr.getCustomer(), "INVOICE_GENERATED",
                "Invoice Generated: " + inv.getInvoiceNumber(),
                "Your invoice for " + sr.getRequestNumber() + " (Total: " + inv.getGrandTotal() + ") is ready.",
                "INVOICE", inv.getId(), "/customer/invoices");
        auditService.log(actor.getId(), actor.getEmail(), "INVOICE_GENERATED", "INVOICE", inv.getId(),
                "Generated " + inv.getInvoiceNumber() + " for " + sr.getRequestNumber() + " total=" + grandTotal);
        return mapper.toInvoiceResponse(inv);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> listInvoices(CustomUserDetails user, PaymentStatus status,
                                                      String search, Pageable pageable) {
        Long customerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Invoice> page = invoiceRepository.searchInvoices(customerFilter, status, cleanSearch, pageable);
        return PageResponse.from(page.map(mapper::toInvoiceResponse));
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoice(CustomUserDetails user, Long id) {
        return mapper.toInvoiceResponse(findAndAuthorize(user, id));
    }

    @Transactional(readOnly = true)
    public byte[] getInvoicePdf(CustomUserDetails user, Long id) {
        Invoice inv = findAndAuthorize(user, id);
        return pdfService.generateInvoicePdf(inv);
    }

    @Transactional
    public PaymentResponse recordPayment(CustomUserDetails actor, Long invoiceId, RecordPaymentRequest req) {
        if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
            Optional<Payment> existing = paymentRepository.findByIdempotencyKey(req.idempotencyKey().trim());
            if (existing.isPresent()) {
                return mapper.toPaymentResponse(existing.get());
            }
        }

        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found."));
        if (inv.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ConflictException("This invoice is already fully paid.");
        }
        BigDecimal amount = MoneyUtil.scale(req.amount());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero.");
        }
        if (amount.compareTo(inv.getOutstandingAmount()) > 0) {
            throw new BadRequestException("Payment amount (" + amount
                    + ") exceeds outstanding balance (" + inv.getOutstandingAmount() + ").");
        }

        User recorder = userRepository.getReferenceById(actor.getId());
        Payment p = new Payment();
        p.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setInvoice(inv);
        p.setAmount(amount);
        p.setPaymentMethod(req.paymentMethod());
        p.setStatus("COMPLETED");
        // Explicitly flagged as offline/simulated payment recording (no external payment gateway).
        p.setSimulated(true);
        p.setIdempotencyKey(req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey().trim() : null);
        p.setTransactionNote(req.transactionNote());
        p.setRecordedBy(recorder);
        p = paymentRepository.save(p);

        BigDecimal newPaid = MoneyUtil.scale(inv.getAmountPaid().add(amount));
        BigDecimal newOutstanding = MoneyUtil.scale(inv.getGrandTotal().subtract(newPaid));
        inv.setAmountPaid(newPaid);
        inv.setOutstandingAmount(newOutstanding);
        inv.setPaymentStatus(newOutstanding.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID);
        invoiceRepository.save(inv);

        notificationService.notifyUser(inv.getCustomer(), "PAYMENT_RECORDED",
                "Payment Recorded: " + p.getPaymentReference(),
                "Payment of " + amount + " via " + req.paymentMethod() + " recorded for invoice " + inv.getInvoiceNumber() + ".",
                "INVOICE", inv.getId(), "/customer/invoices");
        auditService.log(actor.getId(), actor.getEmail(), "PAYMENT_RECORDED", "INVOICE", inv.getId(),
                "Recorded " + amount + " (" + req.paymentMethod() + ") for " + inv.getInvoiceNumber());
        return mapper.toPaymentResponse(p);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listPayments(CustomUserDetails user, Long invoiceId) {
        findAndAuthorize(user, invoiceId);
        return paymentRepository.findByInvoiceIdOrderByPaidAtDesc(invoiceId).stream()
                .map(mapper::toPaymentResponse).toList();
    }

    private Invoice findAndAuthorize(CustomUserDetails user, Long id) {
        Invoice inv = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found."));
        if (user.getRole() == Role.CUSTOMER && !inv.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to view this invoice.");
        }
        return inv;
    }

    private void addItem(Invoice inv, String type, String desc, int qty,
                         BigDecimal unitPrice, BigDecimal taxRate, BigDecimal taxAmt, BigDecimal lineSub) {
        InvoiceItem item = new InvoiceItem();
        item.setInvoice(inv);
        item.setItemType(type);
        item.setDescription(desc);
        item.setQuantity(qty);
        item.setUnitPrice(MoneyUtil.scale(unitPrice));
        item.setTaxRate(MoneyUtil.scale(taxRate));
        item.setTaxAmount(MoneyUtil.scale(taxAmt));
        item.setLineTotal(MoneyUtil.scale(lineSub));
        inv.getItems().add(item);
    }

    private String generateInvoiceNumber() {
        int year = LocalDate.now().getYear();
        return "INV-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}

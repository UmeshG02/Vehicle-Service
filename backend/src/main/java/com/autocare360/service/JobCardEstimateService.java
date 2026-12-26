package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.ServiceDtos.*;
import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.util.MoneyUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JobCardEstimateService {

    private final ServiceRequestService srService;
    private final ServiceRequestRepository srRepository;
    private final JobCardRepository jobCardRepository;
    private final ServiceEstimateRepository estimateRepository;
    private final ServiceTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final QrCodeService qrCodeService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public JobCardEstimateService(
            ServiceRequestService srService,
            ServiceRequestRepository srRepository,
            JobCardRepository jobCardRepository,
            ServiceEstimateRepository estimateRepository,
            ServiceTaskRepository taskRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            QrCodeService qrCodeService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.srService = srService;
        this.srRepository = srRepository;
        this.jobCardRepository = jobCardRepository;
        this.estimateRepository = estimateRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.qrCodeService = qrCodeService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional
    public JobCardResponse upsertJobCard(CustomUserDetails actor, Long srId, CreateJobCardRequest req) {
        ServiceRequest sr = srService.findOrThrow(srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED) {
            throw new BadRequestException("Cannot edit job card for a delivered service request.");
        }
        JobCard jc = jobCardRepository.findByServiceRequestId(srId).orElseGet(() -> {
            JobCard n = new JobCard();
            n.setServiceRequest(sr);
            n.setJobCardNumber("JC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            // Opaque reference only — never embeds customer PII.
            n.setQrPayload("AUTOCARE360:" + sr.getRequestNumber());
            return n;
        });
        jc.setRequiredRepairs(req.requiredRepairs());
        jc.setRequiredPartsNotes(req.requiredPartsNotes());
        jc.setChecklistSummary(req.checklistSummary());
        jc.setVehicleConditionNotes(req.vehicleConditionNotes());
        jc = jobCardRepository.save(jc);
        return toJobCardResponse(jc, sr);
    }

    @Transactional(readOnly = true)
    public JobCardResponse getJobCard(CustomUserDetails user, Long srId) {
        ServiceRequest sr = srService.findAndAuthorize(user, srId);
        JobCard jc = jobCardRepository.findByServiceRequestId(srId)
                .orElseThrow(() -> new ResourceNotFoundException("Job card has not been created yet for this service request."));
        return toJobCardResponse(jc, sr);
    }

    @Transactional
    public EstimateResponse createEstimate(CustomUserDetails actor, Long srId, CreateEstimateRequest req) {
        ServiceRequest sr = srService.findOrThrow(srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED || sr.getStatus() == ServiceRequestStatus.CANCELLED) {
            throw new BadRequestException("Cannot create an estimate for a closed service request.");
        }
        User creator = userRepository.getReferenceById(actor.getId());

        // Mark any previous pending estimate as superseded
        List<ServiceEstimate> previous = estimateRepository.findByServiceRequestIdOrderByRevisionNumberDesc(srId);
        BigDecimal previousApprovedTotal = BigDecimal.ZERO;
        for (ServiceEstimate e : previous) {
            if (e.getStatus() == EstimateStatus.PENDING) {
                e.setStatus(EstimateStatus.SUPERSEDED);
                estimateRepository.save(e);
            }
            if (e.getStatus() == EstimateStatus.APPROVED && previousApprovedTotal.compareTo(BigDecimal.ZERO) == 0) {
                previousApprovedTotal = e.getGrandTotal();
            }
        }

        int nextRev = estimateRepository.findMaxRevision(srId) + 1;
        ServiceEstimate estimate = new ServiceEstimate();
        estimate.setServiceRequest(sr);
        estimate.setRevisionNumber(nextRev);
        estimate.setStatus(EstimateStatus.PENDING);
        estimate.setNotes(req.notes());
        estimate.setCreatedBy(creator);

        BigDecimal labor = BigDecimal.ZERO;
        BigDecimal parts = BigDecimal.ZERO;
        BigDecimal additional = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;

        for (EstimateItemPayload p : req.items()) {
            BigDecimal lineSub = MoneyUtil.lineSubtotal(p.unitPrice(), p.quantity());
            BigDecimal rate = p.taxRate() != null ? p.taxRate() : properties.getBilling().getDefaultTaxRate();
            BigDecimal lineTax = MoneyUtil.taxOf(lineSub, rate);

            EstimateItem item = new EstimateItem();
            item.setEstimate(estimate);
            item.setItemType(p.itemType());
            item.setDescription(p.description().trim());
            item.setQuantity(p.quantity());
            item.setUnitPrice(MoneyUtil.scale(p.unitPrice()));
            item.setTaxRate(MoneyUtil.scale(rate));
            item.setLineTotal(MoneyUtil.scale(lineSub.add(lineTax)));
            estimate.getItems().add(item);

            switch (p.itemType()) {
                case LABOR -> labor = labor.add(lineSub);
                case PART -> parts = parts.add(lineSub);
                case ADDITIONAL -> additional = additional.add(lineSub);
            }
            tax = tax.add(lineTax);
        }

        BigDecimal discount = MoneyUtil.scale(req.discountAmount());
        BigDecimal gross = labor.add(parts).add(additional);
        if (discount.compareTo(gross) > 0) {
            throw new BadRequestException("Discount cannot exceed the estimate subtotal.");
        }
        BigDecimal grand = MoneyUtil.scale(gross.subtract(discount).add(tax));

        estimate.setLaborTotal(MoneyUtil.scale(labor));
        estimate.setPartsTotal(MoneyUtil.scale(parts));
        estimate.setAdditionalCharges(MoneyUtil.scale(additional));
        estimate.setDiscountAmount(discount);
        estimate.setTaxAmount(MoneyUtil.scale(tax));
        estimate.setGrandTotal(grand);
        estimate = estimateRepository.save(estimate);

        // Update service request summary & require re-approval whenever a new/revised estimate is submitted
        ServiceRequestStatus prevStatus = sr.getStatus();
        sr.setEstimatedLaborCharges(estimate.getLaborTotal());
        sr.setEstimatedPartsCharges(estimate.getPartsTotal());
        sr.setEstimatedTotalCost(estimate.getGrandTotal());

        boolean increasedAfterApproval = previousApprovedTotal.compareTo(BigDecimal.ZERO) > 0
                && grand.compareTo(previousApprovedTotal) > 0;
        sr.setApprovalStatus(ApprovalStatus.PENDING);
        if (prevStatus == ServiceRequestStatus.CREATED
                || prevStatus == ServiceRequestStatus.INSPECTION_IN_PROGRESS
                || prevStatus == ServiceRequestStatus.ESTIMATE_PENDING
                || increasedAfterApproval) {
            sr.setStatus(ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL);
        }
        srRepository.save(sr);

        srService.recordHistoryAndBroadcast(sr, prevStatus, sr.getStatus(), creator,
                "Estimate Rev " + nextRev + " submitted (Total: " + grand + ")"
                        + (increasedAfterApproval ? " — revised higher, re-approval required." : "."));

        notificationService.notifyUser(sr.getCustomer(), "ESTIMATE_READY",
                "Estimate Ready for Approval",
                "Estimate Rev " + nextRev + " for " + sr.getRequestNumber() + " (Total: " + grand
                        + ") is awaiting your approval.",
                "SERVICE_REQUEST", sr.getId(), "/customer/track/" + sr.getId());

        return mapper.toEstimateResponse(estimate);
    }

    @Transactional(readOnly = true)
    public List<EstimateResponse> listEstimates(CustomUserDetails user, Long srId) {
        srService.findAndAuthorize(user, srId);
        return estimateRepository.findByServiceRequestIdOrderByRevisionNumberDesc(srId).stream()
                .map(mapper::toEstimateResponse).toList();
    }

    @Transactional
    public EstimateResponse approveEstimate(CustomUserDetails user, Long estimateId, EstimateDecisionRequest req) {
        ServiceEstimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found."));
        ServiceRequest sr = estimate.getServiceRequest();
        if (user.getRole() == Role.CUSTOMER && !sr.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only approve estimates for your own vehicles.");
        }
        if (estimate.getStatus() != EstimateStatus.PENDING) {
            throw new BadRequestException("Only PENDING estimates can be approved.");
        }
        User decider = userRepository.getReferenceById(user.getId());
        estimate.setStatus(EstimateStatus.APPROVED);
        estimate.setCustomerRemarks(req != null ? req.remarks() : null);
        estimate.setDecidedBy(decider);
        estimate.setDecidedAt(Instant.now());
        estimateRepository.save(estimate);

        ServiceRequestStatus prevStatus = sr.getStatus();
        sr.setApprovalStatus(ApprovalStatus.APPROVED);
        sr.setEstimatedLaborCharges(estimate.getLaborTotal());
        sr.setEstimatedPartsCharges(estimate.getPartsTotal());
        sr.setEstimatedTotalCost(estimate.getGrandTotal());
        if (prevStatus == ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL || prevStatus == ServiceRequestStatus.ESTIMATE_PENDING) {
            sr.setStatus(ServiceRequestStatus.APPROVED);
        }
        srRepository.save(sr);

        srService.recordHistoryAndBroadcast(sr, prevStatus, sr.getStatus(), decider,
                "Customer approved Estimate Rev " + estimate.getRevisionNumber() + " (" + estimate.getGrandTotal() + ").");
        notificationService.notifyRole(Role.SERVICE_ADVISOR, "ESTIMATE_APPROVED",
                "Estimate Approved: " + sr.getRequestNumber(),
                sr.getCustomer().getFullName() + " approved Estimate Rev " + estimate.getRevisionNumber() + ".",
                "SERVICE_REQUEST", sr.getId(), "/advisor/requests");
        auditService.log(user.getId(), user.getEmail(), "ESTIMATE_APPROVED", "SERVICE_ESTIMATE", estimate.getId(),
                "Approved Rev " + estimate.getRevisionNumber() + " for " + sr.getRequestNumber());
        return mapper.toEstimateResponse(estimate);
    }

    @Transactional
    public EstimateResponse rejectEstimate(CustomUserDetails user, Long estimateId, EstimateDecisionRequest req) {
        ServiceEstimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new ResourceNotFoundException("Estimate not found."));
        ServiceRequest sr = estimate.getServiceRequest();
        if (user.getRole() == Role.CUSTOMER && !sr.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only reject estimates for your own vehicles.");
        }
        if (estimate.getStatus() != EstimateStatus.PENDING) {
            throw new BadRequestException("Only PENDING estimates can be rejected.");
        }
        User decider = userRepository.getReferenceById(user.getId());
        estimate.setStatus(EstimateStatus.REJECTED);
        estimate.setCustomerRemarks(req != null ? req.remarks() : "Rejected by customer.");
        estimate.setDecidedBy(decider);
        estimate.setDecidedAt(Instant.now());
        estimateRepository.save(estimate);

        ServiceRequestStatus prev = sr.getStatus();
        sr.setApprovalStatus(ApprovalStatus.REJECTED);
        sr.setStatus(ServiceRequestStatus.ESTIMATE_PENDING);
        srRepository.save(sr);

        srService.recordHistoryAndBroadcast(sr, prev, ServiceRequestStatus.ESTIMATE_PENDING, decider,
                "Customer rejected Estimate Rev " + estimate.getRevisionNumber() + ". Advisor revision required.");
        auditService.log(user.getId(), user.getEmail(), "ESTIMATE_REJECTED", "SERVICE_ESTIMATE", estimate.getId(),
                "Rejected Rev " + estimate.getRevisionNumber() + " for " + sr.getRequestNumber());
        return mapper.toEstimateResponse(estimate);
    }

    private JobCardResponse toJobCardResponse(JobCard jc, ServiceRequest sr) {
        List<ServiceTaskResponse> tasks = taskRepository
                .findByServiceRequestIdOrderBySortOrderAscIdAsc(sr.getId()).stream()
                .map(mapper::toTaskResponse).toList();
        String qrUrl = qrCodeService.generateDataUrl(jc.getQrPayload(), 180);
        return new JobCardResponse(
                jc.getId(), jc.getJobCardNumber(), sr.getId(), sr.getRequestNumber(),
                sr.getCustomer().getFullName(), sr.getVehicle().getRegistrationNumber(),
                sr.getVehicle().getManufacturer() + " " + sr.getVehicle().getModel(),
                sr.getMechanic() != null ? sr.getMechanic().getFullName() : null,
                sr.getApprovalStatus(), sr.getStatus(), sr.getEstimatedTotalCost(),
                jc.getRequiredRepairs(), jc.getRequiredPartsNotes(), jc.getChecklistSummary(),
                jc.getVehicleConditionNotes(), jc.getQrPayload(), qrUrl, tasks, jc.getCreatedAt()
        );
    }
}

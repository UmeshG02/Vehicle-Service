package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.BillingDtos.GenerateInvoiceRequest;
import com.autocare360.dto.BillingDtos.InvoiceResponse;
import com.autocare360.dto.InventoryDtos.ConsumePartRequest;
import com.autocare360.dto.InventoryDtos.PartsUsageResponse;
import com.autocare360.dto.InventoryDtos.ReturnPartRequest;
import com.autocare360.dto.PageResponse;
import com.autocare360.dto.ServiceDtos.*;
import com.autocare360.enums.ServiceRequestStatus;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.BillingService;
import com.autocare360.service.InventoryService;
import com.autocare360.service.JobCardEstimateService;
import com.autocare360.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Service Requests, Job Cards & Estimates", description = "End-to-end service lifecycle, checklists, estimates, parts, and invoicing")
public class ServiceRequestController {

    private final ServiceRequestService srService;
    private final JobCardEstimateService jcEstimateService;
    private final InventoryService inventoryService;
    private final BillingService billingService;

    public ServiceRequestController(
            ServiceRequestService srService,
            JobCardEstimateService jcEstimateService,
            InventoryService inventoryService,
            BillingService billingService
    ) {
        this.srService = srService;
        this.jcEstimateService = jcEstimateService;
        this.inventoryService = inventoryService;
        this.billingService = billingService;
    }

    @PostMapping("/service-requests")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> create(@Valid @RequestBody CreateServiceRequestPayload req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service request created.",
                        srService.createServiceRequest(SecurityUtils.currentUser(), req)));
    }

    @GetMapping("/service-requests")
    public ResponseEntity<ApiResponse<PageResponse<ServiceRequestResponse>>> list(
            @RequestParam(required = false) ServiceRequestStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(srService.listRequests(
                SecurityUtils.currentUser(), status, search,
                PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/service-requests/{id}")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(srService.getRequest(SecurityUtils.currentUser(), id)));
    }

    @PatchMapping("/service-requests/{id}/assign")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> assign(@PathVariable Long id,
                                                                      @Valid @RequestBody AssignMechanicRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Mechanic assigned.",
                srService.assignMechanic(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/service-requests/{id}/status")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'MECHANIC', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateServiceStatusRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Service status updated.",
                srService.updateStatus(SecurityUtils.currentUser(), id, req)));
    }

    @GetMapping("/service-requests/{id}/timeline")
    public ResponseEntity<ApiResponse<List<StatusHistoryResponse>>> timeline(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(srService.getTimeline(SecurityUtils.currentUser(), id)));
    }

    @PostMapping("/service-requests/{id}/tasks")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'MECHANIC', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceTaskResponse>> addTask(@PathVariable Long id,
                                                                    @Valid @RequestBody CreateTaskRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Checklist task added.",
                        srService.addTask(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/service-requests/{id}/tasks/{taskId}")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'MECHANIC', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceTaskResponse>> updateTask(
            @PathVariable Long id,
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Task updated.",
                srService.updateTask(SecurityUtils.currentUser(), id, taskId, req)));
    }

    @PostMapping("/service-requests/{id}/quality-check")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> qualityCheck(
            @PathVariable Long id,
            @Valid @RequestBody QualityCheckRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Quality inspection recorded.",
                srService.performQualityCheck(SecurityUtils.currentUser(), id, req)));
    }

    // Job Cards
    @PostMapping("/service-requests/{id}/job-card")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobCardResponse>> upsertJobCard(
            @PathVariable Long id,
            @Valid @RequestBody CreateJobCardRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Job card saved.",
                jcEstimateService.upsertJobCard(SecurityUtils.currentUser(), id, req)));
    }

    @GetMapping("/service-requests/{id}/job-card")
    public ResponseEntity<ApiResponse<JobCardResponse>> getJobCard(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jcEstimateService.getJobCard(SecurityUtils.currentUser(), id)));
    }

    // Estimates
    @PostMapping("/service-requests/{id}/estimates")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<EstimateResponse>> createEstimate(
            @PathVariable Long id,
            @Valid @RequestBody CreateEstimateRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Estimate submitted for customer approval.",
                        jcEstimateService.createEstimate(SecurityUtils.currentUser(), id, req)));
    }

    @GetMapping("/service-requests/{id}/estimates")
    public ResponseEntity<ApiResponse<List<EstimateResponse>>> listEstimates(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jcEstimateService.listEstimates(SecurityUtils.currentUser(), id)));
    }

    @PatchMapping("/estimates/{id}/approve")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<EstimateResponse>> approveEstimate(
            @PathVariable Long id,
            @RequestBody(required = false) EstimateDecisionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Estimate approved.",
                jcEstimateService.approveEstimate(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/estimates/{id}/reject")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<EstimateResponse>> rejectEstimate(
            @PathVariable Long id,
            @RequestBody(required = false) EstimateDecisionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Estimate rejected.",
                jcEstimateService.rejectEstimate(SecurityUtils.currentUser(), id, req)));
    }

    // Spare parts usage on service request
    @GetMapping("/service-requests/{id}/parts")
    public ResponseEntity<ApiResponse<List<PartsUsageResponse>>> listParts(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listPartsForServiceRequest(SecurityUtils.currentUser(), id)));
    }

    @PostMapping("/service-requests/{id}/parts")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'MECHANIC', 'ADMIN')")
    public ResponseEntity<ApiResponse<PartsUsageResponse>> consumePart(
            @PathVariable Long id,
            @Valid @RequestBody ConsumePartRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(req.reserveOnly() ? "Spare part reserved." : "Spare part issued.",
                        inventoryService.consumeOrReservePart(SecurityUtils.currentUser(), id, req)));
    }

    @PostMapping("/service-requests/{id}/parts/return")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'MECHANIC', 'ADMIN')")
    public ResponseEntity<ApiResponse<PartsUsageResponse>> returnPart(
            @PathVariable Long id,
            @Valid @RequestBody ReturnPartRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Unused spare part returned to stock.",
                inventoryService.returnPart(SecurityUtils.currentUser(), id, req)));
    }

    // Invoice generation from service request
    @PostMapping("/service-requests/{id}/invoice")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<InvoiceResponse>> generateInvoice(
            @PathVariable Long id,
            @RequestBody(required = false) GenerateInvoiceRequest req
    ) {
        InvoiceResponse inv = billingService.generateInvoice(SecurityUtils.currentUser(), id, req);
        return ResponseEntity.status(req != null && req.previewOnly() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(ApiResponse.ok(inv.finalized() ? "Invoice finalized." : "Invoice preview generated.", inv));
    }
}

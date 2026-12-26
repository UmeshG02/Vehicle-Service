package com.autocare360.dto;

import com.autocare360.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ServiceDtos {

    private ServiceDtos() {}

    public record CreateServiceRequestPayload(
            Long appointmentId,
            Long vehicleId,
            Long serviceTypeId,
            ServicePriority priority,
            @Min(0) Integer currentMileage,
            @Size(max = 1000) String customerComplaints,
            @Size(max = 1000) String inspectionFindings,
            Instant estimatedCompletionTime
    ) {}

    public record AssignMechanicRequest(
            @NotNull Long mechanicId,
            @Size(max = 500) String remarks
    ) {}

    public record UpdateServiceStatusRequest(
            @NotNull ServiceRequestStatus status,
            @Size(max = 1000) String remarks,
            @Size(max = 1000) String technicalFindings,
            @Size(max = 1000) String finalServiceNotes,
            @Size(max = 1000) String inspectionFindings
    ) {}

    public record CreateTaskRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 500) String description,
            boolean mandatory
    ) {}

    public record UpdateTaskRequest(
            Boolean completed,
            @Size(max = 500) String notes
    ) {}

    public record QualityCheckRequest(
            @NotNull Boolean passed,
            @Size(max = 1000) String notes
    ) {}

    public record CreateJobCardRequest(
            @Size(max = 1500) String requiredRepairs,
            @Size(max = 1000) String requiredPartsNotes,
            @Size(max = 1000) String checklistSummary,
            @Size(max = 1000) String vehicleConditionNotes
    ) {}

    public record EstimateItemPayload(
            @NotNull EstimateItemType itemType,
            @NotBlank @Size(max = 255) String description,
            @NotNull @Min(1) Integer quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal taxRate
    ) {}

    public record CreateEstimateRequest(
            @NotEmpty @Valid List<EstimateItemPayload> items,
            @DecimalMin("0.00") BigDecimal discountAmount,
            @Size(max = 1000) String notes
    ) {}

    public record EstimateDecisionRequest(
            @Size(max = 500) String remarks
    ) {}

    public record ServiceRequestResponse(
            Long id,
            String requestNumber,
            Long appointmentId,
            String bookingReference,
            Long customerId,
            String customerName,
            String customerEmail,
            String customerMobile,
            Long vehicleId,
            String vehicleRegistration,
            String vehicleLabel,
            VehicleType vehicleType,
            Long serviceTypeId,
            String serviceTypeName,
            MechanicSpecialization recommendedSpecialization,
            Long advisorId,
            String advisorName,
            Long mechanicId,
            String mechanicName,
            ServiceRequestStatus status,
            ServicePriority priority,
            int currentMileage,
            String customerComplaints,
            String inspectionFindings,
            Instant estimatedCompletionTime,
            BigDecimal estimatedLaborCharges,
            BigDecimal estimatedPartsCharges,
            BigDecimal estimatedTotalCost,
            ApprovalStatus approvalStatus,
            Instant actualStartTime,
            Instant actualCompletionTime,
            Instant deliveredAt,
            Boolean qualityCheckPassed,
            String qualityCheckNotes,
            String finalServiceNotes,
            String technicalFindings,
            LocalDate nextServiceDate,
            Integer nextServiceOdometer,
            Long invoiceId,
            PaymentStatus invoicePaymentStatus,
            boolean hasFeedback,
            List<ServiceTaskResponse> tasks,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record ServiceTaskResponse(
            Long id,
            String title,
            String description,
            boolean mandatory,
            boolean completed,
            String completedByName,
            Instant completedAt,
            String notes,
            int sortOrder
    ) {}

    public record StatusHistoryResponse(
            Long id,
            ServiceRequestStatus previousStatus,
            ServiceRequestStatus newStatus,
            String updatedByName,
            String updatedByRole,
            String remarks,
            Instant createdAt
    ) {}

    public record JobCardResponse(
            Long id,
            String jobCardNumber,
            Long serviceRequestId,
            String requestNumber,
            String customerName,
            String vehicleRegistration,
            String vehicleLabel,
            String mechanicName,
            ApprovalStatus approvalStatus,
            ServiceRequestStatus serviceStatus,
            BigDecimal estimatedTotalCost,
            String requiredRepairs,
            String requiredPartsNotes,
            String checklistSummary,
            String vehicleConditionNotes,
            String qrPayload,
            String qrCodeDataUrl,
            List<ServiceTaskResponse> tasks,
            Instant createdAt
    ) {}

    public record EstimateItemResponse(
            Long id,
            EstimateItemType itemType,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal taxRate,
            BigDecimal lineTotal
    ) {}

    public record EstimateResponse(
            Long id,
            Long serviceRequestId,
            String requestNumber,
            int revisionNumber,
            EstimateStatus status,
            BigDecimal laborTotal,
            BigDecimal partsTotal,
            BigDecimal additionalCharges,
            BigDecimal discountAmount,
            BigDecimal taxAmount,
            BigDecimal grandTotal,
            String notes,
            String customerRemarks,
            String createdByName,
            String decidedByName,
            Instant decidedAt,
            List<EstimateItemResponse> items,
            Instant createdAt
    ) {}

    public record MechanicResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String mobileNumber,
            String employeeId,
            MechanicSpecialization specialization,
            int experienceYears,
            boolean available,
            boolean userActive,
            int maxActiveJobs,
            long activeJobCount,
            boolean recommended,
            String recommendationReason
    ) {}

    public record UpdateAvailabilityRequest(@NotNull Boolean available) {}

    public record ServiceHistoryEntryResponse(
            Long serviceRequestId,
            String requestNumber,
            String serviceTypeName,
            ServiceRequestStatus status,
            int odometerReading,
            String mechanicName,
            String finalServiceNotes,
            LocalDate serviceDate,
            LocalDate nextServiceDate,
            Integer nextServiceOdometer,
            BigDecimal totalCost,
            Long invoiceId,
            String invoiceNumber,
            PaymentStatus paymentStatus,
            List<String> partsReplaced
    ) {}

    public record LiveStatusEvent(
            Long serviceRequestId,
            String requestNumber,
            ServiceRequestStatus previousStatus,
            ServiceRequestStatus newStatus,
            String updatedByName,
            String remarks,
            Instant timestamp
    ) {}
}

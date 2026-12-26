package com.autocare360.dto;

import com.autocare360.enums.PaymentMethod;
import com.autocare360.enums.PaymentStatus;
import com.autocare360.enums.ReminderStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class BillingDtos {

    private BillingDtos() {}

    public record GenerateInvoiceRequest(
            @DecimalMin("0.00") BigDecimal laborCharges,
            @DecimalMin("0.00") BigDecimal additionalCharges,
            @DecimalMin("0.00") BigDecimal discountAmount,
            @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal defaultTaxRate,
            @Size(max = 500) String notes,
            boolean previewOnly
    ) {}

    public record InvoiceItemResponse(
            Long id,
            String itemType,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal lineTotal
    ) {}

    public record InvoiceResponse(
            Long id,
            String invoiceNumber,
            Long serviceRequestId,
            String requestNumber,
            Long customerId,
            String customerName,
            String customerEmail,
            String customerMobile,
            Long vehicleId,
            String vehicleRegistration,
            String vehicleLabel,
            LocalDate invoiceDate,
            boolean finalized,
            BigDecimal laborCharges,
            BigDecimal partsCharges,
            BigDecimal additionalCharges,
            BigDecimal discountAmount,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal grandTotal,
            BigDecimal amountPaid,
            BigDecimal outstandingAmount,
            PaymentStatus paymentStatus,
            String notes,
            String serviceCenterName,
            String serviceCenterAddress,
            String serviceCenterPhone,
            String serviceCenterTaxId,
            List<InvoiceItemResponse> items,
            Instant createdAt
    ) {}

    public record RecordPaymentRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 100) String idempotencyKey,
            @Size(max = 500) String transactionNote
    ) {}

    public record PaymentResponse(
            Long id,
            String paymentReference,
            Long invoiceId,
            String invoiceNumber,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            String status,
            boolean simulated,
            String transactionNote,
            String recordedByName,
            Instant paidAt
    ) {}

    public record CreateReminderRequest(
            @NotNull Long vehicleId,
            Long serviceTypeId,
            @NotBlank @Size(max = 80) String reminderType,
            @NotNull LocalDate dueDate,
            @Min(0) Integer dueOdometer,
            @Size(max = 500) String notes
    ) {}

    public record UpdateReminderStatusRequest(
            @NotNull ReminderStatus status
    ) {}

    public record ReminderResponse(
            Long id,
            Long vehicleId,
            String vehicleRegistration,
            String vehicleLabel,
            Long customerId,
            String customerName,
            Long serviceTypeId,
            String serviceTypeName,
            String reminderType,
            LocalDate dueDate,
            Integer dueOdometer,
            ReminderStatus status,
            Instant lastNotifiedAt,
            String notes
    ) {}

    public record CreateFeedbackRequest(
            @NotNull Long serviceRequestId,
            @NotNull @Min(1) @Max(5) Integer overallRating,
            @NotNull @Min(1) @Max(5) Integer serviceQualityRating,
            @NotNull @Min(1) @Max(5) Integer staffBehaviorRating,
            @NotNull @Min(1) @Max(5) Integer timelinessRating,
            @Size(max = 1000) String comments
    ) {}

    public record UpdateFeedbackRequest(
            @NotNull @Min(1) @Max(5) Integer overallRating,
            @NotNull @Min(1) @Max(5) Integer serviceQualityRating,
            @NotNull @Min(1) @Max(5) Integer staffBehaviorRating,
            @NotNull @Min(1) @Max(5) Integer timelinessRating,
            @Size(max = 1000) String comments
    ) {}

    public record FeedbackResponse(
            Long id,
            Long serviceRequestId,
            String requestNumber,
            Long customerId,
            String customerName,
            String vehicleRegistration,
            String vehicleLabel,
            int overallRating,
            int serviceQualityRating,
            int staffBehaviorRating,
            int timelinessRating,
            String comments,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record NotificationResponse(
            Long id,
            String eventType,
            String title,
            String message,
            String entityType,
            Long entityId,
            String linkUrl,
            boolean read,
            Instant createdAt
    ) {}

    public record AuditLogResponse(
            Long id,
            Long actorId,
            String actorEmail,
            String action,
            String entityType,
            Long entityId,
            String details,
            Instant createdAt
    ) {}

    public record SettingResponse(
            String key,
            String value,
            String description
    ) {}

    public record UpdateSettingRequest(
            @NotBlank @Size(max = 500) String value
    ) {}
}

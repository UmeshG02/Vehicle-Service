package com.autocare360.service;

import com.autocare360.dto.AuthDtos.*;
import com.autocare360.dto.BillingDtos.*;
import com.autocare360.dto.CoreDtos.*;
import com.autocare360.dto.InventoryDtos.*;
import com.autocare360.dto.ServiceDtos.*;
import com.autocare360.entity.*;
import com.autocare360.enums.PaymentStatus;
import com.autocare360.util.MoneyUtil;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DtoMapper {

    public UserResponse toUserResponse(User u, MechanicProfile mp) {
        MechanicSummary summary = mp == null ? null : new MechanicSummary(
                mp.getId(), mp.getEmployeeId(), mp.getSpecialization(),
                mp.getExperienceYears(), mp.isAvailable(), mp.getMaxActiveJobs()
        );
        return new UserResponse(
                u.getId(), u.getFullName(), u.getEmail(), u.getMobileNumber(),
                u.getRole(), u.isActive(), u.getAddress(), u.getCreatedAt(), summary
        );
    }

    public VehicleResponse toVehicleResponse(Vehicle v) {
        return new VehicleResponse(
                v.getId(), v.getOwner().getId(), v.getOwner().getFullName(), v.getOwner().getEmail(),
                v.getRegistrationNumber(), v.getVehicleType(), v.getManufacturer(), v.getModel(),
                v.getManufacturingYear(), v.getFuelType(), v.getTransmissionType(), v.getColor(),
                v.getOdometerReading(), v.getVin(), v.getLastServiceDate(), v.getImageUrl(),
                v.isArchived(), v.getCreatedAt()
        );
    }

    public ServiceTypeResponse toServiceTypeResponse(ServiceType s) {
        return new ServiceTypeResponse(
                s.getId(), s.getName(), s.getDescription(), s.getEstimatedDurationMinutes(),
                s.getBasePrice(), s.getDefaultIntervalDays(), s.getDefaultIntervalKm(),
                s.getTaxRate(), s.getRecommendedSpecialization(), s.isActive()
        );
    }

    public AppointmentResponse toAppointmentResponse(Appointment a, Long serviceRequestId) {
        Vehicle v = a.getVehicle();
        return new AppointmentResponse(
                a.getId(), a.getBookingReference(),
                a.getCustomer().getId(), a.getCustomer().getFullName(),
                a.getCustomer().getEmail(), a.getCustomer().getMobileNumber(),
                v.getId(), v.getRegistrationNumber(),
                v.getManufacturer() + " " + v.getModel(),
                a.getServiceType().getId(), a.getServiceType().getName(),
                a.getServiceType().getBasePrice(),
                a.getAppointmentDate(), a.getStartTime(), a.getEndTime(),
                a.getStatus(), a.getIssueDescription(), a.getAdditionalRequirements(),
                a.getAdvisorRemarks(), a.getRejectionReason(),
                a.getCheckedInAt(), a.getCheckInMileage(), a.getVehicleCondition(),
                serviceRequestId, a.getCreatedAt()
        );
    }

    public ServiceTaskResponse toTaskResponse(ServiceTask t) {
        return new ServiceTaskResponse(
                t.getId(), t.getTitle(), t.getDescription(), t.isMandatory(),
                t.isCompleted(), t.getCompletedBy() != null ? t.getCompletedBy().getFullName() : null,
                t.getCompletedAt(), t.getNotes(), t.getSortOrder()
        );
    }

    public ServiceRequestResponse toServiceRequestResponse(
            ServiceRequest sr, Long invoiceId, PaymentStatus paymentStatus,
            boolean hasFeedback, List<ServiceTask> tasks
    ) {
        Vehicle v = sr.getVehicle();
        return new ServiceRequestResponse(
                sr.getId(), sr.getRequestNumber(),
                sr.getAppointment() != null ? sr.getAppointment().getId() : null,
                sr.getAppointment() != null ? sr.getAppointment().getBookingReference() : null,
                sr.getCustomer().getId(), sr.getCustomer().getFullName(),
                sr.getCustomer().getEmail(), sr.getCustomer().getMobileNumber(),
                v.getId(), v.getRegistrationNumber(),
                v.getManufacturer() + " " + v.getModel(), v.getVehicleType(),
                sr.getServiceType().getId(), sr.getServiceType().getName(),
                sr.getServiceType().getRecommendedSpecialization(),
                sr.getAdvisor() != null ? sr.getAdvisor().getId() : null,
                sr.getAdvisor() != null ? sr.getAdvisor().getFullName() : null,
                sr.getMechanic() != null ? sr.getMechanic().getId() : null,
                sr.getMechanic() != null ? sr.getMechanic().getFullName() : null,
                sr.getStatus(), sr.getPriority(), sr.getCurrentMileage(),
                sr.getCustomerComplaints(), sr.getInspectionFindings(),
                sr.getEstimatedCompletionTime(), sr.getEstimatedLaborCharges(),
                sr.getEstimatedPartsCharges(), sr.getEstimatedTotalCost(),
                sr.getApprovalStatus(), sr.getActualStartTime(), sr.getActualCompletionTime(),
                sr.getDeliveredAt(), sr.getQualityCheckPassed(), sr.getQualityCheckNotes(),
                sr.getFinalServiceNotes(), sr.getTechnicalFindings(),
                sr.getNextServiceDate(), sr.getNextServiceOdometer(),
                invoiceId, paymentStatus, hasFeedback,
                tasks != null ? tasks.stream().map(this::toTaskResponse).toList() : List.of(),
                sr.getCreatedAt(), sr.getUpdatedAt()
        );
    }

    public StatusHistoryResponse toStatusHistoryResponse(ServiceStatusHistory h) {
        return new StatusHistoryResponse(
                h.getId(), h.getPreviousStatus(), h.getNewStatus(),
                h.getUpdatedBy().getFullName(), h.getUpdatedBy().getRole().name(),
                h.getRemarks(), h.getCreatedAt()
        );
    }

    public EstimateResponse toEstimateResponse(ServiceEstimate e) {
        List<EstimateItemResponse> items = e.getItems().stream()
                .map(i -> new EstimateItemResponse(
                        i.getId(), i.getItemType(), i.getDescription(),
                        i.getQuantity(), i.getUnitPrice(), i.getTaxRate(), i.getLineTotal()))
                .toList();
        return new EstimateResponse(
                e.getId(), e.getServiceRequest().getId(), e.getServiceRequest().getRequestNumber(),
                e.getRevisionNumber(), e.getStatus(),
                e.getLaborTotal(), e.getPartsTotal(), e.getAdditionalCharges(),
                e.getDiscountAmount(), e.getTaxAmount(), e.getGrandTotal(),
                e.getNotes(), e.getCustomerRemarks(),
                e.getCreatedBy().getFullName(),
                e.getDecidedBy() != null ? e.getDecidedBy().getFullName() : null,
                e.getDecidedAt(), items, e.getCreatedAt()
        );
    }

    public SparePartResponse toSparePartResponse(SparePart p) {
        return new SparePartResponse(
                p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getManufacturer(),
                p.getSupplier() != null ? p.getSupplier().getId() : null,
                p.getSupplier() != null ? p.getSupplier().getName() : null,
                p.getCompatibleVehicleTypes(), p.getPurchasePrice(), p.getSellingPrice(),
                p.getTaxRate(), p.getAvailableQuantity(), p.getReservedQuantity(),
                p.getUnreservedQuantity(), p.getReorderLevel(), p.getStorageLocation(),
                p.getAvailableQuantity() <= p.getReorderLevel(),
                p.getAvailableQuantity() == 0,
                p.isActive(), p.getUpdatedAt()
        );
    }

    public InventoryTransactionResponse toInvTxResponse(InventoryTransaction tx) {
        return new InventoryTransactionResponse(
                tx.getId(), tx.getSparePart().getId(), tx.getSparePart().getSku(),
                tx.getSparePart().getName(),
                tx.getServiceRequest() != null ? tx.getServiceRequest().getId() : null,
                tx.getServiceRequest() != null ? tx.getServiceRequest().getRequestNumber() : null,
                tx.getTransactionType(), tx.getQuantityDelta(),
                tx.getPreviousAvailable(), tx.getNewAvailable(),
                tx.getPreviousReserved(), tx.getNewReserved(),
                tx.getUnitPrice(), tx.getPerformedBy().getFullName(),
                tx.getNotes(), tx.getCreatedAt()
        );
    }

    public PartsUsageResponse toPartsUsageResponse(PartsUsage u) {
        int net = u.getNetQuantity();
        return new PartsUsageResponse(
                u.getId(), u.getServiceRequest().getId(),
                u.getSparePart().getId(), u.getSparePart().getSku(), u.getSparePart().getName(),
                u.getStatus(), u.getQuantity(), u.getReturnedQuantity(), net,
                u.getUnitPriceSnapshot(), u.getTaxRateSnapshot(),
                MoneyUtil.lineSubtotal(u.getUnitPriceSnapshot(), net),
                u.getRequestedBy().getFullName(), u.getRemarks(), u.getCreatedAt()
        );
    }

    public InvoiceResponse toInvoiceResponse(Invoice inv) {
        List<InvoiceItemResponse> items = inv.getItems().stream()
                .map(i -> new InvoiceItemResponse(
                        i.getId(), i.getItemType(), i.getDescription(), i.getQuantity(),
                        i.getUnitPrice(), i.getTaxRate(), i.getTaxAmount(), i.getLineTotal()))
                .toList();
        Vehicle v = inv.getVehicle();
        return new InvoiceResponse(
                inv.getId(), inv.getInvoiceNumber(),
                inv.getServiceRequest().getId(), inv.getServiceRequest().getRequestNumber(),
                inv.getCustomer().getId(), inv.getCustomer().getFullName(),
                inv.getCustomer().getEmail(), inv.getCustomer().getMobileNumber(),
                v.getId(), v.getRegistrationNumber(),
                v.getManufacturer() + " " + v.getModel(),
                inv.getInvoiceDate(), inv.isFinalized(),
                inv.getLaborCharges(), inv.getPartsCharges(), inv.getAdditionalCharges(),
                inv.getDiscountAmount(), inv.getSubtotal(), inv.getTaxAmount(),
                inv.getGrandTotal(), inv.getAmountPaid(), inv.getOutstandingAmount(),
                inv.getPaymentStatus(), inv.getNotes(),
                inv.getServiceCenterName(), inv.getServiceCenterAddress(),
                inv.getServiceCenterPhone(), inv.getServiceCenterTaxId(),
                items, inv.getCreatedAt()
        );
    }

    public PaymentResponse toPaymentResponse(Payment p) {
        return new PaymentResponse(
                p.getId(), p.getPaymentReference(),
                p.getInvoice().getId(), p.getInvoice().getInvoiceNumber(),
                p.getAmount(), p.getPaymentMethod(), p.getStatus(), p.isSimulated(),
                p.getTransactionNote(), p.getRecordedBy().getFullName(), p.getPaidAt()
        );
    }

    public ReminderResponse toReminderResponse(MaintenanceReminder r) {
        Vehicle v = r.getVehicle();
        return new ReminderResponse(
                r.getId(), v.getId(), v.getRegistrationNumber(),
                v.getManufacturer() + " " + v.getModel(),
                r.getCustomer().getId(), r.getCustomer().getFullName(),
                r.getServiceType() != null ? r.getServiceType().getId() : null,
                r.getServiceType() != null ? r.getServiceType().getName() : null,
                r.getReminderType(), r.getDueDate(), r.getDueOdometer(),
                r.getStatus(), r.getLastNotifiedAt(), r.getNotes()
        );
    }

    public FeedbackResponse toFeedbackResponse(Feedback f) {
        Vehicle v = f.getServiceRequest().getVehicle();
        return new FeedbackResponse(
                f.getId(), f.getServiceRequest().getId(), f.getServiceRequest().getRequestNumber(),
                f.getCustomer().getId(), f.getCustomer().getFullName(),
                v.getRegistrationNumber(), v.getManufacturer() + " " + v.getModel(),
                f.getOverallRating(), f.getServiceQualityRating(),
                f.getStaffBehaviorRating(), f.getTimelinessRating(),
                f.getComments(), f.getCreatedAt(), f.getUpdatedAt()
        );
    }
}

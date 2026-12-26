package com.autocare360.entity;

import com.autocare360.enums.ApprovalStatus;
import com.autocare360.enums.ServicePriority;
import com.autocare360.enums.ServiceRequestStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "service_requests")
public class ServiceRequest extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_number", nullable = false, unique = true, length = 40)
    private String requestNumber;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id", unique = true)
    private Appointment appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_type_id", nullable = false)
    private ServiceType serviceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advisor_id")
    private User advisor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private User mechanic;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private ServiceRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private ServicePriority priority = ServicePriority.NORMAL;

    @Column(name = "current_mileage", nullable = false)
    private int currentMileage = 0;

    @Column(name = "customer_complaints", length = 1000)
    private String customerComplaints;

    @Column(name = "inspection_findings", length = 1000)
    private String inspectionFindings;

    @Column(name = "estimated_completion_time")
    private Instant estimatedCompletionTime;

    @Column(name = "estimated_labor_charges", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedLaborCharges = BigDecimal.ZERO;

    @Column(name = "estimated_parts_charges", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedPartsCharges = BigDecimal.ZERO;

    @Column(name = "estimated_total_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedTotalCost = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 30)
    private ApprovalStatus approvalStatus = ApprovalStatus.NOT_REQUIRED;

    @Column(name = "actual_start_time")
    private Instant actualStartTime;

    @Column(name = "actual_completion_time")
    private Instant actualCompletionTime;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "quality_check_passed")
    private Boolean qualityCheckPassed;

    @Column(name = "quality_check_notes", length = 1000)
    private String qualityCheckNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quality_checked_by")
    private User qualityCheckedBy;

    @Column(name = "quality_checked_at")
    private Instant qualityCheckedAt;

    @Column(name = "final_service_notes", length = 1000)
    private String finalServiceNotes;

    @Column(name = "technical_findings", length = 1000)
    private String technicalFindings;

    @Column(name = "next_service_date")
    private LocalDate nextServiceDate;

    @Column(name = "next_service_odometer")
    private Integer nextServiceOdometer;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRequestNumber() { return requestNumber; }
    public void setRequestNumber(String requestNumber) { this.requestNumber = requestNumber; }
    public Appointment getAppointment() { return appointment; }
    public void setAppointment(Appointment appointment) { this.appointment = appointment; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }
    public User getAdvisor() { return advisor; }
    public void setAdvisor(User advisor) { this.advisor = advisor; }
    public User getMechanic() { return mechanic; }
    public void setMechanic(User mechanic) { this.mechanic = mechanic; }
    public ServiceRequestStatus getStatus() { return status; }
    public void setStatus(ServiceRequestStatus status) { this.status = status; }
    public ServicePriority getPriority() { return priority; }
    public void setPriority(ServicePriority priority) { this.priority = priority; }
    public int getCurrentMileage() { return currentMileage; }
    public void setCurrentMileage(int currentMileage) { this.currentMileage = currentMileage; }
    public String getCustomerComplaints() { return customerComplaints; }
    public void setCustomerComplaints(String customerComplaints) { this.customerComplaints = customerComplaints; }
    public String getInspectionFindings() { return inspectionFindings; }
    public void setInspectionFindings(String inspectionFindings) { this.inspectionFindings = inspectionFindings; }
    public Instant getEstimatedCompletionTime() { return estimatedCompletionTime; }
    public void setEstimatedCompletionTime(Instant estimatedCompletionTime) { this.estimatedCompletionTime = estimatedCompletionTime; }
    public BigDecimal getEstimatedLaborCharges() { return estimatedLaborCharges; }
    public void setEstimatedLaborCharges(BigDecimal estimatedLaborCharges) { this.estimatedLaborCharges = estimatedLaborCharges; }
    public BigDecimal getEstimatedPartsCharges() { return estimatedPartsCharges; }
    public void setEstimatedPartsCharges(BigDecimal estimatedPartsCharges) { this.estimatedPartsCharges = estimatedPartsCharges; }
    public BigDecimal getEstimatedTotalCost() { return estimatedTotalCost; }
    public void setEstimatedTotalCost(BigDecimal estimatedTotalCost) { this.estimatedTotalCost = estimatedTotalCost; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public Instant getActualStartTime() { return actualStartTime; }
    public void setActualStartTime(Instant actualStartTime) { this.actualStartTime = actualStartTime; }
    public Instant getActualCompletionTime() { return actualCompletionTime; }
    public void setActualCompletionTime(Instant actualCompletionTime) { this.actualCompletionTime = actualCompletionTime; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
    public Boolean getQualityCheckPassed() { return qualityCheckPassed; }
    public void setQualityCheckPassed(Boolean qualityCheckPassed) { this.qualityCheckPassed = qualityCheckPassed; }
    public String getQualityCheckNotes() { return qualityCheckNotes; }
    public void setQualityCheckNotes(String qualityCheckNotes) { this.qualityCheckNotes = qualityCheckNotes; }
    public User getQualityCheckedBy() { return qualityCheckedBy; }
    public void setQualityCheckedBy(User qualityCheckedBy) { this.qualityCheckedBy = qualityCheckedBy; }
    public Instant getQualityCheckedAt() { return qualityCheckedAt; }
    public void setQualityCheckedAt(Instant qualityCheckedAt) { this.qualityCheckedAt = qualityCheckedAt; }
    public String getFinalServiceNotes() { return finalServiceNotes; }
    public void setFinalServiceNotes(String finalServiceNotes) { this.finalServiceNotes = finalServiceNotes; }
    public String getTechnicalFindings() { return technicalFindings; }
    public void setTechnicalFindings(String technicalFindings) { this.technicalFindings = technicalFindings; }
    public LocalDate getNextServiceDate() { return nextServiceDate; }
    public void setNextServiceDate(LocalDate nextServiceDate) { this.nextServiceDate = nextServiceDate; }
    public Integer getNextServiceOdometer() { return nextServiceOdometer; }
    public void setNextServiceOdometer(Integer nextServiceOdometer) { this.nextServiceOdometer = nextServiceOdometer; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}

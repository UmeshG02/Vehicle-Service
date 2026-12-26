package com.autocare360.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "job_cards")
public class JobCard extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_card_number", nullable = false, unique = true, length = 40)
    private String jobCardNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_request_id", nullable = false, unique = true)
    private ServiceRequest serviceRequest;

    @Column(name = "required_repairs", length = 1500)
    private String requiredRepairs;

    @Column(name = "required_parts_notes", length = 1000)
    private String requiredPartsNotes;

    @Column(name = "checklist_summary", length = 1000)
    private String checklistSummary;

    @Column(name = "vehicle_condition_notes", length = 1000)
    private String vehicleConditionNotes;

    @Column(name = "qr_payload", nullable = false, length = 200)
    private String qrPayload;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getJobCardNumber() { return jobCardNumber; }
    public void setJobCardNumber(String jobCardNumber) { this.jobCardNumber = jobCardNumber; }
    public ServiceRequest getServiceRequest() { return serviceRequest; }
    public void setServiceRequest(ServiceRequest serviceRequest) { this.serviceRequest = serviceRequest; }
    public String getRequiredRepairs() { return requiredRepairs; }
    public void setRequiredRepairs(String requiredRepairs) { this.requiredRepairs = requiredRepairs; }
    public String getRequiredPartsNotes() { return requiredPartsNotes; }
    public void setRequiredPartsNotes(String requiredPartsNotes) { this.requiredPartsNotes = requiredPartsNotes; }
    public String getChecklistSummary() { return checklistSummary; }
    public void setChecklistSummary(String checklistSummary) { this.checklistSummary = checklistSummary; }
    public String getVehicleConditionNotes() { return vehicleConditionNotes; }
    public void setVehicleConditionNotes(String vehicleConditionNotes) { this.vehicleConditionNotes = vehicleConditionNotes; }
    public String getQrPayload() { return qrPayload; }
    public void setQrPayload(String qrPayload) { this.qrPayload = qrPayload; }
}

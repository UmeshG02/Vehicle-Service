package com.autocare360.entity;

import com.autocare360.enums.ReminderStatus;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_reminders", uniqueConstraints = {
        @UniqueConstraint(name = "uk_reminder_unique", columnNames = {"vehicle_id", "reminder_type", "due_date"})
})
public class MaintenanceReminder extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_type_id")
    private ServiceType serviceType;

    @Column(name = "reminder_type", nullable = false, length = 80)
    private String reminderType;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "due_odometer")
    private Integer dueOdometer;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private ReminderStatus status = ReminderStatus.UPCOMING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_service_request_id")
    private ServiceRequest sourceServiceRequest;

    @Column(name = "notified_upcoming", nullable = false)
    private boolean notifiedUpcoming = false;

    @Column(name = "notified_due", nullable = false)
    private boolean notifiedDue = false;

    @Column(name = "notified_overdue", nullable = false)
    private boolean notifiedOverdue = false;

    @Column(name = "last_notified_at")
    private Instant lastNotifiedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }
    public String getReminderType() { return reminderType; }
    public void setReminderType(String reminderType) { this.reminderType = reminderType; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public Integer getDueOdometer() { return dueOdometer; }
    public void setDueOdometer(Integer dueOdometer) { this.dueOdometer = dueOdometer; }
    public ReminderStatus getStatus() { return status; }
    public void setStatus(ReminderStatus status) { this.status = status; }
    public ServiceRequest getSourceServiceRequest() { return sourceServiceRequest; }
    public void setSourceServiceRequest(ServiceRequest sourceServiceRequest) { this.sourceServiceRequest = sourceServiceRequest; }
    public boolean isNotifiedUpcoming() { return notifiedUpcoming; }
    public void setNotifiedUpcoming(boolean notifiedUpcoming) { this.notifiedUpcoming = notifiedUpcoming; }
    public boolean isNotifiedDue() { return notifiedDue; }
    public void setNotifiedDue(boolean notifiedDue) { this.notifiedDue = notifiedDue; }
    public boolean isNotifiedOverdue() { return notifiedOverdue; }
    public void setNotifiedOverdue(boolean notifiedOverdue) { this.notifiedOverdue = notifiedOverdue; }
    public Instant getLastNotifiedAt() { return lastNotifiedAt; }
    public void setLastNotifiedAt(Instant lastNotifiedAt) { this.lastNotifiedAt = lastNotifiedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

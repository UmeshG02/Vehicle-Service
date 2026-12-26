package com.autocare360.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "feedback")
public class Feedback extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_request_id", nullable = false, unique = true)
    private ServiceRequest serviceRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @Column(name = "overall_rating", nullable = false)
    private int overallRating;

    @Column(name = "service_quality_rating", nullable = false)
    private int serviceQualityRating;

    @Column(name = "staff_behavior_rating", nullable = false)
    private int staffBehaviorRating;

    @Column(name = "timeliness_rating", nullable = false)
    private int timelinessRating;

    @Column(name = "comments", length = 1000)
    private String comments;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ServiceRequest getServiceRequest() { return serviceRequest; }
    public void setServiceRequest(ServiceRequest serviceRequest) { this.serviceRequest = serviceRequest; }
    public User getCustomer() { return customer; }
    public void setCustomer(User customer) { this.customer = customer; }
    public int getOverallRating() { return overallRating; }
    public void setOverallRating(int overallRating) { this.overallRating = overallRating; }
    public int getServiceQualityRating() { return serviceQualityRating; }
    public void setServiceQualityRating(int serviceQualityRating) { this.serviceQualityRating = serviceQualityRating; }
    public int getStaffBehaviorRating() { return staffBehaviorRating; }
    public void setStaffBehaviorRating(int staffBehaviorRating) { this.staffBehaviorRating = staffBehaviorRating; }
    public int getTimelinessRating() { return timelinessRating; }
    public void setTimelinessRating(int timelinessRating) { this.timelinessRating = timelinessRating; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
}

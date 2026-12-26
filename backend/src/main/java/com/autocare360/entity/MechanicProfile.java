package com.autocare360.entity;

import com.autocare360.enums.MechanicSpecialization;
import jakarta.persistence.*;

@Entity
@Table(name = "mechanic_profiles")
public class MechanicProfile extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "employee_id", nullable = false, unique = true, length = 40)
    private String employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "specialization", nullable = false, length = 50)
    private MechanicSpecialization specialization;

    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;

    @Column(name = "available", nullable = false)
    private boolean available = true;

    @Column(name = "max_active_jobs", nullable = false)
    private int maxActiveJobs = 4;

    @Column(name = "notes", length = 500)
    private String notes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public MechanicSpecialization getSpecialization() { return specialization; }
    public void setSpecialization(MechanicSpecialization specialization) { this.specialization = specialization; }
    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public int getMaxActiveJobs() { return maxActiveJobs; }
    public void setMaxActiveJobs(int maxActiveJobs) { this.maxActiveJobs = maxActiveJobs; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

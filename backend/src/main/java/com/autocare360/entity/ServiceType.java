package com.autocare360.entity;

import com.autocare360.enums.MechanicSpecialization;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "service_types")
public class ServiceType extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "estimated_duration_minutes", nullable = false)
    private int estimatedDurationMinutes;

    @Column(name = "base_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "default_interval_days", nullable = false)
    private int defaultIntervalDays = 180;

    @Column(name = "default_interval_km", nullable = false)
    private int defaultIntervalKm = 10000;

    @Column(name = "tax_rate", precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommended_specialization", length = 50)
    private MechanicSpecialization recommendedSpecialization;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public void setEstimatedDurationMinutes(int estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public int getDefaultIntervalDays() { return defaultIntervalDays; }
    public void setDefaultIntervalDays(int defaultIntervalDays) { this.defaultIntervalDays = defaultIntervalDays; }
    public int getDefaultIntervalKm() { return defaultIntervalKm; }
    public void setDefaultIntervalKm(int defaultIntervalKm) { this.defaultIntervalKm = defaultIntervalKm; }
    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }
    public MechanicSpecialization getRecommendedSpecialization() { return recommendedSpecialization; }
    public void setRecommendedSpecialization(MechanicSpecialization recommendedSpecialization) { this.recommendedSpecialization = recommendedSpecialization; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}

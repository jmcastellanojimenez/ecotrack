package com.lite.ecotrack.tracking.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "activities")
public class Activity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String activityType;

    @Column(nullable = false)
    private Double carbonFootprint;

    @Column(nullable = false)
    private LocalDateTime timestamp = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) {
        if (activityType == null || activityType.isBlank()) {
            throw new IllegalArgumentException("activityType must not be blank");
        }
        // basic allow list
        String type = activityType.toLowerCase();
        if (!(type.equals("transport") || type.equals("energy") || type.equals("waste") || type.equals("food"))) {
            throw new IllegalArgumentException("Unsupported activityType: " + activityType);
        }
        this.activityType = activityType;
    }

    public Double getCarbonFootprint() { return carbonFootprint; }
    public void setCarbonFootprint(Double carbonFootprint) { this.carbonFootprint = carbonFootprint; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    // Domain behavior
    public double calculateCarbonImpact() {
        return this.carbonFootprint == null ? 0.0 : this.carbonFootprint;
    }

    public boolean isHighEmission() {
        return calculateCarbonImpact() > 10.0;
    }
}

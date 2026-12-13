package com.shieldmutual.damage_assessment_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity representing a vehicle damage assessment stored in {@code damage_assessments}.
 */
@Entity
@Table(name = "damage_assessments")
public class DamageAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @NotBlank(message = "Claim ID is required")
    @Size(max = 100, message = "Claim ID must not exceed 100 characters")
    @Column(name = "claim_id", nullable = false, length = 100)
    private String claimId;

    @NotBlank(message = "Image ID is required")
    @Size(max = 255, message = "Image ID must not exceed 255 characters")
    @Column(name = "image_id", nullable = false, length = 255)
    private String imageId;

    @NotBlank(message = "Damage description is required")
    @Size(max = 2000, message = "Damage description must not exceed 2000 characters")
    @Column(name = "damage_description", nullable = false, length = 2000)
    private String damageDescription;

    @NotBlank(message = "Damage severity is required")
    @Size(max = 30, message = "Damage severity must not exceed 30 characters")
    @Column(name = "damage_severity", nullable = false, length = 30)
    private String damageSeverity;

    @NotNull(message = "Estimated cost is required")
    @DecimalMin(value = "0.00", message = "Estimated cost must be zero or greater")
    @Digits(integer = 10, fraction = 2, message = "Estimated cost must have up to 10 integer digits and 2 decimal places")
    @Column(name = "estimated_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedCost;

    @NotBlank(message = "Assessment status is required")
    @Size(max = 30, message = "Assessment status must not exceed 30 characters")
    @Column(name = "assessment_status", nullable = false, length = 30)
    private String assessmentStatus;

    @Column(name = "assessed_at", nullable = false)
    private LocalDateTime assessedAt;

    public DamageAssessment() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.assessedAt == null) {
            this.assessedAt = LocalDateTime.now();
        }
        if (this.assessmentStatus == null || this.assessmentStatus.isBlank()) {
            this.assessmentStatus = AssessmentStatus.PENDING.name();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getClaimId() {
        return claimId;
    }

    public void setClaimId(String claimId) {
        this.claimId = claimId;
    }

    public String getImageId() {
        return imageId;
    }

    public void setImageId(String imageId) {
        this.imageId = imageId;
    }

    public String getDamageDescription() {
        return damageDescription;
    }

    public void setDamageDescription(String damageDescription) {
        this.damageDescription = damageDescription;
    }

    public String getDamageSeverity() {
        return damageSeverity;
    }

    public void setDamageSeverity(String damageSeverity) {
        this.damageSeverity = damageSeverity;
    }

    public BigDecimal getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(BigDecimal estimatedCost) {
        this.estimatedCost = estimatedCost;
    }

    public String getAssessmentStatus() {
        return assessmentStatus;
    }

    public void setAssessmentStatus(String assessmentStatus) {
        this.assessmentStatus = assessmentStatus;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    public void setAssessedAt(LocalDateTime assessedAt) {
        this.assessedAt = assessedAt;
    }
}

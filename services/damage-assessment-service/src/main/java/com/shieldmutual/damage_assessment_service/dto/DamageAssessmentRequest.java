package com.shieldmutual.damage_assessment_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request payload for creating or updating a damage assessment.
 */
public record DamageAssessmentRequest(
        @NotBlank(message = "Claim ID is required")
        @Size(max = 100, message = "Claim ID must not exceed 100 characters")
        String claimId,

        @NotBlank(message = "Image ID is required")
        @Size(max = 255, message = "Image ID must not exceed 255 characters")
        String imageId,

        @NotBlank(message = "Damage description is required")
        @Size(max = 2000, message = "Damage description must not exceed 2000 characters")
        String damageDescription,

        @NotBlank(message = "Damage severity is required")
        @Size(max = 30, message = "Damage severity must not exceed 30 characters")
        String damageSeverity,

        @NotNull(message = "Estimated cost is required")
        @DecimalMin(value = "0.00", message = "Estimated cost must be zero or greater")
        @Digits(integer = 10, fraction = 2, message = "Estimated cost must have up to 10 integer digits and 2 decimal places")
        BigDecimal estimatedCost,

        @Size(max = 30, message = "Assessment status must not exceed 30 characters")
        String assessmentStatus,

        LocalDateTime assessedAt
) {
}

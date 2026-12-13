package com.shieldmutual.damage_assessment_service.dto;

import com.shieldmutual.damage_assessment_service.entity.DamageAssessment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response payload returned by the Damage Assessment REST API.
 */
public record DamageAssessmentResponse(
        UUID id,
        String claimId,
        String imageId,
        String damageDescription,
        String damageSeverity,
        BigDecimal estimatedCost,
        String assessmentStatus,
        LocalDateTime assessedAt
) {
    /**
     * Maps a {@link DamageAssessment} entity to an API response DTO.
     */
    public static DamageAssessmentResponse fromEntity(DamageAssessment assessment) {
        return new DamageAssessmentResponse(
                assessment.getId(),
                assessment.getClaimId(),
                assessment.getImageId(),
                assessment.getDamageDescription(),
                assessment.getDamageSeverity(),
                assessment.getEstimatedCost(),
                assessment.getAssessmentStatus(),
                assessment.getAssessedAt()
        );
    }
}

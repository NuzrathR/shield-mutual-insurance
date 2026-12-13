package com.shieldmutual.damage_assessment_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating only the status of a damage assessment.
 */
public record AssessmentStatusUpdateRequest(
        @NotBlank(message = "Assessment status is required")
        @Size(max = 30, message = "Assessment status must not exceed 30 characters")
        String assessmentStatus
) {
}

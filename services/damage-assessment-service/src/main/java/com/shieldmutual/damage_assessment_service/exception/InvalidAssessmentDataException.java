package com.shieldmutual.damage_assessment_service.exception;

/**
 * Thrown when assessment severity, status, or business input values are invalid.
 */
public class InvalidAssessmentDataException extends RuntimeException {

    public InvalidAssessmentDataException(String message) {
        super(message);
    }
}

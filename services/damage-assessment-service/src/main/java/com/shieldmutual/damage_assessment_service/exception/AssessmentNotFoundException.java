package com.shieldmutual.damage_assessment_service.exception;

/**
 * Thrown when a requested damage assessment record cannot be found.
 */
public class AssessmentNotFoundException extends RuntimeException {

    public AssessmentNotFoundException(String message) {
        super(message);
    }
}

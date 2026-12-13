package com.shieldmutual.damage_assessment_service.entity;

import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Supported lifecycle statuses for a damage assessment.
 */
public enum AssessmentStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    APPROVED,
    REJECTED;

    private static final List<String> ALLOWED_VALUES = Arrays.stream(values())
            .map(Enum::name)
            .toList();

    /**
     * Trims, uppercases, and validates the provided assessment status string.
     */
    public static String normalizeAndValidate(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidAssessmentDataException(
                    "Assessment status is required. Allowed values: " + String.join(", ", ALLOWED_VALUES)
            );
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_VALUES.contains(normalized)) {
            throw new InvalidAssessmentDataException(
                    "Invalid assessment status '" + value.trim() + "'. Allowed values: "
                            + String.join(", ", ALLOWED_VALUES)
            );
        }
        return normalized;
    }

    public static List<String> allowedValues() {
        return ALLOWED_VALUES;
    }
}

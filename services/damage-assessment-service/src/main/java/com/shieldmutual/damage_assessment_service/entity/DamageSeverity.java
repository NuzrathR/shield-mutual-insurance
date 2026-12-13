package com.shieldmutual.damage_assessment_service.entity;

import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Supported damage severity classifications for vehicle damage assessments.
 */
public enum DamageSeverity {
    MINOR,
    MODERATE,
    SEVERE,
    TOTAL_LOSS;

    private static final List<String> ALLOWED_VALUES = Arrays.stream(values())
            .map(Enum::name)
            .toList();

    /**
     * Trims, uppercases, and validates the provided severity string.
     */
    public static String normalizeAndValidate(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidAssessmentDataException(
                    "Damage severity is required. Allowed values: " + String.join(", ", ALLOWED_VALUES)
            );
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_VALUES.contains(normalized)) {
            throw new InvalidAssessmentDataException(
                    "Invalid damage severity '" + value.trim() + "'. Allowed values: "
                            + String.join(", ", ALLOWED_VALUES)
            );
        }
        return normalized;
    }

    public static List<String> allowedValues() {
        return ALLOWED_VALUES;
    }
}

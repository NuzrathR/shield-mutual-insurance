package com.shieldmutual.damage_assessment_service.service;

import com.shieldmutual.damage_assessment_service.dto.AssessmentStatusUpdateRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentResponse;
import com.shieldmutual.damage_assessment_service.entity.DamageAssessment;
import com.shieldmutual.damage_assessment_service.exception.AssessmentNotFoundException;
import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;
import com.shieldmutual.damage_assessment_service.repository.DamageAssessmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DamageAssessmentServiceTest {

    @Mock
    private DamageAssessmentRepository repository;

    @InjectMocks
    private DamageAssessmentService service;

    @Test
    void createAssessment_normalizesSeverityAndDefaultsStatusToPending() {
        when(repository.save(any(DamageAssessment.class))).thenAnswer(invocation -> {
            DamageAssessment entity = invocation.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        DamageAssessmentRequest request = new DamageAssessmentRequest(
                " CLM-200 ",
                " IMG-200 ",
                " Scratched passenger door ",
                "minor",
                new BigDecimal("45000.00"),
                null,
                null
        );

        DamageAssessmentResponse response = service.createAssessment(request);

        assertNotNull(response.id());
        assertEquals("CLM-200", response.claimId());
        assertEquals("IMG-200", response.imageId());
        assertEquals("MINOR", response.damageSeverity());
        assertEquals("PENDING", response.assessmentStatus());
        assertNotNull(response.assessedAt());
    }

    @Test
    void createAssessment_whenInvalidSeverity_throwsInvalidAssessmentDataException() {
        DamageAssessmentRequest request = new DamageAssessmentRequest(
                "CLM-200",
                "IMG-200",
                "Dent",
                "EXTREME",
                new BigDecimal("1000.00"),
                null,
                null
        );

        assertThrows(InvalidAssessmentDataException.class, () -> service.createAssessment(request));
    }

    @Test
    void getAssessmentsByClaimId_returnsMatchingRecords() {
        DamageAssessment entity = sampleEntity(UUID.randomUUID());
        when(repository.findByClaimIdOrderByAssessedAtDesc("CLM-200")).thenReturn(List.of(entity));

        List<DamageAssessmentResponse> results = service.getAssessmentsByClaimId(" CLM-200 ");

        assertEquals(1, results.size());
        assertEquals("CLM-200", results.get(0).claimId());
    }

    @Test
    void updateAssessmentStatus_normalizesAndUpdatesStatus() {
        UUID id = UUID.randomUUID();
        DamageAssessment entity = sampleEntity(id);
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any(DamageAssessment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DamageAssessmentResponse updated = service.updateAssessmentStatus(
                id,
                new AssessmentStatusUpdateRequest("approved")
        );

        assertEquals("APPROVED", updated.assessmentStatus());
        verify(repository).save(entity);
    }

    @Test
    void getAssessmentById_whenMissing_throwsAssessmentNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(AssessmentNotFoundException.class, () -> service.getAssessmentById(id));
    }

    private DamageAssessment sampleEntity(UUID id) {
        DamageAssessment entity = new DamageAssessment();
        entity.setId(id);
        entity.setClaimId("CLM-200");
        entity.setImageId("IMG-200");
        entity.setDamageDescription("Door dent");
        entity.setDamageSeverity("MODERATE");
        entity.setEstimatedCost(new BigDecimal("50000.00"));
        entity.setAssessmentStatus("PENDING");
        entity.setAssessedAt(LocalDateTime.of(2026, 12, 13, 10, 0, 0));
        return entity;
    }
}

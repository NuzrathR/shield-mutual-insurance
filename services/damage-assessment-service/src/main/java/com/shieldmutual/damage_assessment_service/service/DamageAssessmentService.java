package com.shieldmutual.damage_assessment_service.service;

import com.shieldmutual.damage_assessment_service.dto.AssessmentStatusUpdateRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentResponse;
import com.shieldmutual.damage_assessment_service.entity.AssessmentStatus;
import com.shieldmutual.damage_assessment_service.entity.DamageAssessment;
import com.shieldmutual.damage_assessment_service.entity.DamageSeverity;
import com.shieldmutual.damage_assessment_service.exception.AssessmentNotFoundException;
import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;
import com.shieldmutual.damage_assessment_service.repository.DamageAssessmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Business logic for creating, querying, updating, and deleting damage assessments.
 */
@Service
@Transactional
public class DamageAssessmentService {

    private final DamageAssessmentRepository damageAssessmentRepository;

    public DamageAssessmentService(DamageAssessmentRepository damageAssessmentRepository) {
        this.damageAssessmentRepository = damageAssessmentRepository;
    }

    public DamageAssessmentResponse createAssessment(DamageAssessmentRequest request) {
        DamageAssessment assessment = new DamageAssessment();
        applyRequestFields(assessment, request, true);
        DamageAssessment saved = damageAssessmentRepository.save(assessment);
        return DamageAssessmentResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<DamageAssessmentResponse> getAllAssessments() {
        return damageAssessmentRepository.findAllByOrderByAssessedAtDesc()
                .stream()
                .map(DamageAssessmentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public DamageAssessmentResponse getAssessmentById(UUID id) {
        return DamageAssessmentResponse.fromEntity(findAssessmentOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<DamageAssessmentResponse> getAssessmentsByClaimId(String claimId) {
        if (claimId == null || claimId.isBlank()) {
            throw new InvalidAssessmentDataException("Claim ID is required");
        }
        return damageAssessmentRepository.findByClaimIdOrderByAssessedAtDesc(claimId.trim())
                .stream()
                .map(DamageAssessmentResponse::fromEntity)
                .toList();
    }

    public DamageAssessmentResponse updateAssessment(UUID id, DamageAssessmentRequest request) {
        DamageAssessment existing = findAssessmentOrThrow(id);
        applyRequestFields(existing, request, false);
        DamageAssessment updated = damageAssessmentRepository.save(existing);
        return DamageAssessmentResponse.fromEntity(updated);
    }

    public DamageAssessmentResponse updateAssessmentStatus(UUID id, AssessmentStatusUpdateRequest request) {
        DamageAssessment existing = findAssessmentOrThrow(id);
        existing.setAssessmentStatus(AssessmentStatus.normalizeAndValidate(request.assessmentStatus()));
        DamageAssessment updated = damageAssessmentRepository.save(existing);
        return DamageAssessmentResponse.fromEntity(updated);
    }

    public void deleteAssessment(UUID id) {
        DamageAssessment existing = findAssessmentOrThrow(id);
        damageAssessmentRepository.delete(existing);
    }

    private DamageAssessment findAssessmentOrThrow(UUID id) {
        return damageAssessmentRepository.findById(id)
                .orElseThrow(() -> new AssessmentNotFoundException(
                        "Damage assessment not found with ID: " + id
                ));
    }

    private void applyRequestFields(
            DamageAssessment assessment,
            DamageAssessmentRequest request,
            boolean isCreate) {
        assessment.setClaimId(request.claimId().trim());
        assessment.setImageId(request.imageId().trim());
        assessment.setDamageDescription(request.damageDescription().trim());
        assessment.setDamageSeverity(DamageSeverity.normalizeAndValidate(request.damageSeverity()));
        assessment.setEstimatedCost(request.estimatedCost());

        if (request.assessmentStatus() != null && !request.assessmentStatus().isBlank()) {
            assessment.setAssessmentStatus(AssessmentStatus.normalizeAndValidate(request.assessmentStatus()));
        } else if (isCreate && (assessment.getAssessmentStatus() == null || assessment.getAssessmentStatus().isBlank())) {
            assessment.setAssessmentStatus(AssessmentStatus.PENDING.name());
        }

        if (request.assessedAt() != null) {
            assessment.setAssessedAt(request.assessedAt());
        } else if (isCreate || assessment.getAssessedAt() == null) {
            assessment.setAssessedAt(LocalDateTime.now());
        }
    }
}

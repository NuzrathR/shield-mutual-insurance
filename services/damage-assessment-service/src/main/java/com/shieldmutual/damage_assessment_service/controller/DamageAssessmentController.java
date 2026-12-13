package com.shieldmutual.damage_assessment_service.controller;

import com.shieldmutual.damage_assessment_service.dto.AssessmentStatusUpdateRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentResponse;
import com.shieldmutual.damage_assessment_service.service.DamageAssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller exposing Damage Assessment lifecycle endpoints.
 */
@RestController
@RequestMapping("/api/assessments")
public class DamageAssessmentController {

    private final DamageAssessmentService damageAssessmentService;

    public DamageAssessmentController(DamageAssessmentService damageAssessmentService) {
        this.damageAssessmentService = damageAssessmentService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> response = new LinkedHashMap<>();
        response.put("service", "damage-assessment-service");
        response.put("serviceName", "Damage Assessment Service");
        response.put("status", "UP");
        response.put("message", "Damage Assessment Microservice is running successfully");
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<DamageAssessmentResponse> createAssessment(
            @Valid @RequestBody DamageAssessmentRequest request) {
        DamageAssessmentResponse created = damageAssessmentService.createAssessment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<DamageAssessmentResponse>> getAllAssessments() {
        return ResponseEntity.ok(damageAssessmentService.getAllAssessments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DamageAssessmentResponse> getAssessmentById(@PathVariable UUID id) {
        return ResponseEntity.ok(damageAssessmentService.getAssessmentById(id));
    }

    @GetMapping("/claim/{claimId}")
    public ResponseEntity<List<DamageAssessmentResponse>> getAssessmentsByClaimId(
            @PathVariable String claimId) {
        return ResponseEntity.ok(damageAssessmentService.getAssessmentsByClaimId(claimId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DamageAssessmentResponse> updateAssessment(
            @PathVariable UUID id,
            @Valid @RequestBody DamageAssessmentRequest request) {
        return ResponseEntity.ok(damageAssessmentService.updateAssessment(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DamageAssessmentResponse> updateAssessmentStatus(
            @PathVariable UUID id,
            @Valid @RequestBody AssessmentStatusUpdateRequest request) {
        return ResponseEntity.ok(damageAssessmentService.updateAssessmentStatus(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAssessment(@PathVariable UUID id) {
        damageAssessmentService.deleteAssessment(id);
        Map<String, String> response = new LinkedHashMap<>();
        response.put("message", "Damage assessment deleted successfully");
        response.put("id", id.toString());
        return ResponseEntity.ok(response);
    }
}

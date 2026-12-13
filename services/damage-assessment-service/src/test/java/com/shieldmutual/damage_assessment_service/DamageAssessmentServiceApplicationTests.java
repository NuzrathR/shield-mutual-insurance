package com.shieldmutual.damage_assessment_service;

import com.shieldmutual.damage_assessment_service.controller.DamageAssessmentController;
import com.shieldmutual.damage_assessment_service.dto.AssessmentStatusUpdateRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentRequest;
import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentResponse;
import com.shieldmutual.damage_assessment_service.exception.AssessmentNotFoundException;
import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class DamageAssessmentServiceApplicationTests {

    @Autowired
    private DamageAssessmentController controller;

    @Test
    void contextLoadsAndHealthReturnsUp() {
        ResponseEntity<Map<String, String>> health = controller.healthCheck();
        assertEquals(HttpStatus.OK, health.getStatusCode());
        assertNotNull(health.getBody());
        assertEquals("damage-assessment-service", health.getBody().get("service"));
        assertEquals("UP", health.getBody().get("status"));
    }

    @Test
    void fullAssessmentCrudLifecyclePersistsAndValidatesCorrectly() {
        DamageAssessmentRequest createRequest = new DamageAssessmentRequest(
                "CLM-20261213-0001",
                "claims/CLM-20261213-0001/front-bumper.jpg",
                "Front bumper crack and left headlight housing damage",
                "MODERATE",
                new BigDecimal("125000.00"),
                null,
                null
        );

        ResponseEntity<DamageAssessmentResponse> createResponse = controller.createAssessment(createRequest);
        assertEquals(HttpStatus.CREATED, createResponse.getStatusCode());
        DamageAssessmentResponse created = createResponse.getBody();
        assertNotNull(created);
        assertNotNull(created.id());
        assertEquals("CLM-20261213-0001", created.claimId());
        assertEquals("MODERATE", created.damageSeverity());
        assertEquals("PENDING", created.assessmentStatus());
        assertNotNull(created.assessedAt());

        ResponseEntity<List<DamageAssessmentResponse>> allResponse = controller.getAllAssessments();
        assertEquals(HttpStatus.OK, allResponse.getStatusCode());
        assertNotNull(allResponse.getBody());
        assertEquals(1, allResponse.getBody().size());

        ResponseEntity<DamageAssessmentResponse> byIdResponse = controller.getAssessmentById(created.id());
        assertEquals(HttpStatus.OK, byIdResponse.getStatusCode());
        assertNotNull(byIdResponse.getBody());
        assertEquals(created.id(), byIdResponse.getBody().id());

        ResponseEntity<List<DamageAssessmentResponse>> byClaimResponse =
                controller.getAssessmentsByClaimId("CLM-20261213-0001");
        assertEquals(HttpStatus.OK, byClaimResponse.getStatusCode());
        assertNotNull(byClaimResponse.getBody());
        assertEquals(1, byClaimResponse.getBody().size());

        DamageAssessmentRequest updateRequest = new DamageAssessmentRequest(
                "CLM-20261213-0001",
                "claims/CLM-20261213-0001/front-bumper.jpg",
                "Front bumper, left headlight, and radiator support replacement",
                "SEVERE",
                new BigDecimal("215000.00"),
                "COMPLETED",
                null
        );
        ResponseEntity<DamageAssessmentResponse> updatedResponse =
                controller.updateAssessment(created.id(), updateRequest);
        assertEquals(HttpStatus.OK, updatedResponse.getStatusCode());
        assertNotNull(updatedResponse.getBody());
        assertEquals("SEVERE", updatedResponse.getBody().damageSeverity());
        assertEquals("COMPLETED", updatedResponse.getBody().assessmentStatus());
        assertEquals(new BigDecimal("215000.00"), updatedResponse.getBody().estimatedCost());

        ResponseEntity<DamageAssessmentResponse> statusResponse = controller.updateAssessmentStatus(
                created.id(),
                new AssessmentStatusUpdateRequest("APPROVED")
        );
        assertEquals(HttpStatus.OK, statusResponse.getStatusCode());
        assertNotNull(statusResponse.getBody());
        assertEquals("APPROVED", statusResponse.getBody().assessmentStatus());

        assertThrows(
                InvalidAssessmentDataException.class,
                () -> controller.updateAssessmentStatus(created.id(), new AssessmentStatusUpdateRequest("UNKNOWN"))
        );

        ResponseEntity<Map<String, String>> deleteResponse = controller.deleteAssessment(created.id());
        assertEquals(HttpStatus.OK, deleteResponse.getStatusCode());

        assertThrows(
                AssessmentNotFoundException.class,
                () -> controller.getAssessmentById(created.id())
        );
    }
}

package com.shieldmutual.damage_assessment_service.controller;

import com.shieldmutual.damage_assessment_service.dto.DamageAssessmentResponse;
import com.shieldmutual.damage_assessment_service.exception.AssessmentNotFoundException;
import com.shieldmutual.damage_assessment_service.exception.GlobalExceptionHandler;
import com.shieldmutual.damage_assessment_service.exception.InvalidAssessmentDataException;
import com.shieldmutual.damage_assessment_service.service.DamageAssessmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DamageAssessmentController.class)
@Import(GlobalExceptionHandler.class)
class DamageAssessmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DamageAssessmentService damageAssessmentService;

    @Test
    void healthEndpoint_returnsUp() throws Exception {
        mockMvc.perform(get("/api/assessments/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("damage-assessment-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createAssessment_whenValid_returns201Created() throws Exception {
        UUID id = UUID.randomUUID();
        DamageAssessmentResponse response = sampleResponse(id, "CLM-101", "MODERATE", "PENDING");
        when(damageAssessmentService.createAssessment(any())).thenReturn(response);

        String payload = """
                {
                  "claimId": "CLM-101",
                  "imageId": "claims/CLM-101/photo1.jpg",
                  "damageDescription": "Rear bumper dent and taillight crack",
                  "damageSeverity": "MODERATE",
                  "estimatedCost": 85000.00
                }
                """;

        mockMvc.perform(post("/api/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.claimId").value("CLM-101"))
                .andExpect(jsonPath("$.damageSeverity").value("MODERATE"))
                .andExpect(jsonPath("$.assessmentStatus").value("PENDING"));
    }

    @Test
    void createAssessment_whenValidationFails_returns400BadRequest() throws Exception {
        String payload = """
                {
                  "claimId": "",
                  "imageId": "",
                  "damageDescription": "",
                  "damageSeverity": "",
                  "estimatedCost": -10.00
                }
                """;

        mockMvc.perform(post("/api/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.claimId").exists())
                .andExpect(jsonPath("$.details.imageId").exists())
                .andExpect(jsonPath("$.details.damageDescription").exists())
                .andExpect(jsonPath("$.details.damageSeverity").exists())
                .andExpect(jsonPath("$.details.estimatedCost").exists());
    }

    @Test
    void getAllAssessments_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        when(damageAssessmentService.getAllAssessments())
                .thenReturn(List.of(sampleResponse(id, "CLM-101", "MINOR", "COMPLETED")));

        mockMvc.perform(get("/api/assessments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].damageSeverity").value("MINOR"));
    }

    @Test
    void getAssessmentById_whenNotFound_returns404NotFound() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(damageAssessmentService.getAssessmentById(missingId))
                .thenThrow(new AssessmentNotFoundException("Damage assessment not found with ID: " + missingId));

        mockMvc.perform(get("/api/assessments/{id}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getAssessmentById_whenMalformedUuid_returns400BadRequest() throws Exception {
        mockMvc.perform(get("/api/assessments/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getAssessmentsByClaimId_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        when(damageAssessmentService.getAssessmentsByClaimId("CLM-101"))
                .thenReturn(List.of(sampleResponse(id, "CLM-101", "SEVERE", "APPROVED")));

        mockMvc.perform(get("/api/assessments/claim/CLM-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value("CLM-101"))
                .andExpect(jsonPath("$[0].assessmentStatus").value("APPROVED"));
    }

    @Test
    void updateAssessment_whenValid_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        DamageAssessmentResponse updated = sampleResponse(id, "CLM-101", "SEVERE", "COMPLETED");
        when(damageAssessmentService.updateAssessment(eq(id), any())).thenReturn(updated);

        String payload = """
                {
                  "claimId": "CLM-101",
                  "imageId": "claims/CLM-101/photo1.jpg",
                  "damageDescription": "Updated damage assessment after inspection",
                  "damageSeverity": "SEVERE",
                  "estimatedCost": 180000.00,
                  "assessmentStatus": "COMPLETED"
                }
                """;

        mockMvc.perform(put("/api/assessments/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.damageSeverity").value("SEVERE"))
                .andExpect(jsonPath("$.assessmentStatus").value("COMPLETED"));
    }

    @Test
    void updateAssessmentStatus_whenInvalid_returns400BadRequest() throws Exception {
        UUID id = UUID.randomUUID();
        when(damageAssessmentService.updateAssessmentStatus(eq(id), any()))
                .thenThrow(new InvalidAssessmentDataException("Invalid assessment status 'BAD'"));

        mockMvc.perform(patch("/api/assessments/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assessmentStatus\":\"BAD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deleteAssessment_whenFound_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(damageAssessmentService).deleteAssessment(id);

        mockMvc.perform(delete("/api/assessments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.message").value("Damage assessment deleted successfully"));
    }

    @Test
    void deleteAssessment_whenNotFound_returns404NotFound() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new AssessmentNotFoundException("Damage assessment not found with ID: " + id))
                .when(damageAssessmentService).deleteAssessment(id);

        mockMvc.perform(delete("/api/assessments/{id}", id))
                .andExpect(status().isNotFound());
    }

    private DamageAssessmentResponse sampleResponse(
            UUID id,
            String claimId,
            String severity,
            String statusValue) {
        return new DamageAssessmentResponse(
                id,
                claimId,
                "claims/" + claimId + "/photo1.jpg",
                "Rear bumper dent",
                severity,
                new BigDecimal("85000.00"),
                statusValue,
                LocalDateTime.of(2026, 12, 13, 10, 0, 0)
        );
    }
}

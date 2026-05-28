package com.aikgaps.aicgaps.service;

import com.aikgaps.aicgaps.dto.ClassificationResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobSchedulerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void classificationResultMapsIsValidFromAiJson() throws Exception {
        String json = "{\"isValid\":true,\"rejectionReason\":null,\"concepts\":[{\"topic\":\"Kubernetes\",\"priority\":\"HIGH\",\"contextNotes\":\"Cluster orchestration appears in the upload.\"}]}";

        ClassificationResult result = objectMapper.readValue(json, ClassificationResult.class);

        assertTrue(result.isValid());
        assertEquals(1, result.getConcepts().size());
    }

    @Test
    void resolveRejectionReasonUsesDefaultWhenNull() {
        assertEquals(
                "No technical or architectural developer concepts detected in the uploaded text.",
                JobScheduler.resolveRejectionReason(null)
        );
    }

    @Test
    void resolveRejectionReasonUsesDefaultWhenBlank() {
        assertEquals(
                "No technical or architectural developer concepts detected in the uploaded text.",
                JobScheduler.resolveRejectionReason("   ")
        );
    }

    @Test
    void resolveRejectionReasonKeepsProvidedReason() {
        assertEquals(
                "Custom model rejection",
                JobScheduler.resolveRejectionReason("Custom model rejection")
        );
    }
}

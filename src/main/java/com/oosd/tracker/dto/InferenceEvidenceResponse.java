package com.oosd.tracker.dto;

public record InferenceEvidenceResponse(
        Long observationId,
        String phenomenonName,
        String presence,
        String source
) {
}

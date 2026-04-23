package com.oosd.tracker.dto;

import java.util.List;

public record InferenceResponse(
        Long phenomenonId,
        String phenomenonName,
        String phenomenonTypeName,
        String strategyUsed,
        List<InferenceEvidenceResponse> evidence
) {
}

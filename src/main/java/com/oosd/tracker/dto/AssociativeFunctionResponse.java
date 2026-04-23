package com.oosd.tracker.dto;

import java.util.List;

public record AssociativeFunctionResponse(
        Long id,
        String name,
        Long productConceptId,
        String productConceptName,
        String strategyType,
        Double threshold,
        List<WeightResponse> weights
) {
    public record WeightResponse(Long conceptId, String conceptName, Double weight) {
    }
}

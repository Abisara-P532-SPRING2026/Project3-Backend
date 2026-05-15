package com.oosd.tracker.dto;

import com.oosd.tracker.domain.model.StrategyType;

import jakarta.validation.constraints.NotNull;

public record UpdateRuleStrategyRequest(
        @NotNull StrategyType strategyType,
        Double threshold
) {
}

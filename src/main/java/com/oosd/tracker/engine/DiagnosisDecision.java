package com.oosd.tracker.engine;

import java.util.List;

import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.StrategyType;

public record DiagnosisDecision(
        Phenomenon inferredPhenomenon,
        StrategyType strategyType,
        List<Observation> evidence
) {
}

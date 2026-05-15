package com.oosd.tracker.config;

import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.oosd.tracker.domain.model.StrategyType;
import com.oosd.tracker.strategy.DiagnosisStrategy;
import com.oosd.tracker.strategy.SimpleConjunctiveStrategy;
import com.oosd.tracker.strategy.WeightedScoringStrategy;

@Configuration
public class DiagnosisStrategyConfig {

    @Bean
    Map<StrategyType, DiagnosisStrategy> diagnosisStrategies(
            SimpleConjunctiveStrategy conjunctiveStrategy,
            WeightedScoringStrategy weightedScoringStrategy
    ) {
        return Map.of(
                StrategyType.CONJUNCTIVE, conjunctiveStrategy,
                StrategyType.WEIGHTED, weightedScoringStrategy
        );
    }
}

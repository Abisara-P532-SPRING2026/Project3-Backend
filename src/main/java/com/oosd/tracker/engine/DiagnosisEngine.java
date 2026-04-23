package com.oosd.tracker.engine;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.domain.model.StrategyType;
import com.oosd.tracker.strategy.DiagnosisStrategy;

@Service
public class DiagnosisEngine {

    private final Map<StrategyType, DiagnosisStrategy> diagnosisStrategies;
    private final InferenceObservationPreprocessor inferenceObservationPreprocessor;

    public DiagnosisEngine(
            Map<StrategyType, DiagnosisStrategy> diagnosisStrategies,
            InferenceObservationPreprocessor inferenceObservationPreprocessor
    ) {
        this.diagnosisStrategies = diagnosisStrategies;
        this.inferenceObservationPreprocessor = inferenceObservationPreprocessor;
    }

    public List<Phenomenon> infer(List<AssociativeFunction> rules, List<Observation> observations) {
        List<Observation> processedObservations = inferenceObservationPreprocessor.preprocess(observations);
        Set<Long> alreadyPresent = processedObservations.stream()
                .filter(observation -> observation.getStatus() == ObservationStatus.ACTIVE)
                .filter(CategoryObservation.class::isInstance)
                .map(CategoryObservation.class::cast)
                .filter(categoryObservation -> categoryObservation.getPresence() == Presence.PRESENT)
                .map(categoryObservation -> categoryObservation.getPhenomenon().getId())
                .collect(Collectors.toSet());

        return rules.stream()
                .filter(AssociativeFunction::isActive)
                .filter(rule -> strategyFor(rule).evaluate(rule, processedObservations))
                .map(AssociativeFunction::getProductConcept)
                .filter(product -> !alreadyPresent.contains(product.getId()))
                .distinct()
                .toList();
    }

    public List<DiagnosisDecision> inferWithEvidence(List<AssociativeFunction> rules, List<Observation> observations) {
        List<Observation> processedObservations = inferenceObservationPreprocessor.preprocess(observations);
        Set<Long> alreadyPresent = processedObservations.stream()
                .filter(observation -> observation.getStatus() == ObservationStatus.ACTIVE)
                .filter(CategoryObservation.class::isInstance)
                .map(CategoryObservation.class::cast)
                .filter(categoryObservation -> categoryObservation.getPresence() == Presence.PRESENT)
                .map(categoryObservation -> categoryObservation.getPhenomenon().getId())
                .collect(Collectors.toSet());

        return rules.stream()
                .filter(AssociativeFunction::isActive)
                .map(rule -> new RuleDecision(rule, strategyFor(rule)))
                .filter(ruleDecision -> ruleDecision.strategy.evaluate(ruleDecision.rule, processedObservations))
                .map(ruleDecision -> new DiagnosisDecision(
                        ruleDecision.rule.getProductConcept(),
                        ruleDecision.rule.getStrategyType(),
                        ruleDecision.strategy.evidence(ruleDecision.rule, processedObservations)
                ))
                .filter(decision -> !alreadyPresent.contains(decision.inferredPhenomenon().getId()))
                .toList();
    }

    private DiagnosisStrategy strategyFor(AssociativeFunction rule) {
        return diagnosisStrategies.getOrDefault(rule.getStrategyType(), diagnosisStrategies.get(StrategyType.CONJUNCTIVE));
    }

    private record RuleDecision(
            AssociativeFunction rule,
            DiagnosisStrategy strategy
    ) {
    }
}

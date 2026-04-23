package com.oosd.tracker.strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.AssociativeFunctionWeight;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.resource.AssociativeFunctionWeightResourceAccess;

@Service
public class WeightedScoringStrategy implements DiagnosisStrategy {

    private final AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess;

    public WeightedScoringStrategy(AssociativeFunctionWeightResourceAccess associativeFunctionWeightResourceAccess) {
        this.associativeFunctionWeightResourceAccess = associativeFunctionWeightResourceAccess;
    }

    @Override
    public boolean evaluate(AssociativeFunction rule, List<Observation> patientObservations) {
        double threshold = rule.getThreshold() != null ? rule.getThreshold() : 0.0;
        return score(rule, patientObservations) >= threshold;
    }

    @Override
    public List<Observation> evidence(AssociativeFunction rule, List<Observation> patientObservations) {
        Set<Long> argumentIds = rule.getArgumentConcepts().stream()
                .map(concept -> concept.getId())
                .collect(Collectors.toSet());
        return patientObservations.stream()
                .filter(observation -> observation.getSource() == ObservationSource.MANUAL)
                .filter(observation -> observation.getStatus() == ObservationStatus.ACTIVE)
                .filter(CategoryObservation.class::isInstance)
                .map(CategoryObservation.class::cast)
                .filter(categoryObservation -> categoryObservation.getPresence() == Presence.PRESENT)
                .filter(categoryObservation -> argumentIds.contains(categoryObservation.getPhenomenon().getId()))
                .map(Observation.class::cast)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private double score(AssociativeFunction rule, List<Observation> patientObservations) {
        Map<Long, Double> weightsByConceptId = associativeFunctionWeightResourceAccess
                .findByAssociativeFunctionId(rule.getId())
                .stream()
                .collect(Collectors.toMap(
                        weight -> weight.getArgumentConcept().getId(),
                        AssociativeFunctionWeight::getWeight,
                        (left, right) -> right
                ));
        Set<Long> presentIds = evidence(rule, patientObservations).stream()
                .map(CategoryObservation.class::cast)
                .map(categoryObservation -> categoryObservation.getPhenomenon().getId())
                .collect(Collectors.toSet());
        return presentIds.stream()
                .map(id -> weightsByConceptId.getOrDefault(id, 1.0))
                .reduce(0.0, Double::sum);
    }
}

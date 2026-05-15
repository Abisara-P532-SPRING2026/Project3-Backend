package com.oosd.tracker.strategy;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Presence;

@Service
public class SimpleConjunctiveStrategy implements DiagnosisStrategy {

    @Override
    public boolean evaluate(AssociativeFunction rule, List<Observation> patientObservations) {
        Set<Long> presentPhenomenonIds = evidence(rule, patientObservations).stream()
                .filter(CategoryObservation.class::isInstance)
                .map(CategoryObservation.class::cast)
                .map(categoryObservation -> categoryObservation.getPhenomenon().getId())
                .collect(Collectors.toSet());

        return rule.getArgumentConcepts().stream()
                .map(concept -> concept.getId())
                .allMatch(presentPhenomenonIds::contains);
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
                .toList();
    }
}

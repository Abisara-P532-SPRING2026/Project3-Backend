package com.oosd.tracker.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.AssociativeFunctionWeight;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.resource.AssociativeFunctionWeightResourceAccess;

@ExtendWith(MockitoExtension.class)
class WeightedScoringStrategyTest {

    @Mock
    private AssociativeFunctionWeightResourceAccess weightResource;

    @Test
    void evaluate_scoreMeetsThreshold_returnsTrue() {
        WeightedScoringStrategy strategy = new WeightedScoringStrategy(weightResource);
        Phenomenon poor = concept(1L, "Poor");
        Phenomenon fever = concept(2L, "Fever");
        AssociativeFunction rule = rule(11L, poor, fever, 1.5);
        when(weightResource.findByAssociativeFunctionId(11L)).thenReturn(List.of(
                weight(rule, poor, 1.0),
                weight(rule, fever, 1.0)
        ));

        boolean result = strategy.evaluate(rule, List.of(
                presentObs(poor, ObservationSource.MANUAL),
                presentObs(fever, ObservationSource.MANUAL)
        ));

        assertTrue(result);
    }

    @Test
    void evaluate_scoreBelowThreshold_returnsFalse() {
        WeightedScoringStrategy strategy = new WeightedScoringStrategy(weightResource);
        Phenomenon poor = concept(1L, "Poor");
        Phenomenon fever = concept(2L, "Fever");
        AssociativeFunction rule = rule(11L, poor, fever, 2.1);
        when(weightResource.findByAssociativeFunctionId(11L)).thenReturn(List.of(
                weight(rule, poor, 1.0),
                weight(rule, fever, 1.0)
        ));

        boolean result = strategy.evaluate(rule, List.of(
                presentObs(poor, ObservationSource.MANUAL),
                presentObs(fever, ObservationSource.MANUAL)
        ));

        assertFalse(result);
    }

    @Test
    void evidence_filtersOutInferredAndAbsent_returnsOnlyManualPresentEvidence() {
        WeightedScoringStrategy strategy = new WeightedScoringStrategy(weightResource);
        Phenomenon poor = concept(1L, "Poor");
        Phenomenon fever = concept(2L, "Fever");
        AssociativeFunction rule = rule(11L, poor, fever, 0.0);

        List<Observation> evidence = strategy.evidence(rule, List.of(
                presentObs(poor, ObservationSource.MANUAL),
                presentObs(fever, ObservationSource.INFERRED),
                absentObs(fever)
        ));

        assertEquals(1, evidence.size());
        assertEquals(poor.getId(), ((CategoryObservation) evidence.get(0)).getPhenomenon().getId());
    }

    private AssociativeFunction rule(Long id, Phenomenon a, Phenomenon b, Double threshold) {
        AssociativeFunction rule = new AssociativeFunction();
        rule.setId(id);
        rule.setArgumentConcepts(Set.of(a, b));
        rule.setThreshold(threshold);
        return rule;
    }

    private AssociativeFunctionWeight weight(AssociativeFunction rule, Phenomenon concept, double value) {
        AssociativeFunctionWeight w = new AssociativeFunctionWeight();
        w.setAssociativeFunction(rule);
        w.setArgumentConcept(concept);
        w.setWeight(value);
        return w;
    }

    private CategoryObservation presentObs(Phenomenon phenomenon, ObservationSource source) {
        CategoryObservation obs = new CategoryObservation();
        obs.setPhenomenon(phenomenon);
        obs.setPresence(Presence.PRESENT);
        obs.setStatus(ObservationStatus.ACTIVE);
        obs.setSource(source);
        return obs;
    }

    private CategoryObservation absentObs(Phenomenon phenomenon) {
        CategoryObservation obs = new CategoryObservation();
        obs.setPhenomenon(phenomenon);
        obs.setPresence(Presence.ABSENT);
        obs.setStatus(ObservationStatus.ACTIVE);
        obs.setSource(ObservationSource.MANUAL);
        return obs;
    }

    private Phenomenon concept(Long id, String name) {
        Phenomenon p = new Phenomenon();
        p.setId(id);
        p.setName(name);
        return p;
    }
}

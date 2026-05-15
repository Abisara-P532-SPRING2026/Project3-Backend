package com.oosd.tracker.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.oosd.tracker.domain.model.AssociativeFunction;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.domain.model.StrategyType;
import com.oosd.tracker.strategy.SimpleConjunctiveStrategy;

@ExtendWith(MockitoExtension.class)
class DiagnosisEngineTest {

    @Test
    void infer_ruleSatisfiedAndProductMissing_returnsInference() {
        DiagnosisEngine engine = new DiagnosisEngine(
                Map.of(StrategyType.CONJUNCTIVE, new SimpleConjunctiveStrategy()),
                new DefaultInferenceObservationPreprocessor()
        );
        Phenomenon poor = phenomenon(1L, "Poor");
        Phenomenon fever = phenomenon(2L, "Fever");
        Phenomenon highRisk = phenomenon(3L, "High Risk");
        AssociativeFunction rule = new AssociativeFunction();
        rule.setActive(true);
        rule.setStrategyType(StrategyType.CONJUNCTIVE);
        rule.setArgumentConcepts(Set.of(poor, fever));
        rule.setProductConcept(highRisk);

        List<Phenomenon> result = engine.infer(List.of(rule), List.of(
                observation(poor, Presence.PRESENT),
                observation(fever, Presence.PRESENT)
        ));

        assertEquals(1, result.size());
        assertEquals("High Risk", result.get(0).getName());
    }

    @Test
    void infer_productAlreadyPresent_returnsNoInference() {
        DiagnosisEngine engine = new DiagnosisEngine(
                Map.of(StrategyType.CONJUNCTIVE, new SimpleConjunctiveStrategy()),
                new DefaultInferenceObservationPreprocessor()
        );
        Phenomenon poor = phenomenon(1L, "Poor");
        Phenomenon fever = phenomenon(2L, "Fever");
        Phenomenon highRisk = phenomenon(3L, "High Risk");
        AssociativeFunction rule = new AssociativeFunction();
        rule.setActive(true);
        rule.setStrategyType(StrategyType.CONJUNCTIVE);
        rule.setArgumentConcepts(Set.of(poor, fever));
        rule.setProductConcept(highRisk);

        List<Phenomenon> result = engine.infer(List.of(rule), List.of(
                observation(poor, Presence.PRESENT),
                observation(fever, Presence.PRESENT),
                observation(highRisk, Presence.PRESENT)
        ));

        assertEquals(0, result.size());
    }

    private CategoryObservation observation(Phenomenon phenomenon, Presence presence) {
        CategoryObservation observation = new CategoryObservation();
        observation.setPhenomenon(phenomenon);
        observation.setPresence(presence);
        observation.setStatus(ObservationStatus.ACTIVE);
        return observation;
    }

    private Phenomenon phenomenon(Long id, String name) {
        PhenomenonType type = new PhenomenonType();
        type.setId(id + 100);
        type.setName("Type");
        Phenomenon phenomenon = new Phenomenon();
        phenomenon.setId(id);
        phenomenon.setName(name);
        phenomenon.setPhenomenonType(type);
        return phenomenon;
    }
}

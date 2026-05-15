package com.oosd.tracker.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.MeasurementKind;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.engine.ObservationValidationEngine;
import com.oosd.tracker.exception.ValidationException;

@ExtendWith(MockitoExtension.class)
class ObservationFactoryTest {

    private ObservationFactory observationFactory;
    private Patient patient;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        observationFactory = new ObservationFactory(new ObservationValidationEngine());
        patient = new Patient();
        patient.setId(1L);
        now = LocalDateTime.of(2026, 4, 12, 12, 0);
    }

    @Test
    void createMeasurement_quantitativePhenomenonAndValidUnit_returnsMeasurement() {
        PhenomenonType type = quantitativeType(Set.of("C"));

        Measurement measurement = observationFactory.createMeasurement(
                patient, type, BigDecimal.TEN, "C", null, now, now
        );

        assertEquals(type, measurement.getPhenomenonType());
        assertEquals("C", measurement.getUnit());
    }

    @Test
    void createMeasurement_qualitativePhenomenonType_throwsBadRequest() {
        PhenomenonType type = qualitativeType();

        assertThrows(ValidationException.class, () ->
                observationFactory.createMeasurement(patient, type, BigDecimal.ONE, "C", null, now, now));
    }

    @Test
    void createMeasurement_invalidUnit_isAcceptedByFactoryForDecoratorPipeline() {
        PhenomenonType type = quantitativeType(Set.of("mmHg"));

        Measurement measurement = observationFactory.createMeasurement(patient, type, BigDecimal.ONE, "C", null, now, now);
        assertEquals("C", measurement.getUnit());
    }

    @Test
    void createCategoryObservation_qualitativePhenomenonBelongsToType_returnsObservation() {
        PhenomenonType type = qualitativeType();
        Phenomenon phenomenon = new Phenomenon();
        phenomenon.setId(7L);
        phenomenon.setName("Poor");
        phenomenon.setPhenomenonType(type);
        type.setPhenomena(new LinkedHashSet<>(Set.of(phenomenon)));

        var observation = observationFactory.createCategoryObservation(
                patient, phenomenon, Presence.PRESENT, null, now, now
        );

        assertEquals(phenomenon, observation.getPhenomenon());
        assertEquals(Presence.PRESENT, observation.getPresence());
    }

    @Test
    void createCategoryObservation_quantitativePhenomenon_throwsBadRequest() {
        PhenomenonType type = quantitativeType(Set.of("C"));
        Phenomenon phenomenon = new Phenomenon();
        phenomenon.setId(7L);
        phenomenon.setPhenomenonType(type);

        assertThrows(ValidationException.class, () ->
                observationFactory.createCategoryObservation(patient, phenomenon, Presence.PRESENT, null, now, now));
    }

    @Test
    void createCategoryObservation_phenomenonNotOwnedByType_throwsBadRequest() {
        PhenomenonType type = qualitativeType();
        Phenomenon phenomenon = new Phenomenon();
        phenomenon.setId(8L);
        phenomenon.setPhenomenonType(type);
        type.setPhenomena(new LinkedHashSet<>());

        assertThrows(ValidationException.class, () ->
                observationFactory.createCategoryObservation(patient, phenomenon, Presence.PRESENT, null, now, now));
    }

    private PhenomenonType quantitativeType(Set<String> units) {
        PhenomenonType type = new PhenomenonType();
        type.setId(1L);
        type.setName("Temperature");
        type.setMeasurementKind(MeasurementKind.QUANTITATIVE);
        type.setAllowedUnits(new LinkedHashSet<>(units));
        return type;
    }

    private PhenomenonType qualitativeType() {
        PhenomenonType type = new PhenomenonType();
        type.setId(2L);
        type.setName("Condition");
        type.setMeasurementKind(MeasurementKind.QUALITATIVE);
        return type;
    }
}

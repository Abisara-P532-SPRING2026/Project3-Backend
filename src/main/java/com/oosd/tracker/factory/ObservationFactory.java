package com.oosd.tracker.factory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.Presence;
import com.oosd.tracker.domain.model.Protocol;
import com.oosd.tracker.engine.ObservationValidationEngine;

@Component
public class ObservationFactory {

    private final ObservationValidationEngine observationValidationEngine;

    public ObservationFactory(ObservationValidationEngine observationValidationEngine) {
        this.observationValidationEngine = observationValidationEngine;
    }

    public Measurement createMeasurement(
            Patient patient,
            PhenomenonType phenomenonType,
            BigDecimal amount,
            String unit,
            Protocol protocol,
            LocalDateTime recordingTime,
            LocalDateTime applicabilityTime
    ) {
        observationValidationEngine.requireQuantitativeType(phenomenonType);

        Measurement measurement = new Measurement();
        measurement.setPatient(patient);
        measurement.setPhenomenonType(phenomenonType);
        measurement.setAmount(amount);
        measurement.setUnit(unit);
        measurement.setProtocol(protocol);
        measurement.setRecordingTime(recordingTime);
        measurement.setApplicabilityTime(applicabilityTime);
        measurement.setSource(ObservationSource.MANUAL);
        return measurement;
    }

    public CategoryObservation createCategoryObservation(
            Patient patient,
            Phenomenon phenomenon,
            Presence presence,
            Protocol protocol,
            LocalDateTime recordingTime,
            LocalDateTime applicabilityTime
    ) {
        observationValidationEngine.requireQualitativePhenomenon(phenomenon);
        observationValidationEngine.requirePhenomenonBelongsToDeclaredType(phenomenon);

        CategoryObservation categoryObservation = new CategoryObservation();
        categoryObservation.setPatient(patient);
        categoryObservation.setPhenomenon(phenomenon);
        categoryObservation.setPresence(presence);
        categoryObservation.setProtocol(protocol);
        categoryObservation.setRecordingTime(recordingTime);
        categoryObservation.setApplicabilityTime(applicabilityTime);
        categoryObservation.setSource(ObservationSource.MANUAL);
        return categoryObservation;
    }

}

package com.oosd.tracker.processor;

import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.Phenomenon;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.Protocol;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.factory.ObservationFactory;
import com.oosd.tracker.resource.ObservationResourceAccess;
import com.oosd.tracker.resource.PatientResourceAccess;
import com.oosd.tracker.resource.PhenomenonResourceAccess;
import com.oosd.tracker.resource.PhenomenonTypeResourceAccess;
import com.oosd.tracker.resource.ProtocolResourceAccess;

@Service
public class BaseObservationProcessor implements ObservationProcessor {

    private final PatientResourceAccess patientResourceAccess;
    private final PhenomenonTypeResourceAccess phenomenonTypeResourceAccess;
    private final PhenomenonResourceAccess phenomenonResourceAccess;
    private final ProtocolResourceAccess protocolResourceAccess;
    private final ObservationFactory observationFactory;
    private final ObservationResourceAccess observationResourceAccess;

    public BaseObservationProcessor(
            PatientResourceAccess patientResourceAccess,
            PhenomenonTypeResourceAccess phenomenonTypeResourceAccess,
            PhenomenonResourceAccess phenomenonResourceAccess,
            ProtocolResourceAccess protocolResourceAccess,
            ObservationFactory observationFactory,
            ObservationResourceAccess observationResourceAccess
    ) {
        this.patientResourceAccess = patientResourceAccess;
        this.phenomenonTypeResourceAccess = phenomenonTypeResourceAccess;
        this.phenomenonResourceAccess = phenomenonResourceAccess;
        this.protocolResourceAccess = protocolResourceAccess;
        this.observationFactory = observationFactory;
        this.observationResourceAccess = observationResourceAccess;
    }

    @Override
    public ObservationRequest process(ObservationRequest request) {
        if (request.kind() == ObservationRequestKind.MEASUREMENT) {
            Patient patient = patientResourceAccess.findById(request.patientId())
                    .orElseThrow(() -> new NotFoundException("Patient not found"));
            PhenomenonType phenomenonType = phenomenonTypeResourceAccess.findById(request.phenomenonTypeId())
                    .orElseThrow(() -> new NotFoundException("Phenomenon type not found"));
            Protocol protocol = resolveProtocol(request.protocolId());
            Measurement measurement = observationFactory.createMeasurement(
                    patient,
                    phenomenonType,
                    request.amount(),
                    request.unit(),
                    protocol,
                    request.recordingTime(),
                    request.applicabilityTime() != null ? request.applicabilityTime() : request.recordingTime()
            );
            measurement.setAnomalyFlag(request.anomaly());
            measurement.setActingUser(request.actingUser());
            measurement.setSource(request.source());
            Measurement saved = observationResourceAccess.save(measurement);
            return request.withSavedObservationId(saved.getId());
        }
        Patient patient = patientResourceAccess.findById(request.patientId())
                .orElseThrow(() -> new NotFoundException("Patient not found"));
        Phenomenon phenomenon = phenomenonResourceAccess.findById(request.phenomenonId())
                .orElseThrow(() -> new NotFoundException("Phenomenon not found"));
        Protocol protocol = resolveProtocol(request.protocolId());
        CategoryObservation categoryObservation = observationFactory.createCategoryObservation(
                patient,
                phenomenon,
                request.presence(),
                protocol,
                request.recordingTime(),
                request.applicabilityTime() != null ? request.applicabilityTime() : request.recordingTime()
        );
        categoryObservation.setAnomalyFlag(request.anomaly());
        categoryObservation.setActingUser(request.actingUser());
        categoryObservation.setSource(request.source());
        CategoryObservation saved = observationResourceAccess.save(categoryObservation);
        return request.withSavedObservationId(saved.getId());
    }

    private Protocol resolveProtocol(Long protocolId) {
        if (protocolId == null) {
            return null;
        }
        return protocolResourceAccess.findById(protocolId)
                .orElseThrow(() -> new NotFoundException("Protocol not found"));
    }
}

package com.oosd.tracker.processor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.Presence;

public record ObservationRequest(
        ObservationRequestKind kind,
        Long patientId,
        Long phenomenonTypeId,
        Long phenomenonId,
        BigDecimal amount,
        String unit,
        Presence presence,
        LocalDateTime applicabilityTime,
        Long protocolId,
        LocalDateTime recordingTime,
        Long savedObservationId,
        boolean anomaly,
        String actingUser,
        ObservationSource source
) {
    public ObservationRequest withSavedObservationId(Long id) {
        return new ObservationRequest(
                kind,
                patientId,
                phenomenonTypeId,
                phenomenonId,
                amount,
                unit,
                presence,
                applicabilityTime,
                protocolId,
                recordingTime,
                id,
                anomaly,
                actingUser,
                source
        );
    }

    public ObservationRequest withAnomaly(boolean value) {
        return new ObservationRequest(
                kind,
                patientId,
                phenomenonTypeId,
                phenomenonId,
                amount,
                unit,
                presence,
                applicabilityTime,
                protocolId,
                recordingTime,
                savedObservationId,
                value,
                actingUser,
                source
        );
    }

    public ObservationRequest withAudit(LocalDateTime newRecordingTime, String newActingUser) {
        return new ObservationRequest(
                kind,
                patientId,
                phenomenonTypeId,
                phenomenonId,
                amount,
                unit,
                presence,
                applicabilityTime,
                protocolId,
                newRecordingTime,
                savedObservationId,
                anomaly,
                newActingUser,
                source
        );
    }

    public ObservationRequest withSource(ObservationSource newSource) {
        return new ObservationRequest(
                kind,
                patientId,
                phenomenonTypeId,
                phenomenonId,
                amount,
                unit,
                presence,
                applicabilityTime,
                protocolId,
                recordingTime,
                savedObservationId,
                anomaly,
                actingUser,
                newSource
        );
    }
}

package com.oosd.tracker.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.event.ObservationSavedEvent;
import com.oosd.tracker.domain.model.AuditEventType;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.ObservationResourceAccess;

@Service
public class CommandUndoService {

    private final ObservationResourceAccess observationResourceAccess;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CommandUndoService(
            ObservationResourceAccess observationResourceAccess,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.observationResourceAccess = observationResourceAccess;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public void undoRecordObservation(Long observationId) {
        Observation observation = loadObservation(observationId);
        observation.setStatus(ObservationStatus.REJECTED);
        observation.setRejectionReason("Undone by user");
        Observation saved = observationResourceAccess.save(observation);
        publish(saved, AuditEventType.OBSERVATION_REJECTED, "Undone by user");
    }

    public void undoRejectObservation(Long observationId) {
        Observation observation = loadObservation(observationId);
        observation.setStatus(ObservationStatus.ACTIVE);
        observation.setRejectionReason(null);
        observationResourceAccess.save(observation);
    }

    private Observation loadObservation(Long observationId) {
        return observationResourceAccess.findById(observationId)
                .orElseThrow(() -> new NotFoundException("Observation not found"));
    }

    private void publish(Observation observation, AuditEventType eventType, String details) {
        eventPublisher.publishEvent(new ObservationSavedEvent(
                this,
                observation,
                eventType,
                LocalDateTime.now(clock),
                details
        ));
    }
}

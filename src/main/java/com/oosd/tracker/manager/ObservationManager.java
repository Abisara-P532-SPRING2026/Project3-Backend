package com.oosd.tracker.manager;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.command.CommandLogService;
import com.oosd.tracker.command.RecordCategoryObservationCommand;
import com.oosd.tracker.command.RecordMeasurementCommand;
import com.oosd.tracker.command.RejectObservationCommand;
import com.oosd.tracker.domain.event.ObservationSavedEvent;
import com.oosd.tracker.domain.model.AuditEventType;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.dto.RecordCategoryObservationRequest;
import com.oosd.tracker.dto.RecordMeasurementRequest;
import com.oosd.tracker.dto.RejectObservationRequest;
import com.oosd.tracker.exception.BadRequestException;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.processor.ObservationProcessor;
import com.oosd.tracker.processor.ObservationRequest;
import com.oosd.tracker.processor.ObservationRequestKind;
import com.oosd.tracker.resource.ObservationResourceAccess;
import com.oosd.tracker.resource.PatientResourceAccess;

@Service
public class ObservationManager {

    private final ObservationResourceAccess observationResourceAccess;
    private final PatientResourceAccess patientResourceAccess;
    private final ObservationProcessor observationProcessor;
    private final ApplicationEventPublisher eventPublisher;
    private final CommandLogService commandLogService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ObservationManager(
            ObservationResourceAccess observationResourceAccess,
            PatientResourceAccess patientResourceAccess,
            ObservationProcessor observationProcessor,
            ApplicationEventPublisher eventPublisher,
            CommandLogService commandLogService,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.observationResourceAccess = observationResourceAccess;
        this.patientResourceAccess = patientResourceAccess;
        this.observationProcessor = observationProcessor;
        this.eventPublisher = eventPublisher;
        this.commandLogService = commandLogService;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public java.util.List<Observation> listPatientObservations(Long patientId) {
        requirePatient(patientId);
        return observationResourceAccess.findByPatientIdOrderByRecordingTimeDescIdDesc(patientId);
    }

    public Measurement recordMeasurement(RecordMeasurementRequest request) {
        RecordMeasurementCommand command = new RecordMeasurementCommand(
                request,
                objectMapper,
                () -> {
                    LocalDateTime now = LocalDateTime.now(clock);
                    ObservationRequest observationRequest = new ObservationRequest(
                            ObservationRequestKind.MEASUREMENT,
                            request.patientId(),
                            request.phenomenonTypeId(),
                            null,
                            request.amount(),
                            request.unit(),
                            null,
                            request.applicabilityTime(),
                            request.protocolId(),
                            now,
                            null,
                            false,
                            null,
                            ObservationSource.MANUAL
                    );
                    ObservationRequest processed = observationProcessor.process(observationRequest);
                    Measurement saved = (Measurement) observationResourceAccess.findById(processed.savedObservationId())
                            .orElseThrow(() -> new NotFoundException("Observation not found after save"));
                    publish(saved, AuditEventType.OBSERVATION_CREATED, "Measurement recorded");
                    return saved;
                }
        );
        return commandLogService.execute(command);
    }

    public CategoryObservation recordCategoryObservation(RecordCategoryObservationRequest request) {
        RecordCategoryObservationCommand command = new RecordCategoryObservationCommand(
                request,
                objectMapper,
                () -> {
                    LocalDateTime now = LocalDateTime.now(clock);
                    ObservationRequest observationRequest = new ObservationRequest(
                            ObservationRequestKind.CATEGORY,
                            request.patientId(),
                            null,
                            request.phenomenonId(),
                            null,
                            null,
                            request.presence(),
                            request.applicabilityTime(),
                            request.protocolId(),
                            now,
                            null,
                            false,
                            null,
                            ObservationSource.MANUAL
                    );
                    ObservationRequest processed = observationProcessor.process(observationRequest);
                    CategoryObservation saved = (CategoryObservation) observationResourceAccess.findById(processed.savedObservationId())
                            .orElseThrow(() -> new NotFoundException("Observation not found after save"));
                    publish(saved, AuditEventType.OBSERVATION_CREATED, "Category observation recorded");
                    return saved;
                }
        );
        return commandLogService.execute(command);
    }

    public Observation rejectObservation(Long observationId, RejectObservationRequest request) {
        RejectObservationCommand command = new RejectObservationCommand(
                observationId,
                request,
                objectMapper,
                () -> {
                    Observation observation = observationResourceAccess.findById(observationId)
                            .orElseThrow(() -> new NotFoundException("Observation not found"));
                    if (observation.getStatus() == ObservationStatus.REJECTED) {
                        throw new BadRequestException("Observation is already rejected");
                    }
                    observation.setStatus(ObservationStatus.REJECTED);
                    observation.setRejectionReason(request.reason());
                    Observation saved = observationResourceAccess.save(observation);
                    publish(saved, AuditEventType.OBSERVATION_REJECTED, request.reason());
                    return saved;
                }
        );
        return commandLogService.execute(command);
    }

    private void requirePatient(Long patientId) {
        patientResourceAccess.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Patient not found"));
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

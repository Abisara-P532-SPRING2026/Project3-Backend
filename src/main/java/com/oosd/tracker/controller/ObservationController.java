package com.oosd.tracker.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.Observation;
import com.oosd.tracker.dto.ObservationResponse;
import com.oosd.tracker.dto.RecordCategoryObservationRequest;
import com.oosd.tracker.dto.RecordMeasurementRequest;
import com.oosd.tracker.dto.RejectObservationRequest;
import com.oosd.tracker.manager.ObservationManager;

import jakarta.validation.Valid;

@Validated
@RestController
@RequestMapping
public class ObservationController {

    private final ObservationManager observationManager;

    public ObservationController(ObservationManager observationManager) {
        this.observationManager = observationManager;
    }

    @GetMapping("/api/patients/{id}/observations")
    public List<ObservationResponse> listPatientObservations(@PathVariable Long id) {
        return observationManager.listPatientObservations(id).stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping("/api/observations/measurement")
    public ObservationResponse recordMeasurement(@Valid @RequestBody RecordMeasurementRequest request) {
        return toResponse(observationManager.recordMeasurement(request));
    }

    @PostMapping("/api/observations/category")
    public ObservationResponse recordCategoryObservation(@Valid @RequestBody RecordCategoryObservationRequest request) {
        return toResponse(observationManager.recordCategoryObservation(request));
    }

    @PostMapping("/api/observations/{id}/reject")
    public ObservationResponse rejectObservation(@PathVariable Long id, @Valid @RequestBody RejectObservationRequest request) {
        return toResponse(observationManager.rejectObservation(id, request));
    }

    private ObservationResponse toResponse(Observation observation) {
        if (observation instanceof Measurement measurement) {
            return new ObservationResponse(
                    measurement.getId(),
                    "measurement",
                    measurement.getPhenomenonType().getName(),
                    measurement.getAmount(),
                    measurement.getUnit(),
                    null,
                    null,
                    measurement.getRecordingTime(),
                    measurement.getApplicabilityTime(),
                    measurement.getProtocol() != null ? measurement.getProtocol().getName() : null,
                    measurement.getStatus(),
                    measurement.getRejectionReason(),
                    measurement.getSource(),
                    measurement.getAnomalyFlag(),
                    measurement.getActingUser()
            );
        }

        CategoryObservation categoryObservation = (CategoryObservation) observation;
        return new ObservationResponse(
                categoryObservation.getId(),
                "category",
                categoryObservation.getPhenomenon().getPhenomenonType().getName(),
                null,
                null,
                categoryObservation.getPhenomenon().getName(),
                categoryObservation.getPresence(),
                categoryObservation.getRecordingTime(),
                categoryObservation.getApplicabilityTime(),
                categoryObservation.getProtocol() != null ? categoryObservation.getProtocol().getName() : null,
                categoryObservation.getStatus(),
                categoryObservation.getRejectionReason(),
                categoryObservation.getSource(),
                categoryObservation.getAnomalyFlag(),
                categoryObservation.getActingUser()
        );
    }
}

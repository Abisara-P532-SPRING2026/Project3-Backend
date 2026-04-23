package com.oosd.tracker.command;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.dto.RecordMeasurementRequest;
import com.oosd.tracker.exception.BadRequestException;

public class RecordMeasurementCommand implements Command<Measurement> {

    private final RecordMeasurementRequest request;
    private final ObjectMapper objectMapper;
    private final MeasurementOperation operation;
    private Long observationId;

    public RecordMeasurementCommand(
            RecordMeasurementRequest request,
            ObjectMapper objectMapper,
            MeasurementOperation operation
    ) {
        this.request = request;
        this.objectMapper = objectMapper;
        this.operation = operation;
    }

    @Override
    public Measurement execute() {
        Measurement measurement = operation.record();
        this.observationId = measurement.getId();
        return measurement;
    }

    @Override
    public String getCommandType() {
        return "RecordMeasurementCommand";
    }

    @Override
    public String getPayload() {
        try {
            return objectMapper.writeValueAsString(new Payload(request, observationId));
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Unable to serialize record measurement payload");
        }
    }

    public record Payload(RecordMeasurementRequest request, Long observationId) {
    }

    @FunctionalInterface
    public interface MeasurementOperation {
        Measurement record();
    }
}

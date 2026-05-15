package com.oosd.tracker.command;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.domain.model.CategoryObservation;
import com.oosd.tracker.dto.RecordCategoryObservationRequest;
import com.oosd.tracker.exception.BadRequestException;

public class RecordCategoryObservationCommand implements Command<CategoryObservation> {

    private final RecordCategoryObservationRequest request;
    private final ObjectMapper objectMapper;
    private final CategoryObservationOperation operation;
    private Long observationId;

    public RecordCategoryObservationCommand(
            RecordCategoryObservationRequest request,
            ObjectMapper objectMapper,
            CategoryObservationOperation operation
    ) {
        this.request = request;
        this.objectMapper = objectMapper;
        this.operation = operation;
    }

    @Override
    public CategoryObservation execute() {
        CategoryObservation observation = operation.record();
        this.observationId = observation.getId();
        return observation;
    }

    @Override
    public String getCommandType() {
        return "RecordCategoryObservationCommand";
    }

    @Override
    public String getPayload() {
        try {
            return objectMapper.writeValueAsString(new Payload(request, observationId));
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Unable to serialize record category observation payload");
        }
    }

    public record Payload(RecordCategoryObservationRequest request, Long observationId) {
    }

    @FunctionalInterface
    public interface CategoryObservationOperation {
        CategoryObservation record();
    }
}

package com.oosd.tracker.processor;

import org.springframework.stereotype.Component;

import com.oosd.tracker.domain.model.MeasurementKind;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.exception.ValidationException;
import com.oosd.tracker.resource.PhenomenonTypeResourceAccess;

@Component
public class UnitValidationDecorator extends ObservationProcessorDecorator {

    private final PhenomenonTypeResourceAccess phenomenonTypeResourceAccess;

    public UnitValidationDecorator(
            BaseObservationProcessor delegate,
            PhenomenonTypeResourceAccess phenomenonTypeResourceAccess
    ) {
        super(delegate);
        this.phenomenonTypeResourceAccess = phenomenonTypeResourceAccess;
    }

    @Override
    public ObservationRequest process(ObservationRequest request) {
        if (request.kind() == ObservationRequestKind.MEASUREMENT) {
            PhenomenonType type = phenomenonTypeResourceAccess.findById(request.phenomenonTypeId())
                    .orElseThrow(() -> new NotFoundException("Phenomenon type not found"));
            if (type.getMeasurementKind() == MeasurementKind.QUANTITATIVE
                    && !type.getAllowedUnits().contains(request.unit())) {
                throw new ValidationException("Unit is not allowed for the selected phenomenon type");
            }
        }
        return delegate.process(request);
    }
}

package com.oosd.tracker.processor;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.PhenomenonTypeResourceAccess;

@Component
public class AnomalyFlaggingDecorator extends ObservationProcessorDecorator {

    private final PhenomenonTypeResourceAccess phenomenonTypeResourceAccess;

    public AnomalyFlaggingDecorator(
            UnitValidationDecorator delegate,
            PhenomenonTypeResourceAccess phenomenonTypeResourceAccess
    ) {
        super(delegate);
        this.phenomenonTypeResourceAccess = phenomenonTypeResourceAccess;
    }

    @Override
    public ObservationRequest process(ObservationRequest request) {
        if (request.kind() != ObservationRequestKind.MEASUREMENT || request.amount() == null) {
            return delegate.process(request);
        }
        PhenomenonType type = phenomenonTypeResourceAccess.findById(request.phenomenonTypeId())
                .orElseThrow(() -> new NotFoundException("Phenomenon type not found"));
        boolean anomaly = isOutsideRange(request.amount(), type.getNormalMin(), type.getNormalMax());
        return delegate.process(request.withAnomaly(anomaly));
    }

    private boolean isOutsideRange(BigDecimal amount, Double min, Double max) {
        if (min != null && amount.compareTo(BigDecimal.valueOf(min)) < 0) {
            return true;
        }
        return max != null && amount.compareTo(BigDecimal.valueOf(max)) > 0;
    }
}

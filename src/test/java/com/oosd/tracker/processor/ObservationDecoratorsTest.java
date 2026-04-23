package com.oosd.tracker.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.oosd.tracker.domain.model.MeasurementKind;
import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.PhenomenonType;
import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.exception.ValidationException;
import com.oosd.tracker.resource.PhenomenonTypeResourceAccess;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MockitoExtension.class)
class ObservationDecoratorsTest {

    @Mock
    private BaseObservationProcessor baseObservationProcessor;
    @Mock
    private UnitValidationDecorator unitValidationDelegate;
    @Mock
    private AnomalyFlaggingDecorator anomalyDelegate;
    @Mock
    private PhenomenonTypeResourceAccess typeResource;
    @Mock
    private UserContextService userContextService;
    @Mock
    private HttpServletRequest request;

    @Test
    void unitValidationDecorator_invalidUnit_throwsValidationException() {
        PhenomenonType type = quantitativeType("mmHg");
        when(typeResource.findById(3L)).thenReturn(Optional.of(type));
        UnitValidationDecorator decorator = new UnitValidationDecorator(baseObservationProcessor, typeResource);
        ObservationRequest input = measurementRequest("C", BigDecimal.ONE);

        assertThrows(ValidationException.class, () -> decorator.process(input));
    }

    @Test
    void anomalyFlaggingDecorator_valueOutsideRange_setsAnomalyTrue() {
        PhenomenonType type = quantitativeType("C");
        type.setNormalMin(36.0);
        type.setNormalMax(37.0);
        when(typeResource.findById(3L)).thenReturn(Optional.of(type));
        when(unitValidationDelegate.process(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));
        AnomalyFlaggingDecorator decorator = new AnomalyFlaggingDecorator(unitValidationDelegate, typeResource);

        ObservationRequest out = decorator.process(measurementRequest("C", BigDecimal.valueOf(39.0)));

        assertTrue(out.anomaly());
    }

    @Test
    void anomalyFlaggingDecorator_valueWithinRange_keepsAnomalyFalse() {
        PhenomenonType type = quantitativeType("C");
        type.setNormalMin(36.0);
        type.setNormalMax(37.5);
        when(typeResource.findById(3L)).thenReturn(Optional.of(type));
        when(unitValidationDelegate.process(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));
        AnomalyFlaggingDecorator decorator = new AnomalyFlaggingDecorator(unitValidationDelegate, typeResource);

        ObservationRequest out = decorator.process(measurementRequest("C", BigDecimal.valueOf(37.0)));

        assertFalse(out.anomaly());
    }

    @Test
    void auditStampingDecorator_addsUsernameTimestampAndDefaultSource() {
        Clock clock = Clock.fixed(Instant.parse("2026-04-23T05:20:00Z"), ZoneOffset.UTC);
        TrackerUser user = new TrackerUser();
        user.setUsername("alice.clinician");
        when(userContextService.getCurrentUser(request)).thenReturn(user);
        when(anomalyDelegate.process(org.mockito.ArgumentMatchers.any())).thenAnswer(i -> i.getArgument(0));
        AuditStampingDecorator decorator = new AuditStampingDecorator(anomalyDelegate, clock, userContextService, request);

        ObservationRequest out = decorator.process(measurementRequest("C", BigDecimal.valueOf(37.2)));

        assertEquals("alice.clinician", out.actingUser());
        assertNotNull(out.recordingTime());
        assertEquals(ObservationSource.MANUAL, out.source());
    }

    private ObservationRequest measurementRequest(String unit, BigDecimal amount) {
        return new ObservationRequest(
                ObservationRequestKind.MEASUREMENT,
                2L,
                3L,
                null,
                amount,
                unit,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null
        );
    }

    private PhenomenonType quantitativeType(String unit) {
        PhenomenonType type = new PhenomenonType();
        type.setMeasurementKind(MeasurementKind.QUANTITATIVE);
        type.setAllowedUnits(Set.of(unit));
        return type;
    }
}

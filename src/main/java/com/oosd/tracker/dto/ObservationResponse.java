package com.oosd.tracker.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.domain.model.ObservationStatus;
import com.oosd.tracker.domain.model.Presence;

public record ObservationResponse(
        Long id,
        String observationType,
        String phenomenonType,
        BigDecimal amount,
        String unit,
        String phenomenon,
        Presence presence,
        LocalDateTime recordingTime,
        LocalDateTime applicabilityTime,
        String protocol,
        ObservationStatus status,
        String rejectionReason,
        ObservationSource source,
        Boolean anomaly,
        String actingUser
) {
}

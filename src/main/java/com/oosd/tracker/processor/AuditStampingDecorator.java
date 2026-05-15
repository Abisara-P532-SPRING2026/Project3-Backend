package com.oosd.tracker.processor;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import com.oosd.tracker.domain.model.ObservationSource;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;

@Component
@Primary
public class AuditStampingDecorator extends ObservationProcessorDecorator {

    private final Clock clock;
    private final UserContextService userContextService;
    private final HttpServletRequest request;

    public AuditStampingDecorator(
            AnomalyFlaggingDecorator delegate,
            Clock clock,
            UserContextService userContextService,
            HttpServletRequest request
    ) {
        super(delegate);
        this.clock = clock;
        this.userContextService = userContextService;
        this.request = request;
    }

    @Override
    public ObservationRequest process(ObservationRequest input) {
        String username = userContextService.getCurrentUser(request).getUsername();
        ObservationRequest requestWithAudit = input.withAudit(
                input.recordingTime() != null ? input.recordingTime() : LocalDateTime.now(clock),
                username
        ).withSource(input.source() != null ? input.source() : ObservationSource.MANUAL);
        return delegate.process(requestWithAudit);
    }
}

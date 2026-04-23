package com.oosd.tracker.command;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.domain.model.CommandLogEntry;
import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.exception.BadRequestException;
import com.oosd.tracker.resource.CommandLogResourceAccess;
import com.oosd.tracker.service.CommandUndoService;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MockitoExtension.class)
class CommandUndoTest {

    @Mock
    private CommandLogResourceAccess commandLogResourceAccess;
    @Mock
    private UserContextService userContextService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private CommandUndoService commandUndoService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void undo_recordMeasurementCommand_callsUndoRecordObservationAndMarksUndone() {
        CommandLogService service = service();
        TrackerUser user = user(7L);
        CommandLogEntry entry = entry(10L, "RecordMeasurementCommand", "{\"observationId\":44}");
        when(commandLogResourceAccess.findById(10L)).thenReturn(Optional.of(entry));
        when(userContextService.getCurrentUser(request)).thenReturn(user);
        when(commandLogResourceAccess.save(entry)).thenReturn(entry);

        service.undo(10L);

        verify(commandUndoService).undoRecordObservation(44L);
        verify(commandLogResourceAccess).save(entry);
    }

    @Test
    void undo_whenDifferentUser_throwsBadRequestException() {
        CommandLogService service = service();
        TrackerUser user = user(7L);
        CommandLogEntry entry = entry(10L, "RejectObservationCommand", "{\"observationId\":44}");
        entry.setUserId("9");
        when(commandLogResourceAccess.findById(10L)).thenReturn(Optional.of(entry));
        when(userContextService.getCurrentUser(request)).thenReturn(user);

        assertThrows(BadRequestException.class, () -> service.undo(10L));
    }

    private CommandLogService service() {
        return new CommandLogService(
                commandLogResourceAccess,
                Clock.fixed(Instant.parse("2026-04-23T05:30:00Z"), ZoneOffset.UTC),
                userContextService,
                request,
                objectMapper,
                commandUndoService
        );
    }

    private TrackerUser user(Long id) {
        TrackerUser user = new TrackerUser();
        user.setId(id);
        user.setUsername("tester");
        return user;
    }

    private CommandLogEntry entry(Long id, String type, String payload) {
        CommandLogEntry entry = new CommandLogEntry();
        entry.setId(id);
        entry.setCommandType(type);
        entry.setPayload(payload);
        entry.setUserId("7");
        entry.setUndone(false);
        return entry;
    }
}

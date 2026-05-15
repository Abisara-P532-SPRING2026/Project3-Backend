package com.oosd.tracker.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.domain.model.CommandLogEntry;
import com.oosd.tracker.domain.model.Measurement;
import com.oosd.tracker.domain.model.Patient;
import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.dto.CreatePatientRequest;
import com.oosd.tracker.dto.RecordMeasurementRequest;
import com.oosd.tracker.resource.CommandLogResourceAccess;
import com.oosd.tracker.resource.PatientResourceAccess;
import com.oosd.tracker.service.CommandUndoService;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;

@ExtendWith(MockitoExtension.class)
class CommandObjectsTest {

    @Mock
    private PatientResourceAccess patientResourceAccess;

    @Mock
    private CommandLogResourceAccess commandLogResourceAccess;

    @Mock
    private UserContextService userContextService;

    @Mock
    private HttpServletRequest httpServletRequest;

    @Mock
    private CommandUndoService commandUndoService;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void createPatientCommand_execute_savesPatient() {
        CreatePatientRequest request = new CreatePatientRequest("Alice", LocalDate.of(1990, 1, 1), "Note");
        CreatePatientCommand command = new CreatePatientCommand(request, patientResourceAccess, objectMapper);
        Patient saved = new Patient();
        saved.setId(1L);
        when(patientResourceAccess.save(org.mockito.ArgumentMatchers.any(Patient.class))).thenReturn(saved);

        Patient result = command.execute();

        assertEquals(1L, result.getId());
        verify(patientResourceAccess).save(org.mockito.ArgumentMatchers.any(Patient.class));
    }

    @Test
    void createPatientCommand_getPayload_returnsJson() {
        CreatePatientRequest request = new CreatePatientRequest("Alice", LocalDate.of(1990, 1, 1), "Note");
        CreatePatientCommand command = new CreatePatientCommand(request, patientResourceAccess, objectMapper);

        String payload = command.getPayload();

        org.junit.jupiter.api.Assertions.assertTrue(payload.contains("Alice"));
    }

    @Test
    void commandLogService_execute_recordsCommandLogEntry() {
        Clock clock = Clock.fixed(Instant.parse("2026-04-12T10:15:30Z"), ZoneOffset.UTC);
        CommandLogService service = new CommandLogService(
                commandLogResourceAccess,
                clock,
                userContextService,
                httpServletRequest,
                objectMapper,
                commandUndoService
        );
        TrackerUser user = new TrackerUser();
        user.setId(1L);
        user.setUsername("staff");
        when(userContextService.getCurrentUser(httpServletRequest)).thenReturn(user);
        Command<String> command = new Command<>() {
            @Override
            public String execute() {
                return "ok";
            }

            @Override
            public String getCommandType() {
                return "SampleCommand";
            }

            @Override
            public String getPayload() {
                return "{\"sample\":true}";
            }
        };

        String result = service.execute(command);

        assertEquals("ok", result);
        ArgumentCaptor<CommandLogEntry> captor = ArgumentCaptor.forClass(CommandLogEntry.class);
        verify(commandLogResourceAccess).save(captor.capture());
        assertEquals("SampleCommand", captor.getValue().getCommandType());
        assertEquals("staff", captor.getValue().getUserName());
    }

    @Test
    void recordMeasurementCommand_execute_invokesOperation() {
        var request = new RecordMeasurementRequest(1L, 2L, java.math.BigDecimal.ONE, "C", null, null);
        var measurement = new Measurement();
        RecordMeasurementCommand command = new RecordMeasurementCommand(request, objectMapper, () -> measurement);

        var result = command.execute();

        assertEquals(measurement, result);
    }
}

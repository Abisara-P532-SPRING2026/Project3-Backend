package com.oosd.tracker.command;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.oosd.tracker.domain.model.CommandLogEntry;
import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.exception.BadRequestException;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.CommandLogResourceAccess;
import com.oosd.tracker.service.CommandUndoService;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class CommandLogService {

    private final CommandLogResourceAccess commandLogRepository;
    private final Clock clock;
    private final UserContextService userContextService;
    private final HttpServletRequest request;
    private final ObjectMapper objectMapper;
    private final CommandUndoService commandUndoService;

    public CommandLogService(
            CommandLogResourceAccess commandLogRepository,
            Clock clock,
            UserContextService userContextService,
            HttpServletRequest request,
            ObjectMapper objectMapper,
            CommandUndoService commandUndoService
    ) {
        this.commandLogRepository = commandLogRepository;
        this.clock = clock;
        this.userContextService = userContextService;
        this.request = request;
        this.objectMapper = objectMapper;
        this.commandUndoService = commandUndoService;
    }

    public <T> T execute(Command<T> command) {
        T result = command.execute();
        TrackerUser actingUser = userContextService.getCurrentUser(request);

        CommandLogEntry entry = new CommandLogEntry();
        entry.setCommandType(command.getCommandType());
        entry.setPayload(command.getPayload());
        entry.setExecutedAt(LocalDateTime.now(clock));
        entry.setUserName(actingUser.getUsername());
        entry.setUserId(String.valueOf(actingUser.getId()));
        entry.setUndone(false);
        commandLogRepository.save(entry);

        return result;
    }

    public List<CommandLogEntry> listEntries() {
        return commandLogRepository.findAllByOrderByExecutedAtDescIdDesc();
    }

    public CommandLogEntry undo(Long entryId) {
        CommandLogEntry entry = commandLogRepository.findById(entryId)
                .orElseThrow(() -> new NotFoundException("Command log entry not found"));
        TrackerUser actingUser = userContextService.getCurrentUser(request);
        if (!String.valueOf(actingUser.getId()).equals(entry.getUserId())) {
            throw new BadRequestException("Only the user who executed the command may undo it");
        }
        if (entry.isUndone()) {
            throw new BadRequestException("This command has already been undone");
        }
        if ("CreatePatientCommand".equals(entry.getCommandType())) {
            throw new UnsupportedOperationException("Undo not supported");
        }
        Long observationId = extractObservationId(entry.getPayload());
        if (observationId == null) {
            throw new BadRequestException("Command payload missing observation id");
        }
        if ("RejectObservationCommand".equals(entry.getCommandType())) {
            commandUndoService.undoRejectObservation(observationId);
        } else if ("RecordMeasurementCommand".equals(entry.getCommandType())
                || "RecordCategoryObservationCommand".equals(entry.getCommandType())) {
            commandUndoService.undoRecordObservation(observationId);
        } else {
            throw new UnsupportedOperationException("Undo not supported");
        }
        entry.setUndone(true);
        return commandLogRepository.save(entry);
    }

    private Long extractObservationId(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            if (node.hasNonNull("observationId")) {
                return node.get("observationId").asLong();
            }
            if (node.hasNonNull("id")) {
                return node.get("id").asLong();
            }
            return null;
        } catch (Exception ignored) {
            return null;
        }
    }
}

package com.oosd.tracker.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.oosd.tracker.dto.AuditLogResponse;
import com.oosd.tracker.dto.CommandLogResponse;
import com.oosd.tracker.manager.LogManager;

@RestController
@RequestMapping("/api")
public class LogController {

    private final LogManager logManager;

    public LogController(LogManager logManager) {
        this.logManager = logManager;
    }

    @GetMapping("/command-log")
    public List<CommandLogResponse> commandLog() {
        return logManager.getCommandLog().stream()
                .map(entry -> new CommandLogResponse(
                        entry.getId(),
                        entry.getCommandType(),
                        entry.getPayload(),
                        entry.getExecutedAt(),
                        entry.getUserName(),
                        entry.isUndone()
                ))
                .toList();
    }

    @PostMapping("/command-log/{id}/undo")
    public CommandLogResponse undo(@PathVariable Long id) {
        var entry = logManager.undoCommand(id);
        return new CommandLogResponse(
                entry.getId(),
                entry.getCommandType(),
                entry.getPayload(),
                entry.getExecutedAt(),
                entry.getUserName(),
                entry.isUndone()
        );
    }

    @GetMapping("/audit-log")
    public List<AuditLogResponse> auditLog() {
        return logManager.getAuditLog().stream()
                .map(entry -> new AuditLogResponse(
                        entry.getId(),
                        entry.getEvent(),
                        entry.getObservationId(),
                        entry.getPatientId(),
                        entry.getTimestamp(),
                        entry.getDetails()
                ))
                .toList();
    }
}

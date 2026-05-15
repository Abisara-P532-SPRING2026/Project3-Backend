package com.oosd.tracker.manager;

import java.util.List;

import org.springframework.stereotype.Service;

import com.oosd.tracker.command.CommandLogService;
import com.oosd.tracker.domain.model.AuditLogEntry;
import com.oosd.tracker.domain.model.CommandLogEntry;
import com.oosd.tracker.resource.AuditLogResourceAccess;

@Service
public class LogManager {

    private final CommandLogService commandLogService;
    private final AuditLogResourceAccess auditLogRepository;

    public LogManager(CommandLogService commandLogService, AuditLogResourceAccess auditLogRepository) {
        this.commandLogService = commandLogService;
        this.auditLogRepository = auditLogRepository;
    }

    public List<CommandLogEntry> getCommandLog() {
        return commandLogService.listEntries();
    }

    public List<AuditLogEntry> getAuditLog() {
        return auditLogRepository.findAllByOrderByTimestampDescIdDesc();
    }

    public CommandLogEntry undoCommand(Long id) {
        return commandLogService.undo(id);
    }
}

package com.oosd.tracker.dto;

import java.time.LocalDateTime;

public record CommandLogResponse(
        Long id,
        String commandType,
        String payload,
        LocalDateTime executedAt,
        String userName,
        boolean undone
) {
}

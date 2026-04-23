package com.oosd.tracker.dto;

import jakarta.validation.constraints.NotNull;

public record LoginRequest(
        @NotNull Long userId
) {
}

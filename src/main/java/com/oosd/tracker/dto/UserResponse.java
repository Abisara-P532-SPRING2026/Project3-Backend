package com.oosd.tracker.dto;

import com.oosd.tracker.domain.model.UserRole;

public record UserResponse(
        Long id,
        String username,
        UserRole role,
        boolean current
) {
}

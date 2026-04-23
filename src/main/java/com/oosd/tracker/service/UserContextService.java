package com.oosd.tracker.service;

import java.util.Arrays;

import org.springframework.stereotype.Service;

import com.oosd.tracker.domain.model.TrackerUser;
import com.oosd.tracker.exception.NotFoundException;
import com.oosd.tracker.resource.TrackerUserResourceAccess;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@Service
public class UserContextService {

    public static final String USER_COOKIE = "tracker_user_id";

    private final TrackerUserResourceAccess trackerUserResourceAccess;

    public UserContextService(TrackerUserResourceAccess trackerUserResourceAccess) {
        this.trackerUserResourceAccess = trackerUserResourceAccess;
    }

    public TrackerUser getCurrentUser(HttpServletRequest request) {
        Long userId = readUserIdFromCookie(request);
        if (userId != null) {
            return trackerUserResourceAccess.findById(userId)
                    .orElseGet(this::fallbackUser);
        }
        return fallbackUser();
    }

    public TrackerUser getUserById(Long userId) {
        return trackerUserResourceAccess.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Long readUserIdFromCookie(HttpServletRequest request) {
        if (request == null || request.getCookies() == null) {
            return null;
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> USER_COOKIE.equals(cookie.getName()))
                .findFirst()
                .map(Cookie::getValue)
                .map(value -> {
                    try {
                        return Long.valueOf(value);
                    } catch (NumberFormatException ignored) {
                        return null;
                    }
                })
                .orElse(null);
    }

    private TrackerUser fallbackUser() {
        return trackerUserResourceAccess.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No users configured"));
    }
}

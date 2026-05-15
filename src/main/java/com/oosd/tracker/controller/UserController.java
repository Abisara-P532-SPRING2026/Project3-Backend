package com.oosd.tracker.controller;

import java.util.List;

import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.oosd.tracker.dto.LoginRequest;
import com.oosd.tracker.dto.UserResponse;
import com.oosd.tracker.resource.TrackerUserResourceAccess;
import com.oosd.tracker.service.UserContextService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class UserController {

    private final TrackerUserResourceAccess trackerUserResourceAccess;
    private final UserContextService userContextService;

    public UserController(
            TrackerUserResourceAccess trackerUserResourceAccess,
            UserContextService userContextService
    ) {
        this.trackerUserResourceAccess = trackerUserResourceAccess;
        this.userContextService = userContextService;
    }

    @GetMapping("/users")
    public List<UserResponse> listUsers(HttpServletRequest request) {
        Long currentUserId = userContextService.getCurrentUser(request).getId();
        return trackerUserResourceAccess.findAll().stream()
                .map(user -> new UserResponse(user.getId(), user.getUsername(), user.getRole(), user.getId().equals(currentUserId)))
                .toList();
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        var user = userContextService.getUserById(request.userId());
        ResponseCookie cookie = ResponseCookie.from(UserContextService.USER_COOKIE, String.valueOf(user.getId()))
                .path("/")
                .sameSite("Lax")
                .httpOnly(false)
                .build();
        return ResponseEntity.ok()
                .header("Set-Cookie", cookie.toString())
                .body(new UserResponse(user.getId(), user.getUsername(), user.getRole(), true));
    }
}

package com.examease.controller;

import com.examease.exception.UnauthorizedException;
import com.examease.repository.Repository;
import com.examease.service.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String ADMIN_SESSION_KEY = "EXAMEASE_ADMIN";

    private final AdminAuthService authService;
    private final Repository repository;

    public AuthController(AdminAuthService authService, Repository repository) {
        this.authService = authService;
        this.repository = repository;
    }

    @PostMapping("/login")
    public MessageResponse login(
            @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        authService.verifyPassword(request.password());
        repository.clearAllData();
        HttpSession session = servletRequest.getSession(true);
        servletRequest.changeSessionId();
        session.setAttribute(ADMIN_SESSION_KEY, true);
        session.setMaxInactiveInterval(30 * 60);
        return new MessageResponse("Admin login successful.");
    }

    @GetMapping("/status")
    public AuthStatus status(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return new AuthStatus(session != null
                && Boolean.TRUE.equals(session.getAttribute(ADMIN_SESSION_KEY)));
    }

    @PostMapping("/logout")
    public MessageResponse logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return new MessageResponse("Logged out.");
    }

    public static boolean isAdminSession(HttpSession session) {
        return session != null && Boolean.TRUE.equals(session.getAttribute(ADMIN_SESSION_KEY));
    }

    public record LoginRequest(String password) {
    }

    public record AuthStatus(boolean authenticated) {
    }

    public record MessageResponse(String message) {
    }
}

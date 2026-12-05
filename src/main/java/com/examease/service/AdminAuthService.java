package com.examease.service;

import com.examease.exception.InvalidInputException;
import com.examease.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class AdminAuthService {
    private final String adminPassword;

    public AdminAuthService(@Value("${examease.admin-password:}") String adminPassword) {
        this.adminPassword = adminPassword;
    }

    public void verifyPassword(String password) {
        if (adminPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Admin login is disabled until ADMIN_PASSWORD is configured.");
        }
        if (password == null || password.isBlank()) {
            throw new InvalidInputException("Password is required.");
        }

        byte[] expected = adminPassword.getBytes(StandardCharsets.UTF_8);
        byte[] supplied = password.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, supplied)) {
            throw new UnauthorizedException("Invalid admin password.");
        }
    }
}

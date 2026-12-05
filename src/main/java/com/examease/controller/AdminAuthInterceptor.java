package com.examease.controller;

import com.examease.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!AuthController.isAdminSession(request.getSession(false))) {
            throw new UnauthorizedException("Admin login is required for this action.");
        }
        return true;
    }
}

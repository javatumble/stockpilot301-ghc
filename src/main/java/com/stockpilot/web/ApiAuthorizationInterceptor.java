package com.stockpilot.web;

import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

public class ApiAuthorizationInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        HttpSession session = request.getSession(false);
        String role = session == null ? null : (String) session.getAttribute(AuthController.ROLE_ATTRIBUTE);
        if (role == null) {
            return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "authentication", "Sign in required.");
        }

        if (!"MANAGER".equals(role) && !"CLERK".equals(role)) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "authorization", "Unknown account role.");
        }

        if ("CLERK".equals(role) && !isReadRequest(request) && !isMovementCreateRequest(request)) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "authorization",
                    "This action requires the MANAGER role.");
        }
        return true;
    }

    private boolean isReadRequest(HttpServletRequest request) {
        return "GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod());
    }

    private boolean isMovementCreateRequest(HttpServletRequest request) {
        return "POST".equals(request.getMethod())
                && request.getRequestURI().matches(".*/api/products/\\d+/movements$");
    }

    private boolean reject(HttpServletResponse response, int status, String field, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"errors\":{\"" + field + "\":\"" + message + "\"}}");
        return false;
    }
}
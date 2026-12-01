package com.stockpilot.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public static final String ROLE_ATTRIBUTE = "stockpilot.role";
    public static final String USERNAME_ATTRIBUTE = "stockpilot.username";

    @GetMapping("/session")
    public SessionResponse session(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(ROLE_ATTRIBUTE) == null) {
            return new SessionResponse(false, null, null);
        }
        return new SessionResponse(true,
                (String) session.getAttribute(USERNAME_ATTRIBUTE),
                (String) session.getAttribute(ROLE_ATTRIBUTE));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String role = roleFor(request.username(), request.password());
        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("errors", Map.of("credentials", "Invalid username or password.")));
        }

        HttpSession previousSession = servletRequest.getSession(false);
        if (previousSession != null) {
            previousSession.invalidate();
        }
        HttpSession session = servletRequest.getSession(true);
        session.setMaxInactiveInterval(30 * 60);
        session.setAttribute(USERNAME_ATTRIBUTE, request.username());
        session.setAttribute(ROLE_ATTRIBUTE, role);
        return ResponseEntity.ok(new SessionResponse(true, request.username(), role));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    private String roleFor(String username, String password) {
        if ("manager".equals(username) && "manager123".equals(password)) return "MANAGER";
        if ("clerk".equals(username) && "clerk123".equals(password)) return "CLERK";
        return null;
    }

    public record SessionResponse(boolean authenticated, String username, String role) {
    }
}
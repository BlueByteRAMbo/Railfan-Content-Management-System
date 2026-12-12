package com.railfan.archive.controller;

import com.railfan.archive.dto.request.LoginRequest;
import com.railfan.archive.dto.request.RegisterRequest;
import com.railfan.archive.dto.response.AuthResponse;
import com.railfan.archive.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Authentication controller.
 *
 * GET  /api/auth/config    → public settings the login page needs
 * POST /api/auth/register  → create account (only while registration is open)
 * POST /api/auth/login     → get JWT token
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/config")
    public Map<String, Boolean> config() {
        return Map.of("registrationOpen", authService.isRegistrationOpen());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest http) {
        return ResponseEntity.ok(authService.register(request, http.getRemoteAddr()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest http) {
        return ResponseEntity.ok(authService.login(request, http.getRemoteAddr()));
    }
}

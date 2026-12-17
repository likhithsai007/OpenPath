package com.openpath.controller;

import com.openpath.dto.auth.AuthResponse;    // DTO from com.openpath.dto.auth
import com.openpath.dto.auth.LoginRequest;    // DTO from com.openpath.dto.auth
import com.openpath.dto.auth.RegisterRequest; // DTO from com.openpath.dto.auth
import com.openpath.service.AuthService;      // Service from com.openpath.service
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public authentication endpoints for registering accounts and obtaining JWT tokens.
 * Validation errors (@Valid) are handled by GlobalExceptionHandler (com.openpath.exception) as HTTP 400.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}

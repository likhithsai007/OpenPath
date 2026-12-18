package com.openpath.service;

import com.openpath.dto.auth.AuthResponse;        // DTO from com.openpath.dto.auth
import com.openpath.dto.auth.LoginRequest;        // DTO from com.openpath.dto.auth
import com.openpath.dto.auth.RegisterRequest;     // DTO from com.openpath.dto.auth
import com.openpath.entity.User;                  // Entity from com.openpath.entity
import com.openpath.entity.enums.UserRole;
import com.openpath.exception.ConflictException;  // Maps to 409 Conflict via GlobalExceptionHandler
import com.openpath.exception.UnauthorizedException; // Maps to 401 Unauthorized via GlobalExceptionHandler
import com.openpath.repository.UserRepository;    // JPA repository from com.openpath.repository
import com.openpath.security.JwtService;          // JWT utility from com.openpath.security
import com.openpath.security.UserPrincipal;       // Spring Security principal from com.openpath.security
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Handles user registration and credential-based JWT authentication.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    @Value("${app.security.reviewer-invite-code:}")
    private String reviewerInviteCode;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;       // Bean from com.openpath.config.SecurityConfig
    private final AuthenticationManager authenticationManager; // Bean from com.openpath.config.SecurityConfig
    private final JwtService jwtService;

    /**
     * Registers a new user account, hashes the password with BCrypt, and returns a signed JWT.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        if (request.role() == UserRole.REVIEWER && !validReviewerInvite(request.reviewerInviteCode())) {
            throw new com.openpath.exception.ForbiddenOperationException("Reviewer registration requires an administrator-issued invite code");
        }

        // Throw ConflictException (com.openpath.exception) -> GlobalExceptionHandler returns 409
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(request.role())
                .preferredLanguage(request.preferredLanguage())
                .reminderOptIn(Boolean.TRUE.equals(request.reminderOptIn()))
                .build();

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(new UserPrincipal(saved));
        return toAuthResponse(saved, token);
    }

    private boolean validReviewerInvite(String supplied) {
        return reviewerInviteCode != null && !reviewerInviteCode.isBlank() && supplied != null &&
                java.security.MessageDigest.isEqual(
                        reviewerInviteCode.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Authenticates user credentials via Spring Security and issues a signed JWT.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            // Throw UnauthorizedException (com.openpath.exception) -> GlobalExceptionHandler returns 401
            throw new UnauthorizedException("Invalid email or password");
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        String token = jwtService.generateToken(new UserPrincipal(user));
        return toAuthResponse(user, token);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private AuthResponse toAuthResponse(User user, String token) {
        return new AuthResponse(
                token,
                "Bearer",
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getPreferredLanguage()
        );
    }
}

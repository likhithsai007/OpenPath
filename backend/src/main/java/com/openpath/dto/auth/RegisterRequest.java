package com.openpath.dto.auth;

import com.openpath.entity.enums.UserRole; // Reused from com.openpath.entity.enums
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Inbound payload for user registration.
 * Excludes server-derived fields such as id, passwordHash, and audit timestamps.
 */
public record RegisterRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotNull(message = "Role is required")
        UserRole role,

        @Size(max = 16, message = "Preferred language code must not exceed 16 characters")
        String preferredLanguage,

        Boolean reminderOptIn,

        String reviewerInviteCode
) {
}

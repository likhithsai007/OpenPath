package com.openpath.dto.auth;

import com.openpath.entity.enums.UserRole; // Reused from com.openpath.entity.enums

/**
 * Outbound authentication response containing the signed JWT and safe user
 * profile fields.
 */
public record AuthResponse(
                String token,
                String tokenType,
                Long userId,
                String name,
                String email,
                UserRole role,
                String preferredLanguage) {
}

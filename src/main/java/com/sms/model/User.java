package com.sms.model;

import java.time.LocalDateTime;

/**
 * Immutable domain model for an application user.
 *
 * <p>The {@code passwordHash} is the stored BCrypt hash - never a plaintext
 * password. It is intentionally kept out of any user-facing rendering.
 */
public record User(
        Integer userId,
        String username,
        String passwordHash,
        String fullName,
        Role role,
        boolean active,
        int failedAttempts,
        LocalDateTime lockedUntil,
        LocalDateTime createdAt
) {
    public User {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
    }

    /** True if the account is currently locked due to failed logins. */
    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }
}

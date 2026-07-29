package com.sms.model;

import java.time.LocalDateTime;

/**
 * Immutable record of an auditable event.
 */
public record AuditLog(
        Long auditId,
        String username,
        AuditAction action,
        String entity,
        Integer entityId,
        String details,
        LocalDateTime createdAt
) {
    public AuditLog {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required for an audit log");
        }
        if (action == null) {
            throw new IllegalArgumentException("Action is required for an audit log");
        }
        if (entity == null || entity.isBlank()) {
            throw new IllegalArgumentException("Entity is required for an audit log");
        }
    }

    /** Factory for a fresh (not-yet-persisted) audit entry. */
    public static AuditLog of(String username, AuditAction action, String entity,
                              Integer entityId, String details) {
        return new AuditLog(null, username, action, entity, entityId, details, null);
    }
}

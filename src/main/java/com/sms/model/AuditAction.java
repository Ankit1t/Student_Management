package com.sms.model;

/**
 * The set of auditable actions recorded in {@code audit_logs.action}.
 */
public enum AuditAction {
    CREATE,
    UPDATE,
    DELETE,
    LOGIN,
    LOGIN_FAILED,
    EXPORT
}

package com.sms.service;

import com.sms.dal.AuditDAO;
import com.sms.dal.Db;
import com.sms.model.AuditAction;
import com.sms.model.AuditLog;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Thin service around {@link AuditDAO}. Write methods accept an existing
 * {@link Connection} so an audit entry is written inside the same transaction
 * as the operation it records; read methods manage their own connection.
 */
public class AuditService {

    private final AuditDAO auditDAO;

    public AuditService(AuditDAO auditDAO) {
        this.auditDAO = auditDAO;
    }

    /** Records an event as part of the caller's transaction. */
    public void record(Connection conn, String username, AuditAction action,
                       String entity, Integer entityId, String details) throws SQLException {
        auditDAO.insert(conn, AuditLog.of(username, action, entity, entityId, details));
    }

    /** Records an event in its own transaction (for UI-triggered events such as EXPORT). */
    public void recordStandalone(String username, AuditAction action,
                                 String entity, Integer entityId, String details) {
        Db.inTransaction(conn -> {
            auditDAO.insert(conn, AuditLog.of(username, action, entity, entityId, details));
            return null;
        });
    }

    public List<AuditLog> recentEntries(int limit) {
        return Db.readOnly(conn -> auditDAO.findRecent(conn, limit));
    }
}

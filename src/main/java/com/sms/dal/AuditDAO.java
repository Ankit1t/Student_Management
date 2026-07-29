package com.sms.dal;

import com.sms.model.AuditAction;
import com.sms.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure JDBC data access for {@link AuditLog}. Inserts participate in the
 * caller's transaction so an audit row is only committed when the audited
 * operation itself commits.
 */
public class AuditDAO {

    public void insert(Connection conn, AuditLog entry) throws SQLException {
        final String sql = """
                INSERT INTO audit_logs (username, action, entity, entity_id, details)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, entry.username());
            stmt.setString(2, entry.action().name());
            stmt.setString(3, entry.entity());
            if (entry.entityId() != null) {
                stmt.setInt(4, entry.entityId());
            } else {
                stmt.setNull(4, java.sql.Types.INTEGER);
            }
            stmt.setString(5, entry.details());
            stmt.executeUpdate();
        }
    }

    public List<AuditLog> findRecent(Connection conn, int limit) throws SQLException {
        final String sql = """
                SELECT audit_id, username, action, entity, entity_id, details, created_at
                FROM audit_logs
                ORDER BY audit_id DESC
                LIMIT ?
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                List<AuditLog> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        }
    }

    private AuditLog map(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        Integer entityId = rs.getObject("entity_id") != null ? rs.getInt("entity_id") : null;
        return new AuditLog(
                rs.getLong("audit_id"),
                rs.getString("username"),
                AuditAction.valueOf(rs.getString("action")),
                rs.getString("entity"),
                entityId,
                rs.getString("details"),
                createdAt != null ? createdAt.toLocalDateTime() : null
        );
    }
}

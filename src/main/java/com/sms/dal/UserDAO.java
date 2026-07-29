package com.sms.dal;

import com.sms.model.Role;
import com.sms.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Pure JDBC data access for {@link User}. Parameterized throughout and driven
 * by a caller-supplied {@link Connection}.
 */
public class UserDAO {

    private static final String COLUMNS =
            "user_id, username, password_hash, full_name, role, is_active, failed_attempts, locked_until, created_at";

    public User insert(Connection conn, User user) throws SQLException {
        final String sql = """
                INSERT INTO users (username, password_hash, full_name, role, is_active)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, user.username());
            stmt.setString(2, user.passwordHash());
            stmt.setString(3, user.fullName());
            stmt.setString(4, user.role().name());
            stmt.setBoolean(5, user.active());
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Insert of user affected 0 rows");
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(conn, keys.getInt(1))
                            .orElseThrow(() -> new SQLException("Inserted user could not be reloaded"));
                }
            }
        }
        throw new SQLException("Creating user failed, no generated id returned");
    }

    public Optional<User> findByUsername(Connection conn, String username) throws SQLException {
        final String sql = "SELECT " + COLUMNS + " FROM users WHERE username = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<User> findById(Connection conn, int userId) throws SQLException {
        final String sql = "SELECT " + COLUMNS + " FROM users WHERE user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public long count(Connection conn) throws SQLException {
        final String sql = "SELECT COUNT(*) FROM users";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    /** Records a failed login and optionally sets a lockout timestamp. */
    public void updateLoginFailure(Connection conn, int userId, int failedAttempts,
                                   LocalDateTime lockedUntil) throws SQLException {
        final String sql = "UPDATE users SET failed_attempts = ?, locked_until = ? WHERE user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, failedAttempts);
            if (lockedUntil != null) {
                stmt.setTimestamp(2, Timestamp.valueOf(lockedUntil));
            } else {
                stmt.setNull(2, java.sql.Types.TIMESTAMP);
            }
            stmt.setInt(3, userId);
            stmt.executeUpdate();
        }
    }

    /** Clears the failed-attempt counter and lockout after a successful login. */
    public void resetLoginState(Connection conn, int userId) throws SQLException {
        final String sql = "UPDATE users SET failed_attempts = 0, locked_until = NULL WHERE user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        Timestamp lockedUntil = rs.getTimestamp("locked_until");
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new User(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                Role.valueOf(rs.getString("role")),
                rs.getBoolean("is_active"),
                rs.getInt("failed_attempts"),
                lockedUntil != null ? lockedUntil.toLocalDateTime() : null,
                createdAt != null ? createdAt.toLocalDateTime() : null
        );
    }
}

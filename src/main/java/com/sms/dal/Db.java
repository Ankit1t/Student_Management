package com.sms.dal;

import com.sms.exception.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Small functional helper that centralises connection and transaction
 * management so services never touch {@code try/catch/finally} boilerplate
 * or leak connections.
 *
 * <ul>
 *   <li>{@link #inTransaction} - runs work with autocommit off, commits on
 *       success and rolls back on any exception.</li>
 *   <li>{@link #readOnly} - runs work on a pooled connection with no explicit
 *       transaction.</li>
 * </ul>
 *
 * Checked {@link SQLException}s are converted into unchecked
 * {@link DataAccessException}s. Business runtime exceptions (e.g.
 * {@code ValidationException}) propagate unchanged after a rollback.
 */
public final class Db {

    private static final Logger log = LoggerFactory.getLogger(Db.class);

    private Db() {
    }

    @FunctionalInterface
    public interface TxFunction<T> {
        T apply(Connection conn) throws SQLException;
    }

    public static <T> T inTransaction(TxFunction<T> work) {
        try (Connection conn = DataSourceProvider.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.apply(conn);
                conn.commit();
                return result;
            } catch (RuntimeException e) {
                safeRollback(conn);
                throw e; // propagate business/unchecked exceptions unchanged
            } catch (SQLException e) {
                safeRollback(conn);
                throw new DataAccessException("Transactional operation failed", e);
            } finally {
                restoreAutoCommit(conn, previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to obtain database connection", e);
        }
    }

    public static <T> T readOnly(TxFunction<T> work) {
        try (Connection conn = DataSourceProvider.getConnection()) {
            return work.apply(conn);
        } catch (SQLException e) {
            throw new DataAccessException("Read operation failed", e);
        }
    }

    private static void safeRollback(Connection conn) {
        try {
            conn.rollback();
            log.warn("Transaction rolled back");
        } catch (SQLException ex) {
            log.error("Rollback failed", ex);
        }
    }

    private static void restoreAutoCommit(Connection conn, boolean value) {
        try {
            conn.setAutoCommit(value);
        } catch (SQLException ex) {
            log.error("Failed to restore auto-commit flag", ex);
        }
    }
}

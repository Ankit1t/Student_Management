package com.sms.dal;

import com.sms.exception.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates the application tables on first run by executing the idempotent
 * {@code CREATE TABLE IF NOT EXISTS} statements from {@code /schema.sql}.
 *
 * <p>The {@code CREATE DATABASE} and {@code USE} statements are skipped because
 * the pooled connection already targets the configured database; that database
 * must exist beforehand (create it once, or run {@code schema.sql} in full).
 */
public final class DatabaseBootstrap {

    private static final Logger log = LoggerFactory.getLogger(DatabaseBootstrap.class);
    private static final String SCHEMA_RESOURCE = "/schema.sql";

    private DatabaseBootstrap() {
    }

    public static void initializeSchema() {
        List<String> statements = loadTableStatements();
        Db.inTransaction(conn -> {
            executeAll(conn, statements);
            return null;
        });
        log.info("Schema verified/created ({} statements executed)", statements.size());
    }

    private static void executeAll(Connection conn, List<String> statements) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        }
    }

    private static List<String> loadTableStatements() {
        String raw = readSchema();
        List<String> statements = new ArrayList<>();
        for (String chunk : raw.split(";")) {
            String sql = stripComments(chunk).trim();
            if (sql.isEmpty()) {
                continue;
            }
            String upper = sql.toUpperCase();
            if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                continue; // connection is already bound to the target database
            }
            statements.add(sql);
        }
        return statements;
    }

    private static String stripComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\n")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("--")) {
                continue;
            }
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private static String readSchema() {
        try (InputStream in = DatabaseBootstrap.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (in == null) {
                throw new DataAccessException("Missing classpath resource: " + SCHEMA_RESOURCE);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } catch (IOException e) {
            throw new DataAccessException("Failed to read schema.sql", e);
        }
    }
}

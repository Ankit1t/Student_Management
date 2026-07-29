package com.sms.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Immutable application configuration loaded once from
 * {@code application.properties} on the classpath.
 *
 * <p>Any property may be overridden at runtime by an environment variable
 * whose name is the property key in UPPER_SNAKE_CASE (dots become
 * underscores). For example {@code db.password} is overridden by
 * {@code DB_PASSWORD}. This keeps credentials out of the packaged artifact.
 */
public final class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);
    private static final String RESOURCE = "/application.properties";

    private static final AppConfig INSTANCE = new AppConfig();

    private final Properties props = new Properties();

    private AppConfig() {
        try (InputStream in = AppConfig.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource: " + RESOURCE);
            }
            props.load(in);
            log.info("Loaded configuration from {}", RESOURCE);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load configuration", e);
        }
    }

    public static AppConfig get() {
        return INSTANCE;
    }

    /** Returns the raw string value, honouring environment-variable overrides. */
    public String getString(String key) {
        String envKey = key.toUpperCase().replace('.', '_');
        String env = System.getenv(envKey);
        if (env != null && !env.isBlank()) {
            return env;
        }
        String value = props.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Missing configuration key: " + key);
        }
        return value;
    }

    public String getString(String key, String defaultValue) {
        try {
            return getString(key);
        } catch (IllegalStateException e) {
            return defaultValue;
        }
    }

    public int getInt(String key) {
        return Integer.parseInt(getString(key).trim());
    }

    public int getInt(String key, int defaultValue) {
        try {
            return getInt(key);
        } catch (IllegalStateException | NumberFormatException e) {
            return defaultValue;
        }
    }

    public long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(getString(key).trim());
        } catch (IllegalStateException | NumberFormatException e) {
            return defaultValue;
        }
    }
}

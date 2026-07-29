package com.sms.dal;

import com.sms.config.AppConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Owns the single application-wide HikariCP {@link DataSource}.
 *
 * <p>The pool is created lazily on first use and closed once at shutdown via
 * {@link #shutdown()}. All DAOs obtain connections through {@link #getConnection()};
 * they never construct their own, which guarantees every connection is pooled
 * and returned when closed inside a try-with-resources block.
 */
public final class DataSourceProvider {

    private static final Logger log = LoggerFactory.getLogger(DataSourceProvider.class);

    private static volatile HikariDataSource dataSource;

    private DataSourceProvider() {
    }

    public static DataSource getDataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (DataSourceProvider.class) {
                ds = dataSource;
                if (ds == null) {
                    ds = build();
                    dataSource = ds;
                }
            }
        }
        return ds;
    }

    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    private static HikariDataSource build() {
        AppConfig cfg = AppConfig.get();

        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(cfg.getString("db.url"));
        hc.setUsername(cfg.getString("db.user"));
        hc.setPassword(cfg.getString("db.password"));
        hc.setPoolName(cfg.getString("db.pool.name", "sms-pool"));
        hc.setMaximumPoolSize(cfg.getInt("db.pool.maxSize", 10));
        hc.setMinimumIdle(cfg.getInt("db.pool.minIdle", 2));
        hc.setConnectionTimeout(cfg.getLong("db.pool.connectionTimeoutMs", 30_000));
        hc.setIdleTimeout(cfg.getLong("db.pool.idleTimeoutMs", 600_000));
        hc.setMaxLifetime(cfg.getLong("db.pool.maxLifetimeMs", 1_800_000));

        // Reasonable driver-level performance defaults.
        hc.addDataSourceProperty("cachePrepStmts", "true");
        hc.addDataSourceProperty("prepStmtCacheSize", "250");
        hc.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        log.info("Initialising HikariCP pool '{}' (maxSize={})",
                hc.getPoolName(), hc.getMaximumPoolSize());
        return new HikariDataSource(hc);
    }

    /** Closes the pool. Safe to call multiple times. */
    public static synchronized void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            log.info("Closing HikariCP pool");
            dataSource.close();
        }
        dataSource = null;
    }
}

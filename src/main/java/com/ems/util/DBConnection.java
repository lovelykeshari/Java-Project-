package com.ems.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Externalized MySQL JDBC connection pool using HikariCP.
 * Reads EMS_DB_URL, EMS_DB_USER, and EMS_DB_PASSWORD from environment variables,
 * system properties, or optional classpath db.properties. Never falls back to in-memory storage.
 */
public final class DBConnection {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/online_event_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static volatile HikariDataSource dataSource;
    private static volatile String initError;

    private DBConnection() {
    }

    public record ConnectionStatus(boolean connected, String databaseProduct,
                                   String databaseVersion, String catalog, String message) {
    }

    /** Lazily initializes and returns the MySQL connection pool. */
    private static synchronized HikariDataSource getDataSource() throws SQLException {
        if (dataSource != null && !dataSource.isClosed()) {
            return dataSource;
        }
        String url = ConfigUtil.get("EMS_DB_URL", "db.url", DEFAULT_URL);
        String user = ConfigUtil.get("EMS_DB_USER", "db.user", "");
        String password = ConfigUtil.get("EMS_DB_PASSWORD", "db.password", "");

        if (user == null || user.isBlank()) {
            initError = "Database user is not configured. Set EMS_DB_USER or src/main/resources/db.properties.";
            throw new SQLException(initError);
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            initError = "MySQL JDBC Driver (com.mysql.cj.jdbc.Driver) not found on classpath.";
            throw new SQLException(initError, e);
        }

        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(url);
            config.setUsername(user);
            config.setPassword(password == null ? "" : password);
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setMaximumPoolSize(10);
            config.setMinimumIdle(1);
            config.setConnectionTimeout(4000);
            config.setInitializationFailTimeout(-1);
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "128");
            dataSource = new HikariDataSource(config);
            initError = null;
            return dataSource;
        } catch (RuntimeException e) {
            initError = "Failed to initialize MySQL DataSource: " + e.getMessage();
            throw new SQLException(initError, e);
        }
    }

    /** Obtains a live MySQL JDBC connection from the pool. */
    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    /**
     * Executes a genuine connection and SELECT 1 verification against MySQL.
     * Never reports connected=true unless the JDBC connection and query both succeed.
     */
    public static ConnectionStatus testConnection() {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) == 1) {
                DatabaseMetaData meta = conn.getMetaData();
                String catalog = conn.getCatalog() != null ? conn.getCatalog() : "online_event_management";
                return new ConnectionStatus(
                        true,
                        meta.getDatabaseProductName(),
                        meta.getDatabaseProductVersion(),
                        catalog,
                        "Connected to MySQL (" + catalog + ") via JDBC."
                );
            }
            return new ConnectionStatus(false, "MySQL", "-", "-", "Verification query returned no rows.");
        } catch (SQLException e) {
            return new ConnectionStatus(false, "MySQL", "-", "-",
                    e.getMessage() != null ? e.getMessage() : "Unable to connect to MySQL.");
        }
    }

    public static String getLastInitError() {
        return initError;
    }

    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            dataSource = null;
        }
    }
}

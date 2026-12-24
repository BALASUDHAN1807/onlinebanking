package com.kdbank.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;

/** Connection pool, plus one place that knows how to commit and roll back. */
public final class Database implements AutoCloseable {

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection con) throws SQLException;
    }

    private final HikariDataSource pool;

    public Database(String driver, String url, String user, String password) {
        HikariConfig cfg = new HikariConfig();
        cfg.setDriverClassName(driver);
        cfg.setJdbcUrl(url);
        cfg.setUsername(user);
        cfg.setPassword(password);
        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(1);
        cfg.setMaxLifetime(300_000);   // cloud databases drop connections that stay open for long
        cfg.setConnectionTimeout(10_000);
        cfg.setAutoCommit(false);
        // Every statement then sees the latest committed rows, which the daily-limit
        // check relies on after it has waited for a row lock.
        cfg.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
        pool = new HikariDataSource(cfg);
    }

    public static Database from(AppConfig config) {
        return new Database(
                config.get("KDBANK_DB_DRIVER", "com.mysql.cj.jdbc.Driver"),
                config.get("KDBANK_DB_URL", "jdbc:mysql://localhost:3306/kdbank"),
                config.require("KDBANK_DB_USER"),
                config.require("KDBANK_DB_PASSWORD"));
    }

    /** Runs the work in one transaction: all of it is saved, or none of it. */
    public <T> T transaction(Work<T> work) {
        try (Connection con = pool.getConnection()) {
            try {
                T result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException | Error e) {
                try {
                    con.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    /** Creates any missing tables. Safe to run on every start, and when two servers start together. */
    public void createTables() {
        transaction(con -> {
            try (Statement st = con.createStatement()) {
                st.execute("SELECT GET_LOCK('kdbank_schema', 60)");
                try {
                    for (String sql : schema()) st.execute(sql);
                } finally {
                    st.execute("SELECT RELEASE_LOCK('kdbank_schema')");
                }
            }
            return null;
        });
    }

    /** The CREATE TABLE statements of database/schema.sql, which the build copies next to the classes. */
    static List<String> schema() {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("--[^\\n]*", "");
            return Arrays.stream(sql.split(";")).map(String::strip)
                    .filter(s -> s.startsWith("CREATE TABLE "))
                    .map(s -> s.replaceFirst("CREATE TABLE ", "CREATE TABLE IF NOT EXISTS "))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        pool.close();
    }

    public static final class DatabaseException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public DatabaseException(SQLException cause) {
            super(cause);
        }

        /** True when a UNIQUE column already holds the value (MySQL error 1062). */
        public boolean isDuplicate() {
            return ((SQLException) getCause()).getErrorCode() == 1062;
        }
    }
}

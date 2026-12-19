package edu.yu.team22;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;

public class DatabaseManager {

    // Attributes
    private String jdbcUrl;
    private Connection connection;

    // Constructor
    public DatabaseManager(String jdbcUrl) throws SQLException {
        this.jdbcUrl = jdbcUrl;
        this.connection = DriverManager.getConnection(this.jdbcUrl);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    // Initialize database
    void initialize() throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM sqlite_master
                WHERE type = 'table'
                AND name IN ('users', 'departments', 'courses',
                             'sections', 'schedules', 'enrollments')
                """;

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            if (!result.next() || result.getInt(1) != 6) {
                throw new SQLException("Database tables are missing!");
            }
        }
    }

    // Close connection
    void close() throws SQLException {
        connection.close();
    }

    // Start transaction
    void beginWrite() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("BEGIN IMMEDIATE");
        }
    }

    // Save transaction
    void commit() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("COMMIT");
        }
    }

    // Cancel transaction
    void rollback() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ROLLBACK");
        }
    }
}
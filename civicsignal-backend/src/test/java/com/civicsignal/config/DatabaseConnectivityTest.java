package com.civicsignal.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies that Spring Boot can connect to the configured PostgreSQL database,
 * execute a lightweight query, and properly close the borrowed connection.
 */
@SpringBootTest
@ActiveProfiles("test")
class DatabaseConnectivityTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void connectsToPostgreSqlExecutesSelectOneAndClosesConnection() throws SQLException {
        assertNotNull(dataSource, "DataSource bean should be configured by Spring Boot");

        Connection borrowedConnection;
        try (Connection connection = dataSource.getConnection()) {
            borrowedConnection = connection;

            assertTrue(connection.isValid(5), "Database connection should be valid");
            assertEquals("civicsignal_test_db", connection.getCatalog(),
        "Should connect to the isolated test database");

            try (PreparedStatement statement = connection.prepareStatement("SELECT 1");
                 ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next(), "SELECT 1 should return a row");
                assertEquals(1, resultSet.getInt(1), "SELECT 1 should return value 1");
            }
        }

        // HikariCP marks its proxy connection closed when returned to the pool.
        assertTrue(borrowedConnection.isClosed(),
                "Database connection should be closed after exiting try-with-resources");
    }
}

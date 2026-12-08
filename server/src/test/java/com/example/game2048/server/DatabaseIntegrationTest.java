package com.example.game2048.server;

import javax.sql.DataSource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Test
    void shouldConnectToPostgreSQL() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            assertTrue(
                    connection.isValid(5)
            );

            assertEquals(
                    "PostgreSQL",
                    connection.getMetaData()
                            .getDatabaseProductName()
            );
        }
    }

    @Test
    void shouldUseTestDatabase() throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(
                                "SELECT current_database()"
                        )
        ) {

            assertTrue(result.next());

            assertEquals(
                    "game2048_test",
                    result.getString(1)
            );
        }
    }

    @Test
    void shouldUseApplicationDatabaseUser() throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(
                                "SELECT current_user"
                        )
        ) {

            assertTrue(result.next());

            assertEquals(
                    "game2048_user",
                    result.getString(1)
            );
        }
    }

    @Test
    void shouldExecuteSqlQuery() throws SQLException {

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(
                                "SELECT 1"
                        )
        ) {

            assertTrue(result.next());

            assertEquals(
                    1,
                    result.getInt(1)
            );
        }
    }

    @Test
    void shouldCreateFlywaySchemaHistory() throws SQLException {

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                      AND table_name = 'flyway_schema_history'
                )
                """;

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(sql)
        ) {

            assertTrue(result.next());

            assertTrue(
                    result.getBoolean(1)
            );
        }
    }

    @Test
    void shouldApplyInitialMigration() throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM public.flyway_schema_history
                WHERE version = '1'
                  AND success = TRUE
                """;

        try (
                Connection connection =
                        dataSource.getConnection();

                Statement statement =
                        connection.createStatement();

                ResultSet result =
                        statement.executeQuery(sql)
        ) {

            assertTrue(result.next());

            assertEquals(
                    1L,
                    result.getLong(1)
            );
        }
    }

    @Test
    void shouldValidateAppliedMigrations() {

        assertDoesNotThrow(
                () -> flyway.validate()
        );
    }

    @Test
    void shouldNotHavePendingMigrations() {

        assertEquals(
                0,
                flyway.info().pending().length
        );
    }

    @Test
    void shouldDisableFlywayClean() {

        assertTrue(
                flyway.getConfiguration()
                        .isCleanDisabled()
        );
    }
}
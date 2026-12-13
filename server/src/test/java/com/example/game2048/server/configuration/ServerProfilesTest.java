package com.example.game2048.server.configuration;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class ServerProfilesTest {

    @Test
    void defaultsToDevelopment() {
        var env = load(null, Map.of("DB_PASSWORD", "example"));
        assertArrayEquals(new String[]{"dev"}, env.getDefaultProfiles());
        assertEquals("jdbc:postgresql://localhost:5432/game2048",
                env.getRequiredProperty("spring.datasource.url"));
        assertEquals("game2048_user", env.getRequiredProperty("spring.datasource.username"));
        assertEquals("example", env.getRequiredProperty("spring.datasource.password"));
        assertEquals("127.0.0.1", env.getRequiredProperty("server.address"));
        assertEquals("8080", env.getRequiredProperty("server.port"));
    }

    @Test
    void developmentAcceptsEnvironmentOverrides() {
        var env = load("dev", Map.of(
                "DB_URL", "jdbc:postgresql://localhost:5433/custom",
                "DB_USERNAME", "custom_user",
                "DB_PASSWORD", "example",
                "SERVER_PORT", "9090",
                "SERVER_ADDRESS", "0.0.0.0"));
        assertEquals("jdbc:postgresql://localhost:5433/custom", env.getRequiredProperty("spring.datasource.url"));
        assertEquals("custom_user", env.getRequiredProperty("spring.datasource.username"));
        assertEquals("9090", env.getRequiredProperty("server.port"));
        assertEquals("0.0.0.0", env.getRequiredProperty("server.address"));
    }

    @Test
    void testProfileIgnoresDevelopmentDatabaseSettings() {
        var env = load("test", Map.of("DB_URL", "jdbc:postgresql://localhost:5432/other",
                "DB_USERNAME", "other", "DB_PASSWORD", "example", "SERVER_PORT", "9090"));
        assertEquals("jdbc:postgresql://localhost:5432/game2048_test", env.getRequiredProperty("spring.datasource.url"));
        assertEquals("game2048_user", env.getRequiredProperty("spring.datasource.username"));
        assertEquals("example", env.getRequiredProperty("spring.datasource.password"));
        assertEquals("0", env.getRequiredProperty("server.port"));
    }

    @Test
    void testProfileSupportsDedicatedCredentials() {
        var env = load("test", Map.of("TEST_DB_URL", "jdbc:postgresql://localhost:5433/game2048_test",
                "TEST_DB_USERNAME", "test_user", "TEST_DB_PASSWORD", "test-example", "DB_PASSWORD", "other"));
        assertEquals("jdbc:postgresql://localhost:5433/game2048_test", env.getRequiredProperty("spring.datasource.url"));
        assertEquals("test_user", env.getRequiredProperty("spring.datasource.username"));
        assertEquals("test-example", env.getRequiredProperty("spring.datasource.password"));
    }

    @Test
    void productionUsesExplicitCredentials() {
        var env = load("prod", Map.of("DB_URL", "jdbc:postgresql://db:5432/game2048",
                "DB_USERNAME", "prod_user", "DB_PASSWORD", "example"));
        assertEquals("jdbc:postgresql://db:5432/game2048", env.getRequiredProperty("spring.datasource.url"));
        assertEquals("prod_user", env.getRequiredProperty("spring.datasource.username"));
        assertEquals("example", env.getRequiredProperty("spring.datasource.password"));
    }

    @Test
    void productionHasNoDatabaseCredentialDefaults() {
        var env = load("prod", Map.of());
        for (String key : new String[]{"url", "username", "password"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> env.getRequiredProperty("spring.datasource." + key));
        }
    }

    @Test
    void allProfilesKeepSharedDatabaseAndHealthSettings() {
        for (String profile : new String[]{"dev", "test", "prod"}) {
            var env = load(profile, Map.of());
            assertEquals("validate", env.getRequiredProperty("spring.jpa.hibernate.ddl-auto"));
            assertEquals("false", env.getRequiredProperty("spring.jpa.open-in-view"));
            assertEquals("true", env.getRequiredProperty("spring.flyway.enabled"));
            assertEquals("true", env.getRequiredProperty("spring.flyway.clean-disabled"));
            assertEquals("health", env.getRequiredProperty("management.endpoints.web.exposure.include"));
            assertEquals("never", env.getRequiredProperty("management.endpoint.health.show-details"));
        }
    }

    private StandardEnvironment load(String profile, Map<String, Object> values) {
        var env = new StandardEnvironment();
        env.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        env.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        env.getPropertySources().addFirst(new MapPropertySource("test-values", values));
        env.getPropertySources().addFirst(new MapPropertySource("test-location",
                Map.of("spring.config.location", "classpath:/")));
        if (profile != null) {
            env.setActiveProfiles(profile);
        }
        ConfigDataEnvironmentPostProcessor.applyTo(env);
        return env;
    }
}

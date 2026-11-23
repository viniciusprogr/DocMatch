package com.smarthealth.user.infrastructure;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Aplica as migrations do Flyway em um PostgreSQL real e valida o mapeamento JPA
 * (ddl-auto=validate). Executa apenas quando há Docker disponível (ex.: GitHub Actions).
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywayMigrationsTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrationsCreateSpecSchema() {
        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);

        assertThat(tables).contains("users", "preferences", "recommendation_history", "flyway_schema_history");
    }

    @Test
    void databaseGeneratesIdAndCreationDate() {
        jdbc.update("INSERT INTO users (name, email, password_hash) VALUES ('Teste', 'it@example.com', 'hash')");

        var row = jdbc.queryForMap("SELECT id, created_at FROM users WHERE email = 'it@example.com'");
        assertThat(row.get("id")).isNotNull();
        assertThat(row.get("created_at")).isNotNull();
    }
}

package com.marta.onboarding.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs db/migration against a real Postgres.
 *
 * Nothing did this before, which is why the schema drifted: V4 forgot the audit columns its
 * entities required (patched by V5), cases.status still defaulted to a value absent from the
 * CaseStatus enum, and no enum column had a CHECK constraint.
 */
@Testcontainers
class MigrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private Flyway flyway() {
        return Flyway.configure()
            .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
            .locations("classpath:db/migration")
            // Production sets this true; force it off here so a missing V1 fails loudly
            // instead of being silently baselined over.
            .baselineOnMigrate(false)
            .cleanDisabled(false)
            .load();
    }

    @Test
    @DisplayName("Every migration applies cleanly to an empty database")
    void allMigrationsApply() {
        Flyway flyway = flyway();
        flyway.clean();

        MigrateResult result = flyway.migrate();

        assertThat(result.success).isTrue();
        assertThat(result.migrationsExecuted).isGreaterThan(0);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    @Test
    @DisplayName("Migrations are idempotent: a second run is a no-op, not an error")
    void migrationsAreRepeatable() {
        Flyway flyway = flyway();
        flyway.clean();
        flyway.migrate();

        MigrateResult second = flyway.migrate();

        assertThat(second.success).isTrue();
        assertThat(second.migrationsExecuted).isZero();
    }

    @Test
    @DisplayName("Reference-data migrations create no user accounts (credentials must not ship)")
    void seedDataContainsNoUsers() throws SQLException {
        Flyway flyway = flyway();
        flyway.clean();
        flyway.migrate();

        // V2 previously seeded five accounts sharing one committed bcrypt hash, admin
        // included, in every environment. Dev logins now come from DevDataSeeder instead.
        assertThat(countOf("users")).isZero();
        assertThat(countOf("cases")).isZero();

        // Reference data should still be there.
        assertThat(countOf("programs")).isPositive();
        assertThat(countOf("document_templates")).isPositive();
        assertThat(countOf("cohorts")).isPositive();
    }

    @Test
    @DisplayName("No row anywhere references the removed TRC role")
    void noTrcRolesRemain() throws SQLException {
        Flyway flyway = flyway();
        flyway.clean();
        flyway.migrate();

        assertThat(queryStrings("SELECT role FROM users WHERE role = 'TRC'")).isEmpty();
    }

    @Test
    @DisplayName("audit_log rejects UPDATE and DELETE — append-only is enforced, not documented")
    void auditLogIsAppendOnly() throws SQLException {
        Flyway flyway = flyway();
        flyway.clean();
        flyway.migrate();

        try (Connection c = connect()) {
            c.createStatement().executeUpdate("""
                INSERT INTO audit_log (action, entity_type, summary)
                VALUES ('TEST_ACTION', 'Case', 'inserted by test')
                """);

            // §7 requires the trail be append-only. A trigger holds regardless of which role
            // the application connects as, unlike revoking table privileges.
            assertThatThrownBy(() -> c.createStatement().executeUpdate(
                    "UPDATE audit_log SET summary = 'tampered' WHERE action = 'TEST_ACTION'"))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("append-only");

            assertThatThrownBy(() -> c.createStatement().executeUpdate(
                    "DELETE FROM audit_log WHERE action = 'TEST_ACTION'"))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("append-only");

            assertThat(countOf("audit_log")).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("BR-02: the partial unique index rejects a second non-terminal case per intern")
    void br02_partialUniqueIndexEnforcesOneActiveCase() throws SQLException {
        Flyway flyway = flyway();
        flyway.clean();
        flyway.migrate();

        try (Connection c = connect()) {
            c.createStatement().executeUpdate("""
                INSERT INTO users (id, email, name, role, active, user_status, password_hash)
                VALUES ('11111111-1111-1111-1111-111111111111', 'br02@example.com',
                        'BR02 Intern', 'INTERN', true, 'ACTIVE', 'x')
                """);

            String insertCase = """
                INSERT INTO cases (case_number, title, status, intern_id, internship_start_date)
                VALUES ('%s', 'Case', 'DOCUMENTS',
                        '11111111-1111-1111-1111-111111111111', CURRENT_DATE)
                """;

            c.createStatement().executeUpdate(insertCase.formatted("BR02-1"));

            // Second active case for the same intern must be refused at the database, not just
            // by a service-layer check that a race could slip past.
            assertThatThrownBy(() -> c.createStatement().executeUpdate(insertCase.formatted("BR02-2")))
                .isInstanceOf(SQLException.class);

            // Completing the first frees the intern for a new case.
            c.createStatement().executeUpdate(
                "UPDATE cases SET status = 'COMPLETE' WHERE case_number = 'BR02-1'");
            c.createStatement().executeUpdate(insertCase.formatted("BR02-3"));

            assertThat(countOf("cases")).isEqualTo(2);
        }
    }

    private long countOf(String table) throws SQLException {
        try (Connection c = connect();
             ResultSet rs = c.createStatement().executeQuery("SELECT count(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private List<String> queryStrings(String sql) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = connect();
             ResultSet rs = c.createStatement().executeQuery(sql)) {
            while (rs.next()) {
                out.add(rs.getString(1));
            }
        }
        return out;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }
}

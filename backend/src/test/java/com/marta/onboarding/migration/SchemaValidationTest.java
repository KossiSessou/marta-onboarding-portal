package com.marta.onboarding.migration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Boots the whole application against a freshly migrated Postgres with
 * {@code ddl-auto=validate}, so Hibernate checks every entity mapping against the real
 * schema. If a migration and an entity disagree, the context fails to start and this test
 * fails — which is the check that was missing when V4 shipped without the audit columns its
 * entities required.
 *
 * Deliberately has no assertions: a successfully started context IS the assertion.
 */
@SpringBootTest(properties = {
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.baseline-on-migrate=false",
    // Parseable dummy — S3Config only builds a client, it performs no I/O at startup.
    "azure.storage.connection-string=DefaultEndpointsProtocol=http;AccountName=devstoreaccount1;"
        + "AccountKey=Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==;"
        + "BlobEndpoint=http://localhost:10000/devstoreaccount1;",
    "azure.storage.container-name=test-docs",
    "jwt.secret=test-secret-key-at-least-256-bits-long-for-hmac-sha-signing-ok"
})
@Testcontainers
class SchemaValidationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    @DisplayName("Entity mappings match the migrated schema")
    void entitiesMatchSchema() {
        // Intentionally empty — see class javadoc.
    }
}

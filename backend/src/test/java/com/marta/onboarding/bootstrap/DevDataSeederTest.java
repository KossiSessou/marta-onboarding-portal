package com.marta.onboarding.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The seeder creates five accounts sharing one password. {@code @Profile("dev")} is the first line
 * of defence; this check is the second, because a configuration slip should not be able to publish
 * those credentials on a reachable URL.
 */
class DevDataSeederTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "http://localhost:3000",
        "http://localhost",
        "https://localhost:3000/",
        "http://127.0.0.1:3000",
        "http://host.docker.internal:3000",
    })
    @DisplayName("Recognises a developer machine, so local seeding still works")
    void allowsLocalhost(String url) {
        assertThat(DevDataSeeder.isLocalhost(url)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "https://portal.marta.example.com",
        "https://frontend.happysea-1234.eastus.azurecontainerapps.io",
        "http://10.0.0.5:3000",
        // Close enough to fool a naive `contains("localhost")` check.
        "https://localhost.evil.example.com",
        "https://notlocalhost.example.com",
        "not a url",
    })
    @DisplayName("Refuses anything reachable, including hosts that merely look local")
    void rejectsRemote(String url) {
        assertThat(DevDataSeeder.isLocalhost(url)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("Absent configuration is not treated as a developer machine")
    void rejectsMissing(String url) {
        assertThat(DevDataSeeder.isLocalhost(url)).isFalse();
    }
}

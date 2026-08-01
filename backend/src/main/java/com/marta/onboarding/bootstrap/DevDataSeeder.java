package com.marta.onboarding.bootstrap;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Creates one login per role so the app is usable locally.
 *
 * This deliberately does NOT live in a Flyway migration. V2 runs in every environment
 * including production, and it previously shipped five accounts — admin included — sharing
 * one bcrypt hash committed to the repo, while the login page offered one-click sign-in for
 * each. Anyone who reached the deployed login page was one click from ADMIN.
 *
 * Guarded by {@code @Profile("dev")}, so it cannot be activated by accident in production:
 * the bean simply does not exist unless the dev profile is on. Idempotent — safe to restart.
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder implements ApplicationRunner {

    private static final String DEFAULT_DEV_PASSWORD = "dev-only-change-me";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.dev-seed-password:" + DEFAULT_DEV_PASSWORD + "}")
    private String devPassword;

    /** Used only to decide whether this instance is reachable — see run(). */
    @Value("${app.frontend-base-url:http://localhost:3000}")
    private String frontendBaseUrl;

    static boolean isLocalhost(String url) {
        if (url == null || url.isBlank()) return false;
        try {
            String host = java.net.URI.create(url.trim()).getHost();
            return "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host)
                || "::1".equals(host)
                || "host.docker.internal".equalsIgnoreCase(host);
        } catch (IllegalArgumentException e) {
            // An unparseable URL is not evidence of a developer machine.
            return false;
        }
    }

    private record DevUser(String email, String name, String martaId, Role role) {}

    private static final List<DevUser> DEV_USERS = List.of(
        new DevUser("admin@marta.com", "System Admin", "MARTA001", Role.ADMIN),
        new DevUser("hr@marta.com", "HR Director", "MARTA002", Role.HR),
        new DevUser("servicedesk@marta.com", "Service Desk Lead", "MARTA003", Role.SERVICE_DESK),
        new DevUser("poc@marta.com", "Program Coordinator", "MARTA005", Role.POC),
        new DevUser("intern1@example.com", "Alice Johnson", null, Role.INTERN)
    );

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Belt and braces on top of @Profile("dev").
        //
        // If the dev profile is ever switched on somewhere reachable — a copied deployment
        // template, a mistyped variable — the profile check alone would publish five accounts
        // sharing one password on a public URL. That is the exact hole removed in Phase 0, and a
        // configuration slip should not be able to reopen it. A reachable base URL is the most
        // reliable signal available that this is not a developer's machine.
        if (!isLocalhost(frontendBaseUrl)) {
            log.error("Refusing to seed dev accounts: app.frontend-base-url is '{}', which is not "
                + "localhost. If this is production, unset SPRING_PROFILES_ACTIVE=dev and use "
                + "BOOTSTRAP_ADMIN_EMAIL instead.", frontendBaseUrl);
            return;
        }

        if (DEFAULT_DEV_PASSWORD.equals(devPassword)) {
            log.warn("Dev seed is using the built-in default password. Set DEV_SEED_PASSWORD to override.");
        }

        String hash = passwordEncoder.encode(devPassword);
        int created = 0;

        for (DevUser dev : DEV_USERS) {
            if (userRepository.findByEmail(dev.email()).isPresent()) {
                continue;
            }
            userRepository.save(User.builder()
                .email(dev.email())
                .name(dev.name())
                .martaId(dev.martaId())
                .role(dev.role())
                .active(true)
                .passwordHash(hash)
                .build());
            created++;
        }

        if (created > 0) {
            log.info("Dev seed: created {} user(s), one per role. Password comes from DEV_SEED_PASSWORD.", created);
        }
    }
}

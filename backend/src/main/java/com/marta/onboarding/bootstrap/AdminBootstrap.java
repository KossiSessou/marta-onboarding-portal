package com.marta.onboarding.bootstrap;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.UserStatus;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.security.ActivationCodes;
import com.marta.onboarding.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Creates the first ADMIN so a fresh deployment can be signed into.
 *
 * Without this the system is unbootstrappable outside dev. Migrations create no users; creating one
 * requires USER_MANAGE; USER_MANAGE requires being signed in as an ADMIN. Removing the seeded
 * accounts (they shipped a known password to production) closed a security hole and opened this one.
 *
 * Deliberately issues an activation code rather than accepting a password from configuration:
 *
 *  - No credential sits in an environment variable or deployment manifest.
 *  - The first admin chooses their own password, subject to the same rules as everyone else.
 *  - It reuses the §7.1 activation flow instead of inventing a parallel one.
 *
 * The code is also logged at WARN. That is a real, small exposure — anyone who can read startup logs
 * for the ~14-day window can claim the account — and it is a deliberate trade: without it, a
 * deployment where mail is misconfigured has no way in at all, which is the failure this class
 * exists to prevent. It only ever fires when no ADMIN exists.
 *
 * Not active under the `dev` profile, where {@link DevDataSeeder} covers it.
 */
@Slf4j
@Component
@Profile("!dev")
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final EmailService emailService;

    @Value("${app.bootstrap-admin-email:}")
    private String bootstrapEmail;

    @Value("${app.bootstrap-admin-name:MARTA Administrator}")
    private String bootstrapName;

    @Value("${app.frontend-base-url:http://localhost:3000}")
    private String frontendBaseUrl;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (bootstrapEmail == null || bootstrapEmail.isBlank()) {
            log.info("No BOOTSTRAP_ADMIN_EMAIL configured — skipping admin bootstrap.");
            return;
        }

        List<User> admins = userRepository.findByRole(Role.ADMIN);

        if (admins.isEmpty()) {
            issueInvite(newAdmin(), "Created first administrator");
            return;
        }

        // The realistic failure mode: the bootstrap ran, nobody activated, the code expired, and
        // the deployment is now locked out with an ADMIN row that cannot be used.
        admins.stream()
            .filter(u -> u.getUserStatus() == UserStatus.INVITED)
            .filter(u -> bootstrapEmail.equalsIgnoreCase(u.getEmail()))
            .filter(u -> !u.hasUsableActivationCode(Instant.now()))
            .findFirst()
            .ifPresentOrElse(
                stale -> issueInvite(stale, "Reissued expired activation code for administrator"),
                () -> log.info("Administrator already exists — skipping admin bootstrap."));
    }

    private User newAdmin() {
        return userRepository.findByEmail(bootstrapEmail).orElseGet(() -> User.builder()
            .email(bootstrapEmail)
            .name(bootstrapName)
            .role(Role.ADMIN)
            .build());
    }

    private void issueInvite(User admin, String what) {
        String code = ActivationCodes.newActivationCode();

        admin.setRole(Role.ADMIN);
        admin.setUserStatus(UserStatus.INVITED);
        admin.setActive(true);
        admin.setPasswordHash(null);
        admin.setActivationCode(code);
        admin.setActivationExpiresAt(Instant.now().plus(ActivationCodes.ACTIVATION_TTL));
        userRepository.save(admin);

        try {
            emailService.sendActivationEmail(admin.getEmail(), admin.getName(), code);
        } catch (Exception e) {
            // Never fatal: the log line below is the fallback, and is the reason it exists.
            log.warn("Could not send the bootstrap activation email: {}", e.getMessage());
        }

        log.warn("""

            ════════════════════════════════════════════════════════════════
             {} — {}
             Activate at: {}/activate?token={}
             This code expires in 14 days and can be used once.
            ════════════════════════════════════════════════════════════════
            """, what, admin.getEmail(), frontendBaseUrl, code);
    }
}

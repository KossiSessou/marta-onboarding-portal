package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.annotation.PostConstruct;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final UserRepository userRepository;

    /** Base URL of the portal, for links in outgoing mail. Must be set per environment. */
    @Value("${app.frontend-base-url:http://localhost:3000}")
    private String frontendBaseUrl;

    /**
     * Address outgoing mail is sent from. Must be authorised by the provider.
     *
     * Initialised rather than left null so the checks below hold when the field is not injected —
     * constructed directly in a test, say — instead of failing with a NullPointerException.
     */
    @Value("${app.mail.from:}")
    private String mailFrom = "";

    /**
     * Warn at startup rather than on the first send.
     *
     * Every message here was built without a From header. The dev file-writer accepted that, so
     * it looked fine locally; the SMTP provider answered "550 MIME message is missing 'From'
     * header" and the first administrator's activation email was lost. A misconfigured sender
     * should be visible when the app boots, not the first time someone is waiting on an email.
     */
    @PostConstruct
    void warnIfSenderMissing() {
        if (mailFrom.isBlank()) {
            log.error("app.mail.from is not set. Outgoing mail has no From header and providers "
                + "will reject it — activation and password-reset emails will not arrive. Set "
                + "MAIL_FROM to an address your provider has authorised to send.");
        }
    }

    /**
     * Apply the sender, failing loudly when it is not configured.
     *
     * Deliberately not silent: a send that cannot succeed should raise, so NotificationSender
     * records the failure and retries rather than marking the row delivered.
     */
    private void applyFrom(MimeMessageHelper helper) throws MessagingException {
        if (mailFrom.isBlank()) {
            throw new IllegalStateException(
                "Cannot send mail: app.mail.from is not set, so the message has no From header. "
                    + "Set MAIL_FROM to an address authorised by your mail provider.");
        }
        helper.setFrom(mailFrom);
    }

    /**
     * Send one notification email.
     *
     * Throws on failure so {@code NotificationSender} can retry with backoff. This used to
     * catch and log, which meant a delivery failure was indistinguishable from success and the
     * message was simply lost.
     *
     * No {@code @Async}: the worker provides the asynchrony now. The annotation was also inert,
     * because nothing enables {@code @EnableAsync} — and had it been switched on, the worker
     * would have marked every row SENT before delivery was even attempted.
     */
    public void sendNotificationEmail(UUID recipientId, String title, String message) {
        User user = userRepository.findById(recipientId).orElse(null);
        if (user == null || !user.isNotificationOptIn()) return;

        try {
            Context context = new Context();
            context.setVariable("name", user.getName());
            context.setVariable("title", title);
            context.setVariable("message", message);

            String htmlContent = templateEngine.process("notification", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            applyFrom(helper);
            helper.setTo(user.getEmail());
            helper.setSubject("MARTA Onboarding: " + title);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Email sent to {}: {}", user.getEmail(), title);
        } catch (MessagingException e) {
            throw new IllegalStateException("Could not build email for " + user.getEmail(), e);
        }
    }

    public void sendActivationEmail(String email, String name, String code) {
        try {
            Context context = new Context();
            context.setVariable("name", name);
            // Was hardcoded to http://localhost:3000, so every deployed environment emailed
            // interns a dead link — §10 #1 could not pass anywhere real.
            context.setVariable("activationUrl", frontendBaseUrl + "/activate?token=" + code);
            context.setVariable("activationCode", code);

            String htmlContent = templateEngine.process("activation", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            applyFrom(helper);
            helper.setTo(email);
            helper.setSubject("Welcome to MARTA Technology Internship Portal");
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Activation email sent to {}", email);
        } catch (MessagingException e) {
            log.error("Failed to send activation email to {}: {}", email, e.getMessage());
        }
    }

    /**
     * Previously a {@code // TODO: Send password reset email} — so forgotPassword rotated the
     * token and told the user nothing, which was worse than the feature not existing.
     */
    public void sendPasswordResetEmail(String email, String name, String token) {
        try {
            Context context = new Context();
            context.setVariable("name", name);
            context.setVariable("title", "Reset your password");
            context.setVariable("message",
                "Use this link within the next hour to choose a new password: "
                    + frontendBaseUrl + "/reset-password?token=" + token
                    + "\n\nIf you did not request this, you can ignore this email.");

            String htmlContent = templateEngine.process("notification", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            applyFrom(helper);
            helper.setTo(email);
            helper.setSubject("MARTA Onboarding: reset your password");
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Password reset email sent to {}", email);
        } catch (MessagingException e) {
            log.error("Failed to send reset email to {}: {}", email, e.getMessage());
        }
    }
}

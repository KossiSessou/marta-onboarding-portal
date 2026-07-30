package com.marta.onboarding.config;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * §7 asks for a "file adapter in dev". Writes each outgoing message to {@code ./tmp/mail} as a
 * {@code .eml} file instead of talking to SMTP.
 *
 * Without this, dev mail was actively misleading rather than merely absent: application.yml
 * defaults to smtp.gmail.com with empty credentials, every send threw, and the exception was
 * swallowed — so activation links and notifications disappeared with a single log line and HR
 * had no way to tell an invite had failed.
 *
 * Real SMTP is used in every other profile; this bean does not exist outside {@code dev}.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DevMailConfig {

    private static final DateTimeFormatter STAMP =
        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Bean
    @Primary
    public JavaMailSender fileJavaMailSender() {
        Path outputDir = Path.of("tmp", "mail");
        log.info("Dev profile: email is written to {} instead of being sent", outputDir.toAbsolutePath());
        return new FileMailSender(outputDir);
    }

    /**
     * Extends JavaMailSenderImpl so MimeMessage construction, encoding and helper behaviour stay
     * identical to production; only the final transport step is replaced.
     */
    static class FileMailSender extends JavaMailSenderImpl {

        private final Path outputDir;
        private final AtomicInteger counter = new AtomicInteger();

        FileMailSender(Path outputDir) {
            this.outputDir = outputDir;
        }

        @Override
        protected void doSend(MimeMessage[] messages, Object[] originalMessages) {
            try {
                Files.createDirectories(outputDir);
            } catch (Exception e) {
                throw new IllegalStateException("Cannot create dev mail directory " + outputDir, e);
            }

            for (MimeMessage message : messages) {
                String name = "%s-%03d.eml".formatted(
                    LocalDateTime.now().format(STAMP), counter.incrementAndGet());
                Path target = outputDir.resolve(name);

                try (OutputStream out = Files.newOutputStream(target)) {
                    message.writeTo(out);
                } catch (Exception e) {
                    // Thrown, not logged: NotificationSender needs to see a failure to retry.
                    throw new IllegalStateException("Could not write dev email " + target, e);
                }

                log.info("Dev email written to {} (subject: {})", target, subjectOf(message));
            }
        }

        private String subjectOf(MimeMessage message) {
            try {
                return message.getSubject();
            } catch (Exception e) {
                return "(unreadable)";
            }
        }
    }
}

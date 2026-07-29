package com.marta.onboarding.service;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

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

    @Async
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
            helper.setTo(user.getEmail());
            helper.setSubject("MARTA Onboarding: " + title);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Email sent to {}: {}", user.getEmail(), title);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    @Async
    public void sendActivationEmail(String email, String name, String token) {
        try {
            Context context = new Context();
            context.setVariable("name", name);
            context.setVariable("activationUrl", "http://localhost:3000/activate?token=" + token);

            String htmlContent = templateEngine.process("activation", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("Welcome to MARTA Technology Internship Portal");
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
            log.info("Activation email sent to {}", email);
        } catch (MessagingException e) {
            log.error("Failed to send activation email to {}: {}", email, e.getMessage());
        }
    }
}

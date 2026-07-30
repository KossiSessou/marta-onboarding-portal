package com.marta.onboarding.scheduler;

import com.marta.onboarding.domain.Notification;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.NotificationStatus;
import com.marta.onboarding.repository.NotificationRepository;
import com.marta.onboarding.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Delivers queued notifications — the "worker sends" half of §7's "row first, worker sends".
 *
 * Writing and sending are separated so that a mail outage cannot roll back the business change
 * that triggered the notification, and cannot silently discard the message either. Previously
 * NotificationService called EmailService inline and swallowed the exception, so in dev — where
 * spring.mail has no credentials — every notification vanished with a log line.
 *
 * Rows are claimed with SELECT ... FOR UPDATE SKIP LOCKED, so several instances can share the
 * queue without double-sending.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationSender {

    private static final int BATCH_SIZE = 50;
    /** §7 asks for exponential backoff; six tries spans roughly an hour. */
    private static final int MAX_ATTEMPTS = 6;

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Scheduled(fixedDelayString = "${app.notification-send-interval-ms:30000}")
    @Transactional
    public void sendPending() {
        List<Notification> batch = notificationRepository.claimPending(BATCH_SIZE);
        if (batch.isEmpty()) {
            return;
        }

        int sent = 0;
        int failed = 0;

        for (Notification n : batch) {
            // IN_APP notifications are delivered by being readable; there is nothing to send.
            if (n.getChannel() == NotificationChannel.IN_APP) {
                markSent(n);
                sent++;
                continue;
            }

            try {
                emailService.sendNotificationEmail(n.getRecipientId(), n.getTitle(), n.getMessage());
                markSent(n);
                sent++;
            } catch (Exception e) {
                recordFailure(n, e);
                failed++;
            }
        }

        log.info("Notification sweep: {} sent, {} deferred or failed", sent, failed);
    }

    private void markSent(Notification n) {
        n.setStatus(NotificationStatus.SENT);
        n.setSentAt(Instant.now());
        n.setAttemptCount(n.getAttemptCount() + 1);
        n.setNextAttemptAt(null);
        notificationRepository.save(n);
    }

    private void recordFailure(Notification n, Exception e) {
        int attempts = n.getAttemptCount() + 1;
        n.setAttemptCount(attempts);
        n.setLastError(e.getClass().getSimpleName() + ": " + e.getMessage());

        if (attempts >= MAX_ATTEMPTS) {
            // Terminal. Visible in §4's Admin delivery log rather than lost.
            n.setStatus(NotificationStatus.FAILED);
            n.setNextAttemptAt(null);
            log.error("Notification {} failed permanently after {} attempts: {}",
                n.getId(), attempts, n.getLastError());
        } else {
            n.setNextAttemptAt(Instant.now().plus(backoff(attempts)));
            log.warn("Notification {} attempt {} failed, retrying at {}",
                n.getId(), attempts, n.getNextAttemptAt());
        }
        notificationRepository.save(n);
    }

    /** 2, 4, 8, 16, 32 minutes. */
    private Duration backoff(int attempts) {
        return Duration.ofMinutes((long) Math.pow(2, attempts));
    }
}

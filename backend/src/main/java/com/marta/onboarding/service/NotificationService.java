package com.marta.onboarding.service;

import com.marta.onboarding.domain.Notification;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.NotificationStatus;
import com.marta.onboarding.dto.notification.NotificationResponse;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    @Transactional(readOnly = true)
    public List<NotificationResponse> listByUser(UUID userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listUnread(UUID userId) {
        return notificationRepository.findByRecipientIdAndReadFalse(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(UUID id) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllAsRead(UUID userId) {
        List<Notification> unread = notificationRepository.findByRecipientIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Transactional
    public void sendNotification(UUID recipientId, String title, String message,
                                  NotificationCategory category, NotificationChannel channel,
                                  String entityType, UUID entityId) {
        enqueue(recipientId, title, message, category, channel, entityType, entityId, null);
    }

    /**
     * Write a notification row. Delivery happens separately.
     *
     * §7 is explicit: "Row first, worker sends... Never send inline from a request handler."
     * This previously called EmailService directly and swallowed any failure with a log line,
     * which meant (a) request threads blocked on SMTP inside an open transaction — EmailService
     * is annotated @Async but nothing enables it — and (b) every notification vanished silently
     * in dev, where spring.mail has no credentials.
     *
     * @param dedupeKey optional idempotency key. When a row with this key already exists the
     *                  call is a no-op, which is what makes repeated scheduler sweeps safe.
     */
    @Transactional
    public void enqueue(UUID recipientId, String title, String message,
                        NotificationCategory category, NotificationChannel channel,
                        String entityType, UUID entityId, String dedupeKey) {

        if (dedupeKey != null && notificationRepository.existsByDedupeKey(dedupeKey)) {
            log.debug("Skipping duplicate notification {}", dedupeKey);
            return;
        }

        Notification notification = Notification.builder()
            .title(title)
            .message(message)
            .category(category)
            .channel(channel)
            .recipientId(recipientId)
            .entityType(entityType)
            .entityId(entityId)
            .dedupeKey(dedupeKey)
            .status(NotificationStatus.PENDING)
            .nextAttemptAt(Instant.now())
            .build();

        try {
            notificationRepository.saveAndFlush(notification);
        } catch (DataIntegrityViolationException e) {
            // Lost a race on uq_notification_dedupe_key. The other writer won; nothing to do.
            log.debug("Concurrent insert for notification {}, skipping", dedupeKey);
        }
    }

    @Transactional
    public void sendBulkNotification(List<UUID> recipientIds, String title, String message,
                                      NotificationCategory category, NotificationChannel channel,
                                      String entityType, UUID entityId) {
        for (UUID recipientId : recipientIds) {
            sendNotification(recipientId, title, message, category, channel, entityType, entityId);
        }
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
            .id(n.getId())
            .title(n.getTitle())
            .message(n.getMessage())
            .category(n.getCategory())
            .channel(n.getChannel())
            .read(n.isRead())
            .recipientId(n.getRecipientId())
            .entityType(n.getEntityType())
            .entityId(n.getEntityId())
            .createdAt(n.getCreatedAt())
            .build();
    }
}

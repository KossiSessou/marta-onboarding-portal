package com.marta.onboarding.service;

import com.marta.onboarding.domain.Notification;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.dto.notification.NotificationResponse;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        Notification notification = Notification.builder()
            .title(title)
            .message(message)
            .category(category)
            .channel(channel)
            .recipientId(recipientId)
            .entityType(entityType)
            .entityId(entityId)
            .build();

        notificationRepository.save(notification);

        if (channel == NotificationChannel.EMAIL || channel == NotificationChannel.BOTH) {
            try {
                emailService.sendNotificationEmail(recipientId, title, message);
            } catch (Exception e) {
                log.error("Failed to send notification email: {}", e.getMessage());
            }
        }

        log.info("Notification sent to user {}: {}", recipientId, title);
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

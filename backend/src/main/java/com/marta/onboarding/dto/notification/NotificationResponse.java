package com.marta.onboarding.dto.notification;

import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class NotificationResponse {

    private UUID id;
    private String title;
    private String message;
    private NotificationCategory category;
    private NotificationChannel channel;
    private boolean read;
    private UUID recipientId;
    private String entityType;
    private UUID entityId;
    private Instant createdAt;
}

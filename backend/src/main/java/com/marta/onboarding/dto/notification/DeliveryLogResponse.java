package com.marta.onboarding.dto.notification;

import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.NotificationStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * One row of §4's Admin "notification delivery log".
 *
 * Carries the recipient's address because the point of the log is diagnosing delivery — an entry
 * that hides who it was going to cannot answer why it failed. ADMIN-only for that reason.
 */
@Data
@Builder
public class DeliveryLogResponse {

    private UUID id;
    private String recipientEmail;
    private String recipientName;
    private NotificationCategory category;
    private NotificationChannel channel;
    private NotificationStatus status;
    private String title;
    private int attemptCount;
    private Instant createdAt;
    private Instant sentAt;
    private Instant nextAttemptAt;
    private String lastError;
}

package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Notification;
import com.marta.onboarding.domain.enums.NotificationCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByRecipientIdOrderByCreatedAtDesc(UUID recipientId);

    List<Notification> findByRecipientIdAndReadFalse(UUID recipientId);

    long countByRecipientIdAndReadFalse(UUID recipientId);

    @Query("SELECT n FROM Notification n WHERE n.recipientId = :userId AND n.category = :category")
    List<Notification> findByRecipientIdAndCategory(
        @Param("userId") UUID userId,
        @Param("category") NotificationCategory category
    );

    /** §4 Admin: the notification delivery log, now that status exists (V11). */
    int countByStatus(com.marta.onboarding.domain.enums.NotificationStatus status);

    org.springframework.data.domain.Page<Notification> findByStatusOrderByCreatedAtDesc(
        com.marta.onboarding.domain.enums.NotificationStatus status,
        org.springframework.data.domain.Pageable pageable);

    org.springframework.data.domain.Page<Notification> findAllByOrderByCreatedAtDesc(
        org.springframework.data.domain.Pageable pageable);

    /** Idempotency guard for scheduler sweeps (§6). */
    boolean existsByDedupeKey(String dedupeKey);

    /**
     * Claim a batch of undelivered rows for the sender.
     *
     * SKIP LOCKED so multiple instances can share the queue without double-sending, and
     * without one slow send blocking the rest.
     */
    @Query(value = """
        SELECT * FROM notifications
        WHERE status = 'PENDING'
          AND (next_attempt_at IS NULL OR next_attempt_at <= now())
        ORDER BY created_at
        LIMIT :limit
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<Notification> claimPending(@Param("limit") int limit);
}

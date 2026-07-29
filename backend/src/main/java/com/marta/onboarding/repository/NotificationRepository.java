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
}

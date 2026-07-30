package com.marta.onboarding.repository;

import com.marta.onboarding.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Append-only (V13 triggers reject UPDATE and DELETE), so this exposes reads and inserts only.
 * Do not add delete or save-over-existing helpers here.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByCaseIdOrderByOccurredAtDesc(UUID caseId, Pageable pageable);

    Page<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
        String entityType, UUID entityId, Pageable pageable);

    Page<AuditLog> findAllByOrderByOccurredAtDesc(Pageable pageable);
}

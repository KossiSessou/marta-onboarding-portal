package com.marta.onboarding.repository;

import com.marta.onboarding.domain.DocumentDownload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentDownloadRepository extends JpaRepository<DocumentDownload, UUID> {

    List<DocumentDownload> findByUserId(UUID userId);

    boolean existsByUserIdAndDocumentTemplateId(UUID userId, UUID templateId);
}

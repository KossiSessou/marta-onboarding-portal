package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.enums.CaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CaseRepository extends JpaRepository<Case, UUID> {

    Optional<Case> findByCaseNumber(String caseNumber);

    Page<Case> findByInternIdAndIsTemplateFalse(UUID internId, Pageable pageable);

    Page<Case> findByCohortIdAndIsTemplateFalse(UUID cohortId, Pageable pageable);

    Page<Case> findByIsTemplateTrue(Pageable pageable);

    List<Case> findByStatus(CaseStatus status);

    @Query("SELECT c FROM Case c JOIN c.assignments a WHERE a.user.id = :userId AND a.active = true")
    Page<Case> findAssignedCases(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT c FROM Case c WHERE c.status NOT IN ('COMPLETE', 'WITHDRAWN') AND c.isTemplate = false")
    Page<Case> findOpenCases(Pageable pageable);

    long countByInternIdAndStatus(UUID internId, CaseStatus status);

    long countByStatus(CaseStatus status);
}

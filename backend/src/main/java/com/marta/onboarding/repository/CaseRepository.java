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

    /**
     * Cases this POC supervises.
     *
     * Reads cases.poc_user_id, not case_assignments. Nothing ever created an assignment row —
     * no service built one and no migration seeded one — so this query returned empty for
     * every POC, which is why the whole role appeared inert. §1 Stage 1 records a single
     * "assigned POC", so one FK on the case is the honest model.
     */
    @Query("SELECT c FROM Case c WHERE c.pocUser.id = :userId AND c.isTemplate = false")
    Page<Case> findAssignedCases(@Param("userId") UUID userId, Pageable pageable);

    @Query("SELECT c FROM Case c WHERE c.status NOT IN ('COMPLETE', 'WITHDRAWN') AND c.isTemplate = false")
    Page<Case> findOpenCases(Pageable pageable);

    /**
     * Every real case, terminal ones included.
     *
     * HR's list only ever called findOpenCases, so a completed or withdrawn case became unreachable
     * the moment it closed — nobody could answer "what happened with last summer's cohort?"
     */
    @Query("SELECT c FROM Case c WHERE c.isTemplate = false")
    Page<Case> findAllCases(Pageable pageable);

    @Query("SELECT c FROM Case c WHERE c.status = :status AND c.isTemplate = false")
    Page<Case> findCasesByStatus(@Param("status") CaseStatus status, Pageable pageable);

    /**
     * Next case number, from a sequence (V15).
     *
     * Replaces count()+1, which raced and reused numbers after a deletion. nextval is atomic and
     * monotonic, so two concurrent creations can never collide.
     */
    @Query(value = "SELECT nextval('case_number_seq')", nativeQuery = true)
    long nextCaseSequence();

    /** BR-02: one non-terminal case per intern. Backed by a partial unique index (V8). */
    @Query("""
        SELECT count(c) > 0 FROM Case c
        WHERE c.intern.id = :internId
          AND c.isTemplate = false
          AND c.status NOT IN ('COMPLETE', 'WITHDRAWN')
        """)
    boolean existsActiveCaseForIntern(@Param("internId") UUID internId);

    long countByInternIdAndStatus(UUID internId, CaseStatus status);

    long countByStatus(CaseStatus status);
}

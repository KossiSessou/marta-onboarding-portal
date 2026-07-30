package com.marta.onboarding.repository;

import com.marta.onboarding.domain.OrientationChecklist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrientationChecklistRepository extends JpaRepository<OrientationChecklist, UUID> {

    Optional<OrientationChecklist> findByInternIdAndCohortId(UUID internId, UUID cohortId);

    List<OrientationChecklist> findByCohortId(UUID cohortId);

    Optional<OrientationChecklist> findByCaseEntityId(UUID caseId);

    /**
     * §4's day-of console: every checklist for an upcoming or in-flight onboarding.
     *
     * Replaces listByCohort as the console's data source. The frontend called
     * /api/orientation/cohort/current, and "current" cannot bind to a UUID path variable — so it
     * 500'd on every load and the console silently rendered empty forever.
     */
    @org.springframework.data.jpa.repository.Query("""
        SELECT o FROM OrientationChecklist o
        JOIN FETCH o.intern
        JOIN FETCH o.caseEntity c
        WHERE c.status NOT IN ('COMPLETE', 'WITHDRAWN')
        ORDER BY c.internshipStartDate ASC
        """)
    List<OrientationChecklist> findActive();
}

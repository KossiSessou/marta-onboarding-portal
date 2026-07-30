package com.marta.onboarding.repository;

import com.marta.onboarding.domain.OnboardingDateOption;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OnboardingDateOptionRepository extends JpaRepository<OnboardingDateOption, UUID> {

    /**
     * Lock the option row before counting selections against its capacity.
     *
     * BR-05 is explicit: capacity must be "capacity-checked at write time inside the transaction,
     * not on read — otherwise two interns racing for the last slot both succeed." The previous
     * implementation did exactly the forbidden thing — count, then insert, at READ COMMITTED —
     * under a comment citing BR-05. Serialising on the option row makes check-and-insert atomic.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OnboardingDateOption o WHERE o.id = :id")
    Optional<OnboardingDateOption> findByIdForUpdate(@Param("id") UUID id);

    /**
     * What an intern may actually pick: published, active, and not in the past.
     *
     * The date filter matters — V4 seeded three options in May 2026, so an intern activating
     * later was offered a choice of dates that had already happened.
     */
    @Query("""
        SELECT o FROM OnboardingDateOption o
        WHERE o.isPublished = true AND o.isActive = true AND o.sessionDate >= :today
        ORDER BY o.sessionDate ASC, o.startTime ASC
        """)
    List<OnboardingDateOption> findSelectableOptions(@Param("today") LocalDate today);

    /** HR's management view: everything active, published or not, including past sessions. */
    List<OnboardingDateOption> findByIsActiveTrueOrderBySessionDateAscStartTimeAsc();
}

package com.marta.onboarding.repository;

import com.marta.onboarding.domain.InternPhaseProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InternPhaseProgressRepository extends JpaRepository<InternPhaseProgress, UUID> {

    List<InternPhaseProgress> findByInternIdAndCohortIdOrderByPhaseNumberAsc(UUID internId, UUID cohortId);

    Optional<InternPhaseProgress> findByInternIdAndCohortIdAndPhaseNumber(UUID internId, UUID cohortId, Integer phaseNumber);
}

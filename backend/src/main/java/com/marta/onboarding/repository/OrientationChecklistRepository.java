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
}

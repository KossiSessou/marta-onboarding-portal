package com.marta.onboarding.repository;

import com.marta.onboarding.domain.OnboardingDateSelection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OnboardingDateSelectionRepository extends JpaRepository<OnboardingDateSelection, UUID> {
    Optional<OnboardingDateSelection> findByCaseEntityId(UUID caseId);

    @Query("SELECT COUNT(s) FROM OnboardingDateSelection s WHERE s.option.id = :optionId")
    long countByOptionId(UUID optionId);
}

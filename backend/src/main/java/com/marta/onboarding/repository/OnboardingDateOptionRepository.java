package com.marta.onboarding.repository;

import com.marta.onboarding.domain.OnboardingDateOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OnboardingDateOptionRepository extends JpaRepository<OnboardingDateOption, UUID> {
    List<OnboardingDateOption> findByIsPublishedTrueAndIsActiveTrueOrderBySessionDateAscStartTimeAsc();
    List<OnboardingDateOption> findByIsActiveTrueOrderBySessionDateAscStartTimeAsc();
}

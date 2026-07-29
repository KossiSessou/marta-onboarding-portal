package com.marta.onboarding.repository;

import com.marta.onboarding.domain.OnboardingVideo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OnboardingVideoRepository extends JpaRepository<OnboardingVideo, UUID> {
    List<OnboardingVideo> findByIsActiveTrueOrderBySortOrderAsc();
    Optional<OnboardingVideo> findByCode(String code);
}

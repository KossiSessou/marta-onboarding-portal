package com.marta.onboarding.repository;

import com.marta.onboarding.domain.VideoProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VideoProgressRepository extends JpaRepository<VideoProgress, UUID> {
    List<VideoProgress> findByCaseEntityId(UUID caseId);

    @Query("SELECT COUNT(vp) FROM VideoProgress vp WHERE vp.caseEntity.id = :caseId AND vp.completedAt IS NOT NULL")
    long countCompletedByCaseId(UUID caseId);
}

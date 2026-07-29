package com.marta.onboarding.repository;

import com.marta.onboarding.domain.CaseAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CaseAssignmentRepository extends JpaRepository<CaseAssignment, UUID> {

    @Query("SELECT ca FROM CaseAssignment ca WHERE ca.caseEntity.id = :caseId AND ca.active = true")
    List<CaseAssignment> findByCaseIdAndActiveTrue(@Param("caseId") UUID caseId);

    List<CaseAssignment> findByUserIdAndActiveTrue(UUID userId);

    @Query("SELECT ca FROM CaseAssignment ca WHERE ca.caseEntity.id = :caseId AND ca.active = true")
    List<CaseAssignment> findActiveAssignmentsByCaseId(@Param("caseId") UUID caseId);
}

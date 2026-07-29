package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Reimbursement;
import com.marta.onboarding.domain.enums.ReimbursementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReimbursementRepository extends JpaRepository<Reimbursement, UUID> {

    List<Reimbursement> findByInternId(UUID internId);

    List<Reimbursement> findByStatus(ReimbursementStatus status);

    @Query("SELECT r FROM Reimbursement r WHERE r.caseEntity.id = :caseId")
    List<Reimbursement> findByCaseId(@Param("caseId") UUID caseId);
}

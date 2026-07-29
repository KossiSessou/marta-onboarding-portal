package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Form;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FormRepository extends JpaRepository<Form, UUID> {

    @Query("SELECT f FROM Form f WHERE f.caseEntity.id = :caseId")
    List<Form> findByCaseId(@Param("caseId") UUID caseId);

    @Query("SELECT f FROM Form f WHERE f.caseEntity.id = :caseId AND f.completed = false")
    List<Form> findByCaseIdAndCompletedFalse(@Param("caseId") UUID caseId);
}

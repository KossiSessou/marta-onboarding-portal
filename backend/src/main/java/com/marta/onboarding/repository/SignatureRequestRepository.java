package com.marta.onboarding.repository;

import com.marta.onboarding.domain.SignatureRequest;
import com.marta.onboarding.domain.enums.SignatureType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SignatureRequestRepository extends JpaRepository<SignatureRequest, UUID> {

    @Query("SELECT s FROM SignatureRequest s WHERE s.caseEntity.id = :caseId")
    List<SignatureRequest> findByCaseId(@Param("caseId") UUID caseId);

    @Query("SELECT s FROM SignatureRequest s WHERE s.caseEntity.id = :caseId AND s.signatureType = :type")
    Optional<SignatureRequest> findByCaseIdAndSignatureType(@Param("caseId") UUID caseId, @Param("type") SignatureType type);

    @Query("SELECT COUNT(s) FROM SignatureRequest s WHERE s.caseEntity.id = :caseId")
    long countByCaseId(@Param("caseId") UUID caseId);

    @Query("SELECT COUNT(s) FROM SignatureRequest s WHERE s.caseEntity.id = :caseId AND s.signed = true")
    long countByCaseIdAndSignedTrue(@Param("caseId") UUID caseId);
}

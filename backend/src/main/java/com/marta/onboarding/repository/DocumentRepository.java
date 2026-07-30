package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Document;
import com.marta.onboarding.domain.enums.DocumentStatus;
import com.marta.onboarding.domain.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    @Query("SELECT d FROM Document d WHERE d.caseEntity.id = :caseId")
    List<Document> findByCaseId(@Param("caseId") UUID caseId);

    @Query("SELECT d FROM Document d WHERE d.caseEntity.id = :caseId AND d.required = true")
    List<Document> findByCaseIdAndRequiredTrue(@Param("caseId") UUID caseId);

    List<Document> findByType(DocumentType type);

    @Query("SELECT COUNT(d) FROM Document d WHERE d.caseEntity.id = :caseId")
    long countByCaseId(@Param("caseId") UUID caseId);

    /** §4 HR: the document review queue, cross-case, oldest first. */
    List<Document> findByStatusAndCurrentTrueOrderByCreatedAtAsc(DocumentStatus status);

    /** Live rows only — superseded versions must not be double-counted. */
    @Query("SELECT COUNT(d) FROM Document d WHERE d.caseEntity.id = :caseId AND d.current = true")
    long countCurrentByCaseId(@Param("caseId") UUID caseId);

    @Query("""
        SELECT COUNT(d) FROM Document d
        WHERE d.caseEntity.id = :caseId AND d.current = true AND d.status = :status
        """)
    long countCurrentByCaseIdAndStatus(@Param("caseId") UUID caseId,
                                       @Param("status") DocumentStatus status);

    /**
     * BR-07 counts *approved*, not merely received. The old count was on `received`, which
     * treated an uploaded-but-unreviewed document as done.
     */
    @Query("""
        SELECT COUNT(d) FROM Document d
        WHERE d.caseEntity.id = :caseId AND d.current = true
          AND d.required = true AND d.status = 'APPROVED'
        """)
    long countRequiredApprovedByCaseId(@Param("caseId") UUID caseId);

    @Query("""
        SELECT COUNT(d) FROM Document d
        WHERE d.caseEntity.id = :caseId AND d.current = true AND d.required = true
        """)
    long countRequiredByCaseId(@Param("caseId") UUID caseId);
}

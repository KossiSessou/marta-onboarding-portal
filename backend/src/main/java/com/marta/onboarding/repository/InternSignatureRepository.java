package com.marta.onboarding.repository;

import com.marta.onboarding.domain.InternSignature;
import com.marta.onboarding.domain.enums.SignatureType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InternSignatureRepository extends JpaRepository<InternSignature, UUID> {

    List<InternSignature> findByInternId(UUID internId);

    Optional<InternSignature> findByInternIdAndType(UUID internId, SignatureType type);

    long countByInternId(UUID internId);

    long countByInternIdAndSignedTrue(UUID internId);
}

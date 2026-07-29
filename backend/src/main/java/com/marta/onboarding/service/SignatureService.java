package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.SignatureRequest;
import com.marta.onboarding.domain.enums.SignatureType;
import com.marta.onboarding.dto.signature.SignatureResponse;
import com.marta.onboarding.dto.signature.SignRequest;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.SignatureRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SignatureService {

    private final SignatureRequestRepository signatureRepository;
    private final CaseRepository caseRepository;

    @Transactional(readOnly = true)
    public List<SignatureResponse> listByCase(UUID caseId) {
        return signatureRepository.findByCaseId(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public SignatureResponse getById(UUID id) {
        SignatureRequest sig = signatureRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Signature", "id", id));
        return toResponse(sig);
    }

    @Transactional
    public SignatureResponse sign(UUID id, SignRequest request) {
        SignatureRequest sig = signatureRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Signature", "id", id));

        if (sig.isSigned()) {
            throw new BusinessRuleException("Document already signed");
        }

        sig.setTypedName(request.getTypedName());
        sig.setSigned(true);
        sig.setSignedAt(Instant.now());

        return toResponse(signatureRepository.save(sig));
    }

    @Transactional
    public SignatureResponse create(UUID caseId, SignatureType type, String signerName) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        SignatureRequest sig = SignatureRequest.builder()
            .caseEntity(caseEntity)
            .signatureType(type)
            .signerName(signerName)
            .build();

        return toResponse(signatureRepository.save(sig));
    }

    private SignatureResponse toResponse(SignatureRequest s) {
        return SignatureResponse.builder()
            .id(s.getId())
            .caseId(s.getCaseEntity().getId())
            .signatureType(s.getSignatureType())
            .signerName(s.getSignerName())
            .signed(s.isSigned())
            .signedAt(s.getSignedAt())
            .typedName(s.getTypedName())
            .documentUrl(s.getDocumentUrl())
            .build();
    }
}

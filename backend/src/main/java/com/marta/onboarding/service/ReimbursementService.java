package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.Reimbursement;
import com.marta.onboarding.domain.enums.ReimbursementStatus;
import com.marta.onboarding.dto.reimbursement.CreateReimbursementRequest;
import com.marta.onboarding.dto.reimbursement.ReimbursementResponse;
import com.marta.onboarding.dto.reimbursement.ReviewReimbursementRequest;
import com.marta.onboarding.exception.BusinessRuleException;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.ReimbursementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReimbursementService {

    private final ReimbursementRepository reimbursementRepository;
    private final CaseRepository caseRepository;

    @Transactional(readOnly = true)
    public List<ReimbursementResponse> listByCase(UUID caseId) {
        return reimbursementRepository.findByCaseId(caseId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ReimbursementResponse> listByIntern(UUID internId) {
        return reimbursementRepository.findByInternId(internId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ReimbursementResponse> listPending() {
        return reimbursementRepository.findByStatus(ReimbursementStatus.SUBMITTED).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public ReimbursementResponse create(UUID caseId, UUID internId, CreateReimbursementRequest request) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        Reimbursement reimbursement = Reimbursement.builder()
            .caseEntity(caseEntity)
            .internId(internId)
            .amount(request.getAmount())
            .description(request.getDescription())
            .status(ReimbursementStatus.SUBMITTED)
            .build();

        return toResponse(reimbursementRepository.save(reimbursement));
    }

    @Transactional
    public ReimbursementResponse review(UUID id, ReviewReimbursementRequest request, String reviewedBy) {
        Reimbursement reimbursement = reimbursementRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Reimbursement", "id", id));

        if (reimbursement.getStatus() != ReimbursementStatus.SUBMITTED) {
            throw new BusinessRuleException("Reimbursement has already been reviewed");
        }

        reimbursement.setStatus(request.getStatus());
        reimbursement.setReviewedBy(reviewedBy);
        reimbursement.setReviewedAt(Instant.now());

        return toResponse(reimbursementRepository.save(reimbursement));
    }

    private ReimbursementResponse toResponse(Reimbursement r) {
        return ReimbursementResponse.builder()
            .id(r.getId())
            .caseId(r.getCaseEntity().getId())
            .internId(r.getInternId())
            .status(r.getStatus())
            .amount(r.getAmount())
            .description(r.getDescription())
            .receiptStorageKey(r.getReceiptStorageKey())
            .reviewedBy(r.getReviewedBy())
            .reviewedAt(r.getReviewedAt())
            .createdAt(r.getCreatedAt())
            .build();
    }
}

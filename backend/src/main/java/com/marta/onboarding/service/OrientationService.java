package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.OrientationChecklist;
import com.marta.onboarding.domain.enums.OrientationStatus;
import com.marta.onboarding.dto.orientation.OrientationResponse;
import com.marta.onboarding.dto.orientation.UpdateOrientationRequest;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.OrientationChecklistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrientationService {

    private final OrientationChecklistRepository orientationRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public OrientationResponse getByInternAndCohort(UUID internId, UUID cohortId) {
        OrientationChecklist orientation = orientationRepository.findByInternIdAndCohortId(internId, cohortId)
            .orElseThrow(() -> new ResourceNotFoundException("Orientation", "intern/cohort", internId));
        return toResponse(orientation);
    }

    @Transactional(readOnly = true)
    public List<OrientationResponse> listByCohort(UUID cohortId) {
        return orientationRepository.findByCohortId(cohortId).stream()
            .map(this::toResponse)
            .toList();
    }

    /** §4's day-of console: all checklists on cases that are still in flight. */
    @Transactional(readOnly = true)
    public List<OrientationResponse> listActive() {
        return orientationRepository.findActive().stream()
            .map(this::toResponse)
            .toList();
    }

    /**
     * Create the day-of checklist for a case, once an onboarding date exists.
     *
     * Nothing created these rows before — no service and no migration — so HR's console was
     * permanently empty and BR-08 had nothing to check. Idempotent: called on every date
     * selection, including changes.
     */
    @Transactional
    public void ensureChecklistExists(Case caseEntity, Instant orientationDate) {
        OrientationChecklist checklist = orientationRepository
            .findByCaseEntityId(caseEntity.getId())
            .orElseGet(() -> OrientationChecklist.builder()
                .caseEntity(caseEntity)
                .intern(caseEntity.getIntern())
                .cohort(caseEntity.getCohort())
                .build());

        checklist.setOrientationDate(orientationDate);
        orientationRepository.save(checklist);
    }

    @Transactional
    public OrientationResponse update(UUID id, UpdateOrientationRequest request) {
        OrientationChecklist orientation = orientationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Orientation", "id", id));

        if (request.getPhotoTaken() != null) orientation.setPhotoTaken(request.getPhotoTaken());
        if (request.getBadgeIssued() != null) orientation.setBadgeIssued(request.getBadgeIssued());
        if (request.getLaptopIssued() != null) orientation.setLaptopIssued(request.getLaptopIssued());
        if (request.getCredentialsProvisioned() != null) orientation.setCredentialsProvisioned(request.getCredentialsProvisioned());

        // BR-09: all four recorded means complete. Recomputed in both directions — the previous
        // version only ever moved forward, so un-ticking an item left the checklist claiming
        // COMPLETED with a completedAt while showing three of four boxes.
        boolean allRecorded = orientation.isPhotoTaken() && orientation.isBadgeIssued()
            && orientation.isLaptopIssued() && orientation.isCredentialsProvisioned();
        boolean anyRecorded = orientation.isPhotoTaken() || orientation.isBadgeIssued()
            || orientation.isLaptopIssued() || orientation.isCredentialsProvisioned();

        if (allRecorded) {
            orientation.setStatus(OrientationStatus.COMPLETED);
            if (orientation.getCompletedAt() == null) {
                orientation.setCompletedAt(Instant.now());
            }
        } else {
            orientation.setStatus(anyRecorded
                ? OrientationStatus.IN_PROGRESS
                : OrientationStatus.NOT_STARTED);
            orientation.setCompletedAt(null);
        }

        OrientationChecklist saved = orientationRepository.save(orientation);

        auditService.record("DAY_OF_STEP_RECORDED", "OrientationChecklist", saved.getId(),
            saved.getCaseEntity().getId(),
            "Day-of steps for " + saved.getIntern().getName() + ": "
                + "photo=" + saved.isPhotoTaken() + ", badge=" + saved.isBadgeIssued()
                + ", laptop=" + saved.isLaptopIssued()
                + ", credentials=" + saved.isCredentialsProvisioned());

        return toResponse(saved);
    }

    private OrientationResponse toResponse(OrientationChecklist o) {
        return OrientationResponse.builder()
            .id(o.getId())
            .caseId(o.getCaseEntity().getId())
            .caseNumber(o.getCaseEntity().getCaseNumber())
            .internId(o.getIntern().getId())
            .internName(o.getIntern().getName())
            // Cohort is optional now (§8) — dereferencing it unconditionally would NPE.
            .cohortId(o.getCohort() != null ? o.getCohort().getId() : null)
            .cohortName(o.getCohort() != null ? o.getCohort().getName() : null)
            .status(o.getStatus())
            .orientationDate(o.getOrientationDate())
            .photoTaken(o.isPhotoTaken())
            .badgeIssued(o.isBadgeIssued())
            .laptopIssued(o.isLaptopIssued())
            .credentialsProvisioned(o.isCredentialsProvisioned())
            .completedAt(o.getCompletedAt())
            .build();
    }
}

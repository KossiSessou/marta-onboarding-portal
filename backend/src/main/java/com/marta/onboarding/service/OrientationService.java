package com.marta.onboarding.service;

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

    @Transactional
    public OrientationResponse update(UUID id, UpdateOrientationRequest request) {
        OrientationChecklist orientation = orientationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Orientation", "id", id));

        if (request.getPhotoTaken() != null) orientation.setPhotoTaken(request.getPhotoTaken());
        if (request.getBadgeIssued() != null) orientation.setBadgeIssued(request.getBadgeIssued());
        if (request.getLaptopIssued() != null) orientation.setLaptopIssued(request.getLaptopIssued());
        if (request.getCredentialsProvisioned() != null) orientation.setCredentialsProvisioned(request.getCredentialsProvisioned());

        // Check if all items are completed
        if (orientation.isPhotoTaken() && orientation.isBadgeIssued() &&
            orientation.isLaptopIssued() && orientation.isCredentialsProvisioned()) {
            orientation.setStatus(OrientationStatus.COMPLETED);
            orientation.setCompletedAt(Instant.now());
        } else if (orientation.getStatus() == OrientationStatus.NOT_STARTED) {
            orientation.setStatus(OrientationStatus.IN_PROGRESS);
        }

        return toResponse(orientationRepository.save(orientation));
    }

    private OrientationResponse toResponse(OrientationChecklist o) {
        return OrientationResponse.builder()
            .id(o.getId())
            .internId(o.getIntern().getId())
            .internName(o.getIntern().getName())
            .cohortId(o.getCohort().getId())
            .cohortName(o.getCohort().getName())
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

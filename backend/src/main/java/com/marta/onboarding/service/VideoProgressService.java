package com.marta.onboarding.service;

import com.marta.onboarding.domain.Case;
import com.marta.onboarding.domain.OnboardingVideo;
import com.marta.onboarding.domain.VideoProgress;
import com.marta.onboarding.dto.video.OnboardingVideoResponse;
import com.marta.onboarding.exception.ResourceNotFoundException;
import com.marta.onboarding.repository.CaseRepository;
import com.marta.onboarding.repository.OnboardingVideoRepository;
import com.marta.onboarding.repository.VideoProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoProgressService {

    private final OnboardingVideoRepository videoRepository;
    private final VideoProgressRepository progressRepository;
    private final CaseRepository caseRepository;

    /** List all active videos with the intern's progress for a given case. */
    @Transactional(readOnly = true)
    public List<OnboardingVideoResponse> listWithProgress(UUID caseId) {
        List<OnboardingVideo> videos = videoRepository.findByIsActiveTrueOrderBySortOrderAsc();
        List<VideoProgress> progressList = progressRepository.findByCaseEntityId(caseId);

        // Index progress by video code for O(1) lookup
        var progressByCode = new java.util.HashMap<String, VideoProgress>();
        progressList.forEach(p -> progressByCode.put(p.getVideoCode(), p));

        return videos.stream().map(v -> {
            VideoProgress progress = progressByCode.get(v.getCode());
            return OnboardingVideoResponse.builder()
                .id(v.getId())
                .code(v.getCode())
                .title(v.getTitle())
                .description(v.getDescription())
                .url(v.getUrl())
                .durationSeconds(v.getDurationSeconds())
                .isRequired(v.isRequired())
                .sortOrder(v.getSortOrder())
                .isWatched(progress != null && progress.getCompletedAt() != null)
                .completedAt(progress != null ? progress.getCompletedAt() : null)
                .lastPositionSeconds(progress != null ? progress.getLastPositionSeconds() : 0)
                .build();
        }).toList();
    }

    /** Mark a video as completed (self-attestation per §5.1). */
    @Transactional
    public OnboardingVideoResponse markCompleted(UUID caseId, String videoCode, int lastPosition) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        OnboardingVideo video = videoRepository.findByCode(videoCode)
            .orElseThrow(() -> new ResourceNotFoundException("OnboardingVideo", "code", videoCode));

        VideoProgress progress = progressRepository.findByCaseEntityId(caseId).stream()
            .filter(p -> p.getVideoCode().equals(videoCode))
            .findFirst()
            .orElse(VideoProgress.builder()
                .caseEntity(caseEntity)
                .videoCode(videoCode)
                .build());

        progress.setCompletedAt(Instant.now());
        progress.setWatchedAt(Instant.now());
        progress.setLastPositionSeconds(lastPosition);

        VideoProgress saved = progressRepository.save(progress);

        return OnboardingVideoResponse.builder()
            .id(video.getId())
            .code(video.getCode())
            .title(video.getTitle())
            .description(video.getDescription())
            .url(video.getUrl())
            .durationSeconds(video.getDurationSeconds())
            .isRequired(video.isRequired())
            .sortOrder(video.getSortOrder())
            .isWatched(true)
            .completedAt(saved.getCompletedAt())
            .lastPositionSeconds(saved.getLastPositionSeconds())
            .build();
    }

    /** Update watch position (for progress tracking). */
    @Transactional
    public void updatePosition(UUID caseId, String videoCode, int positionSeconds) {
        Case caseEntity = caseRepository.findById(caseId)
            .orElseThrow(() -> new ResourceNotFoundException("Case", "id", caseId));

        VideoProgress progress = progressRepository.findByCaseEntityId(caseId).stream()
            .filter(p -> p.getVideoCode().equals(videoCode))
            .findFirst()
            .orElse(VideoProgress.builder()
                .caseEntity(caseEntity)
                .videoCode(videoCode)
                .build());

        progress.setLastPositionSeconds(positionSeconds);
        progressRepository.save(progress);
    }

    /**
     * BR-06: every *required* video recorded complete.
     *
     * The previous version compared the required total against the count of ALL completed
     * videos, so with four required and one optional (exactly what V4 seeds) an intern who
     * finished the optional one plus any three required ones passed — and in general the
     * required/optional distinction was not enforced at all.
     */
    @Transactional(readOnly = true)
    public boolean allRequiredCompleted(UUID caseId) {
        Set<String> requiredCodes = videoRepository.findByIsActiveTrueOrderBySortOrderAsc().stream()
            .filter(OnboardingVideo::isRequired)
            .map(OnboardingVideo::getCode)
            .collect(java.util.stream.Collectors.toSet());

        if (requiredCodes.isEmpty()) {
            return true;
        }

        Set<String> completedCodes = progressRepository.findByCaseEntityId(caseId).stream()
            .filter(p -> p.getCompletedAt() != null)
            .map(VideoProgress::getVideoCode)
            .collect(java.util.stream.Collectors.toSet());

        return completedCodes.containsAll(requiredCodes);
    }

    /** Which required videos are still outstanding — feeds the readiness blocker list (BR-07). */
    @Transactional(readOnly = true)
    public List<String> outstandingRequiredTitles(UUID caseId) {
        Set<String> completedCodes = progressRepository.findByCaseEntityId(caseId).stream()
            .filter(p -> p.getCompletedAt() != null)
            .map(VideoProgress::getVideoCode)
            .collect(java.util.stream.Collectors.toSet());

        return videoRepository.findByIsActiveTrueOrderBySortOrderAsc().stream()
            .filter(OnboardingVideo::isRequired)
            .filter(v -> !completedCodes.contains(v.getCode()))
            .map(OnboardingVideo::getTitle)
            .toList();
    }
}

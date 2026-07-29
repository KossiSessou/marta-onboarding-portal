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

    /** Check if all required videos are completed for readiness (BR-06). */
    @Transactional(readOnly = true)
    public boolean allRequiredCompleted(UUID caseId) {
        long requiredCount = videoRepository.findByIsActiveTrueOrderBySortOrderAsc().stream()
            .filter(OnboardingVideo::isRequired)
            .count();
        long completedCount = progressRepository.countCompletedByCaseId(caseId);
        return completedCount >= requiredCount;
    }
}

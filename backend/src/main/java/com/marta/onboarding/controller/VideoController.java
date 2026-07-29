package com.marta.onboarding.controller;

import com.marta.onboarding.dto.video.OnboardingVideoResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.VideoProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
@Tag(name = "Onboarding Videos", description = "Onboarding video tracking and progress")
public class VideoController {

    private final VideoProgressService videoProgressService;
    private final Authorizer authorizer;

    @GetMapping("/cases/{caseId}")
    @Operation(summary = "List onboarding videos with progress for a case")
    public ResponseEntity<List<OnboardingVideoResponse>> listWithProgress(@PathVariable UUID caseId) {
        authorizer.require(Action.WATCH_VIDEO, caseId);
        return ResponseEntity.ok(videoProgressService.listWithProgress(caseId));
    }

    @PostMapping("/cases/{caseId}/{videoCode}/complete")
    @Operation(summary = "Mark a video as completed (intern self-attestation)")
    public ResponseEntity<OnboardingVideoResponse> markCompleted(
            @PathVariable UUID caseId,
            @PathVariable String videoCode,
            @RequestBody(required = false) Map<String, Object> body) {
        authorizer.require(Action.WATCH_VIDEO, caseId);
        int lastPosition = body != null && body.containsKey("lastPositionSeconds")
            ? (int) body.get("lastPositionSeconds") : 0;
        return ResponseEntity.ok(videoProgressService.markCompleted(caseId, videoCode, lastPosition));
    }

    @PatchMapping("/cases/{caseId}/{videoCode}/position")
    @Operation(summary = "Update watch position")
    public ResponseEntity<Void> updatePosition(
            @PathVariable UUID caseId,
            @PathVariable String videoCode,
            @RequestBody Map<String, Integer> body) {
        authorizer.require(Action.WATCH_VIDEO, caseId);
        videoProgressService.updatePosition(caseId, videoCode, body.getOrDefault("positionSeconds", 0));
        return ResponseEntity.noContent().build();
    }
}

package com.marta.onboarding.controller;

import com.marta.onboarding.domain.Notification;
import com.marta.onboarding.domain.enums.NotificationStatus;
import com.marta.onboarding.dto.common.PageResponse;
import com.marta.onboarding.dto.notification.DeliveryLogResponse;
import com.marta.onboarding.policy.Action;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.repository.NotificationRepository;
import com.marta.onboarding.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * §4 Admin: "notification delivery log."
 *
 * Only possible since V11 added status, sent_at, attempt_count and last_error. Before that a failed
 * notification was swallowed with a log line and nobody could tell it had happened.
 *
 * Gated on USER_MANAGE (ADMIN-only) rather than AUDIT_VIEW: rows expose recipient email addresses,
 * which §3.1 places on the PII side of the boundary.
 */
@RestController
@RequestMapping("/api/notifications/delivery-log")
@RequiredArgsConstructor
@Tag(name = "Delivery log", description = "Notification delivery status (Admin)")
public class DeliveryLogController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List notification delivery attempts, newest first")
    public ResponseEntity<PageResponse<DeliveryLogResponse>> list(
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        authorizer.require(Action.USER_MANAGE);

        PageRequest pageRequest = PageRequest.of(page, Math.min(size, 200));
        Page<Notification> result = status == null
            ? notificationRepository.findAllByOrderByCreatedAtDesc(pageRequest)
            : notificationRepository.findByStatusOrderByCreatedAtDesc(status, pageRequest);

        return ResponseEntity.ok(PageResponse.<DeliveryLogResponse>builder()
            .content(result.getContent().stream().map(this::toResponse).toList())
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .first(result.isFirst())
            .last(result.isLast())
            .build());
    }

    private DeliveryLogResponse toResponse(Notification n) {
        var recipient = userRepository.findById(n.getRecipientId());
        return DeliveryLogResponse.builder()
            .id(n.getId())
            .recipientEmail(recipient.map(u -> u.getEmail()).orElse("(deleted user)"))
            .recipientName(recipient.map(u -> u.getName()).orElse(null))
            .category(n.getCategory())
            .channel(n.getChannel())
            .status(n.getStatus())
            .title(n.getTitle())
            .attemptCount(n.getAttemptCount())
            .createdAt(n.getCreatedAt())
            .sentAt(n.getSentAt())
            .nextAttemptAt(n.getNextAttemptAt())
            .lastError(n.getLastError())
            .build();
    }
}

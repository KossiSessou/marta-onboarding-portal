package com.marta.onboarding.controller;

import com.marta.onboarding.dto.notification.NotificationResponse;
import com.marta.onboarding.exception.UnauthorizedException;
import com.marta.onboarding.policy.Authorizer;
import com.marta.onboarding.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification management")
public class NotificationController {

    private final NotificationService notificationService;
    private final Authorizer authorizer;

    @GetMapping
    @Operation(summary = "List notifications for current user")
    public ResponseEntity<List<NotificationResponse>> list() {
        return ResponseEntity.ok(notificationService.listByUser(authorizer.currentUserId()));
    }

    @GetMapping("/unread")
    @Operation(summary = "List unread notifications")
    public ResponseEntity<List<NotificationResponse>> listUnread() {
        return ResponseEntity.ok(notificationService.listUnread(authorizer.currentUserId()));
    }

    @GetMapping("/unread/count")
    @Operation(summary = "Count unread notifications")
    public ResponseEntity<Map<String, Long>> countUnread() {
        return ResponseEntity.ok(Map.of("count", notificationService.countUnread(authorizer.currentUserId())));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable UUID id) {
        if (!authorizer.ownsNotification(authorizer.currentUserId(), id)) {
            throw new UnauthorizedException("Not your notification");
        }
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<Map<String, String>> markAllAsRead() {
        notificationService.markAllAsRead(authorizer.currentUserId());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }
}

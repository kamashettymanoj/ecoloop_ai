package com.ecoloop.controller;

import com.ecoloop.dto.NotificationResponse;
import com.ecoloop.security.CurrentUser;
import com.ecoloop.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    @Operation(summary = "My notifications (paged)")
    @GetMapping
    public Page<NotificationResponse> list(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return notificationService.listForUser(currentUser.id(), page, size);
    }

    @Operation(summary = "Unread notification count")
    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", notificationService.unreadCount(currentUser.id()));
    }

    @Operation(summary = "Mark one notification as read")
    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(currentUser.id(), id);
    }

    @Operation(summary = "Mark all notifications as read")
    @PostMapping("/read-all")
    public Map<String, Long> markAllRead() {
        return Map.of("marked", notificationService.markAllRead(currentUser.id()));
    }
}

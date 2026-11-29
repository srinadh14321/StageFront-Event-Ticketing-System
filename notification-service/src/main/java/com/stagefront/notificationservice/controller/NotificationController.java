package com.stagefront.notificationservice.controller;

import com.stagefront.notificationservice.dto.*;
import com.stagefront.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@Tag(name = "Notifications", description = "Real-time booking & event notification APIs")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    // ─── User endpoints ────────────────────────────────────────────────────────

    @Operation(summary = "Get my notifications", description = "Returns all notifications for the authenticated user")
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getMyNotifications(
            @RequestHeader("X-User-Email") String email) {
        return ResponseEntity.ok(ApiResponse.ok("Notifications retrieved", service.getMyNotifications(email)));
    }

    @Operation(summary = "Get my unread notifications")
    @GetMapping("/my/unread")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getUnread(
            @RequestHeader("X-User-Email") String email) {
        return ResponseEntity.ok(ApiResponse.ok("Unread notifications", service.getUnreadNotifications(email)));
    }

    @Operation(summary = "Get notification by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NotificationResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Notification retrieved", service.getById(id)));
    }

    @Operation(summary = "Mark notification as read")
    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markRead(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email) {
        return ResponseEntity.ok(ApiResponse.ok("Marked as read", service.markAsRead(id, email)));
    }

    @Operation(summary = "Mark all my notifications as read")
    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead(
            @RequestHeader("X-User-Email") String email) {
        int count = service.markAllRead(email);
        return ResponseEntity.ok(ApiResponse.ok(count + " notifications marked as read", null));
    }

    @Operation(summary = "Delete a notification")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role) {
        service.delete(id, email, role);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted", null));
    }

    // ─── Admin / Internal endpoints ────────────────────────────────────────────

    @Operation(summary = "Send notification [ADMIN/INTERNAL]", description = "Send a notification to any user (ADMIN or internal service call)")
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<NotificationResponse>> send(
            @Valid @RequestBody NotificationRequest request,
            @RequestHeader(value = "X-User-Role", defaultValue = "SYSTEM") String role) {
        NotificationResponse response = service.sendNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Notification sent", response));
    }

    @Operation(summary = "List all notifications [ADMIN]")
    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getAll(
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error("ADMIN role required", 403));
        }
        return ResponseEntity.ok(ApiResponse.ok("All notifications", service.getAll()));
    }

    @Operation(summary = "Notification statistics [ADMIN]", description = "Returns count stats by type and read status")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<NotificationStatsResponse>> stats(
            @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error("ADMIN role required", 403));
        }
        return ResponseEntity.ok(ApiResponse.ok("Statistics", service.getStats()));
    }
}

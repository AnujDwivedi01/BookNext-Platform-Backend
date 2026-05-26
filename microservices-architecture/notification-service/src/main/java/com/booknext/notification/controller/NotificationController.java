package com.booknext.notification.controller;

import com.booknext.notification.dto.NotificationDTO;
import com.booknext.notification.service.NotificationService;
import com.booknext.notification.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final JwtUtil             jwtUtil;



    // ── POST /notifications  →  Send in-app notification ─────────────────────
    // Typically called by other services (order-service, wallet-service) or admin
    @PostMapping
    public ResponseEntity<NotificationDTO.NotificationResponse> sendNotification(
            @Valid @RequestBody NotificationDTO.SendNotificationRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(notificationService.sendNotification(request));
    }

    // ── POST /notifications/email  →  Send email alert ────────────────────────
    // Internal — called by other services (no strict role guard, secured by JWT)
    @PostMapping("/email")
    public ResponseEntity<Map<String, String>> sendEmail(
            @Valid @RequestBody NotificationDTO.EmailAlertRequest request) {

        notificationService.sendEmailAlert(
                request.getToEmail(), request.getSubject(), request.getBody());

        return ResponseEntity.ok(Map.of("message", "Email dispatched successfully."));
    }

    // ── GET /notifications/me  →  Current user's notifications ───────────────
    @GetMapping("/me")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getMyNotifications(
            HttpServletRequest httpRequest) {

        Integer userId = extractUserId(httpRequest);
        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    // ── GET /notifications/me/unread-count  →  Unread badge count ─────────────
    @GetMapping("/me/unread-count")
    public ResponseEntity<NotificationDTO.UnreadCountResponse> getUnreadCount(
            HttpServletRequest httpRequest) {

        Integer userId = extractUserId(httpRequest);
        return ResponseEntity.ok(notificationService.getUnreadCount(userId));
    }

    // ── PUT /notifications/{id}/read  →  Mark single notification as read ─────
    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markAsRead(
            @PathVariable Integer id) {

        notificationService.markAsRead(id);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read."));
    }

    // ── PUT /notifications/me/read-all  →  Mark all as read for current user ──
    @PutMapping("/me/read-all")
    public ResponseEntity<Map<String, String>> markAllRead(
            HttpServletRequest httpRequest) {

        Integer userId = extractUserId(httpRequest);
        notificationService.markAllRead(userId);
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read."));
    }

    // ── DELETE /notifications/{id}  →  Delete a notification ─────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteNotification(
            @PathVariable Integer id) {

        notificationService.deleteNotification(id);
        return ResponseEntity.ok(Map.of("message", "Notification deleted successfully."));
    }

    // ── GET /notifications  →  Admin: get all notifications ───────────────────
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getAll() {
        return ResponseEntity.ok(notificationService.getAll());
    }

    // ── GET /notifications/type/{type}  →  Filter by type ─────────────────────
    @GetMapping("/type/{type}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getByType(
            @PathVariable String type) {

        return ResponseEntity.ok(notificationService.getByType(type));
    }

    // ── GET /notifications/user/{userId}  →  Admin: notifications for any user ─
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getByUserId(
            @PathVariable Integer userId) {

        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private Integer extractUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header.");
        }
        return jwtUtil.extractUserId(header.substring(7)).intValue();
    }
}
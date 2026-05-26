package com.booknext.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

public class NotificationDTO {

    // ── Inbound: Send a notification ─────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SendNotificationRequest {

        @NotNull(message = "userId is required")
        private Integer userId;

        @NotBlank(message = "type is required")
        private String type;       // e.g. ORDER_PLACED, PAYMENT_SUCCESS

        @NotBlank(message = "message is required")
        private String message;
    }

    // ── Inbound: Send Email Alert ─────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EmailAlertRequest {

        @NotBlank(message = "toEmail is required")
        private String toEmail;

        @NotBlank(message = "subject is required")
        private String subject;

        @NotBlank(message = "body is required")
        private String body;
    }

    // ── Outbound ─────────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NotificationResponse {

        private Integer       notificationId;
        private Integer       userId;
        private String        type;
        private String        message;
        private boolean       isRead;
        private LocalDateTime createdAt;
    }

    // ── Outbound: Unread count ────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UnreadCountResponse {

        private Integer userId;
        private long    unreadCount;
    }
}
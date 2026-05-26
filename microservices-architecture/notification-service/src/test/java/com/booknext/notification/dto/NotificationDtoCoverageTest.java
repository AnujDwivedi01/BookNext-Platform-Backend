package com.booknext.notification.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotificationDtoCoverageTest {

    @Test
    void builders() {
        NotificationDTO.SendNotificationRequest s = NotificationDTO.SendNotificationRequest.builder()
                .userId(1).type("T").message("m").build();
        NotificationDTO.EmailAlertRequest e = NotificationDTO.EmailAlertRequest.builder()
                .toEmail("a@b.com").subject("s").body("b").build();
        NotificationDTO.NotificationResponse n = NotificationDTO.NotificationResponse.builder()
                .notificationId(1).userId(2).type("T").message("m").isRead(false)
                .createdAt(LocalDateTime.now()).build();
        NotificationDTO.UnreadCountResponse u =
                NotificationDTO.UnreadCountResponse.builder().userId(2).unreadCount(3L).build();
        assertEquals("m", s.getMessage());
        assertEquals("s", e.getSubject());
        assertEquals(2, n.getUserId());
        assertEquals(3L, u.getUnreadCount());
    }
}

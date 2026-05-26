package com.booknext.notification.controller;

import com.booknext.notification.dto.NotificationDTO;
import com.booknext.notification.service.NotificationService;
import com.booknext.notification.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private NotificationController notificationController;

    @Test
    void sendNotification() {
        NotificationDTO.SendNotificationRequest req = NotificationDTO.SendNotificationRequest.builder()
                .userId(1).type("T").message("m").build();
        NotificationDTO.NotificationResponse resp = NotificationDTO.NotificationResponse.builder()
                .notificationId(9).build();
        when(notificationService.sendNotification(req)).thenReturn(resp);
        var out = notificationController.sendNotification(req);
        assertEquals(201, out.getStatusCode().value());
        assertEquals(9, out.getBody().getNotificationId());
    }

    @Test
    void sendEmail() {
        NotificationDTO.EmailAlertRequest req = NotificationDTO.EmailAlertRequest.builder()
                .toEmail("a@b.com").subject("s").body("b").build();
        assertEquals(200, notificationController.sendEmail(req).getStatusCode().value());
        verify(notificationService).sendEmailAlert("a@b.com", "s", "b");
    }

    @Test
    void getMyNotifications() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(5L);
        when(notificationService.getByUser(5)).thenReturn(List.of());
        assertEquals(0, notificationController.getMyNotifications(httpRequest).getBody().size());
    }

    @Test
    void getUnreadCount() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(5L);
        NotificationDTO.UnreadCountResponse u =
                NotificationDTO.UnreadCountResponse.builder().userId(5).unreadCount(2L).build();
        when(notificationService.getUnreadCount(5)).thenReturn(u);
        assertEquals(2L, notificationController.getUnreadCount(httpRequest).getBody().getUnreadCount());
    }

    @Test
    void markAsRead() {
        assertEquals(200, notificationController.markAsRead(1).getStatusCode().value());
        verify(notificationService).markAsRead(1);
    }

    @Test
    void markAllRead() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(3L);
        assertEquals(200, notificationController.markAllRead(httpRequest).getStatusCode().value());
        verify(notificationService).markAllRead(3);
    }

    @Test
    void deleteNotification() {
        assertEquals(200, notificationController.deleteNotification(1).getStatusCode().value());
        verify(notificationService).deleteNotification(1);
    }

    @Test
    void getAll() {
        when(notificationService.getAll()).thenReturn(List.of());
        assertEquals(0, notificationController.getAll().getBody().size());
    }

    @Test
    void getByType() {
        when(notificationService.getByType("ORDER")).thenReturn(List.of());
        assertEquals(0, notificationController.getByType("ORDER").getBody().size());
    }

    @Test
    void getByUserIdAdmin() {
        when(notificationService.getByUser(7)).thenReturn(List.of());
        assertEquals(0, notificationController.getByUserId(7).getBody().size());
    }
}

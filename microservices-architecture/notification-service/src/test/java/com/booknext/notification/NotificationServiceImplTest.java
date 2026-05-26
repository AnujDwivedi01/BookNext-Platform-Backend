package com.booknext.notification;

import com.booknext.notification.dto.NotificationDTO;
import com.booknext.notification.entity.Notification;
import com.booknext.notification.exception.ResourceNotFoundException;
import com.booknext.notification.repository.NotificationRepository;
import com.booknext.notification.service.impl.NotificationServiceImpl;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationServiceImpl - Unit Tests")
class NotificationServiceImplTest {

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private JavaMailSender mailSender;

    private Notification sampleNotification(Integer id, Integer userId, String type, boolean isRead) {
        return Notification.builder()
                .notificationId(id)
                .userId(userId)
                .type(type)
                .message("Test Message")
                .isRead(isRead)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ── Send Notification ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("sendNotification()")
    class SendNotificationTests {

        @Test
        @DisplayName("Success - saves and returns notification response")
        void sendNotification_success() {
            NotificationDTO.SendNotificationRequest req = NotificationDTO.SendNotificationRequest.builder()
                    .userId(1)
                    .type("ORDER")
                    .message("Order placed")
                    .build();

            Notification saved = sampleNotification(10, 1, "ORDER", false);
            saved.setMessage("Order placed");

            when(notificationRepository.save(any(Notification.class))).thenReturn(saved);

            NotificationDTO.NotificationResponse result = notificationService.sendNotification(req);

            assertNotNull(result);
            assertEquals(10, result.getNotificationId());
            assertEquals("Order placed", result.getMessage());
            verify(notificationRepository).save(any(Notification.class));
        }
    }

    // ── Mark As Read ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("markAsRead()")
    class MarkAsReadTests {

        @Test
        @DisplayName("Success - marks notification as read when it exists")
        void markAsRead_success() {
            when(notificationRepository.existsById(1)).thenReturn(true);
            doNothing().when(notificationRepository).markAsReadById(1);

            assertDoesNotThrow(() -> notificationService.markAsRead(1));

            verify(notificationRepository).markAsReadById(1);
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when id not found")
        void markAsRead_notFound() {
            when(notificationRepository.existsById(99)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class, () -> notificationService.markAsRead(99));
            verify(notificationRepository, never()).markAsReadById(any());
        }
    }

    // ── Mark All Read ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("markAllRead()")
    class MarkAllReadTests {

        @Test
        @DisplayName("Success - marks all notifications read for user")
        void markAllRead_success() {
            doNothing().when(notificationRepository).markAllReadByUserId(1);

            assertDoesNotThrow(() -> notificationService.markAllRead(1));

            verify(notificationRepository).markAllReadByUserId(1);
        }
    }

    // ── Get By User ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByUser()")
    class GetByUserTests {

        @Test
        @DisplayName("Success - returns list of notifications for user")
        void getByUser_success() {
            Notification n1 = sampleNotification(1, 1, "ORDER", false);
            Notification n2 = sampleNotification(2, 1, "PROMO", true);

            when(notificationRepository.findByUserIdOrderByCreatedAtDesc(1))
                    .thenReturn(List.of(n1, n2));

            List<NotificationDTO.NotificationResponse> result = notificationService.getByUser(1);

            assertEquals(2, result.size());
            assertEquals(1, result.get(0).getNotificationId());
            assertEquals(2, result.get(1).getNotificationId());
        }
    }

    // ── Unread Count ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getUnreadCount()")
    class GetUnreadCountTests {

        @Test
        @DisplayName("Success - returns correct unread count")
        void getUnreadCount_success() {
            when(notificationRepository.countByUserIdAndIsRead(1, false)).thenReturn(5L);

            NotificationDTO.UnreadCountResponse result = notificationService.getUnreadCount(1);

            assertEquals(1, result.getUserId());
            assertEquals(5, result.getUnreadCount());
        }
    }

    // ── Delete Notification ───────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteNotification()")
    class DeleteNotificationTests {

        @Test
        @DisplayName("Success - deletes notification when it exists")
        void deleteNotification_success() {
            when(notificationRepository.existsById(1)).thenReturn(true);
            doNothing().when(notificationRepository).deleteByNotificationId(1);

            assertDoesNotThrow(() -> notificationService.deleteNotification(1));

            verify(notificationRepository).deleteByNotificationId(1);
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when id not found")
        void deleteNotification_notFound() {
            when(notificationRepository.existsById(99)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class, () -> notificationService.deleteNotification(99));
            verify(notificationRepository, never()).deleteByNotificationId(any());
        }
    }

    // ── Send Email Alert ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("sendEmailAlert()")
    class SendEmailAlertTests {

        @Test
        @DisplayName("Success - sends email using JavaMailSender")
        void sendEmailAlert_success() {
            doNothing().when(mailSender).send(any(SimpleMailMessage.class));

            notificationService.sendEmailAlert("test@example.com", "Subject", "Body");

            verify(mailSender).send(any(SimpleMailMessage.class));
        }

        @Test
        @DisplayName("Success - handles exception internally without throwing")
        void sendEmailAlert_handlesException() {
            doThrow(new RuntimeException("SMTP Error")).when(mailSender).send(any(SimpleMailMessage.class));

            // Should not throw exception
            assertDoesNotThrow(() -> 
                notificationService.sendEmailAlert("test@example.com", "Subject", "Body")
            );

            verify(mailSender).send(any(SimpleMailMessage.class));
        }
    }

    // ── Get All ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAll()")
    class GetAllTests {

        @Test
        @DisplayName("Success - returns all notifications")
        void getAll_success() {
            when(notificationRepository.findAll()).thenReturn(List.of(
                    sampleNotification(1, 1, "A", false),
                    sampleNotification(2, 2, "B", true)
            ));

            List<NotificationDTO.NotificationResponse> result = notificationService.getAll();

            assertEquals(2, result.size());
        }
    }

    // ── Get By Type ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByType()")
    class GetByTypeTests {

        @Test
        @DisplayName("Success - returns notifications of specific type")
        void getByType_success() {
            when(notificationRepository.findByTypeOrderByCreatedAtDesc("ORDER"))
                    .thenReturn(List.of(sampleNotification(1, 1, "ORDER", false)));

            List<NotificationDTO.NotificationResponse> result = notificationService.getByType("ORDER");

            assertEquals(1, result.size());
            assertEquals("ORDER", result.get(0).getType());
        }
    }
}

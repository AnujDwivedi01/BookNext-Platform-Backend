package com.booknext.notification.service.impl;

import com.booknext.notification.dto.NotificationDTO;
import com.booknext.notification.entity.Notification;
import com.booknext.notification.exception.ResourceNotFoundException;
import com.booknext.notification.repository.NotificationRepository;
import com.booknext.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender          mailSender;

    // ── Send In-App Notification ──────────────────────────────────────────────

    @Override
    public NotificationDTO.NotificationResponse sendNotification(
            NotificationDTO.SendNotificationRequest request) {

        Notification notification = Notification.builder()
                .userId(request.getUserId())
                .type(request.getType())
                .message(request.getMessage())
                .build();

        return toResponse(notificationRepository.save(notification));
    }

    // ── Mark Single As Read ───────────────────────────────────────────────────

    @Override
    @Transactional
    public void markAsRead(Integer notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException(
                    "Notification not found with id: " + notificationId);
        }
        notificationRepository.markAsReadById(notificationId);
    }

    // ── Mark All As Read ──────────────────────────────────────────────────────

    @Override
    @Transactional
    public void markAllRead(Integer userId) {
        notificationRepository.markAllReadByUserId(userId);
    }

    // ── Get By User ───────────────────────────────────────────────────────────

    @Override
    public List<NotificationDTO.NotificationResponse> getByUser(Integer userId) {
        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Unread Count ──────────────────────────────────────────────────────────

    @Override
    public NotificationDTO.UnreadCountResponse getUnreadCount(Integer userId) {
        long count = notificationRepository.countByUserIdAndIsRead(userId, false);
        return NotificationDTO.UnreadCountResponse.builder()
                .userId(userId)
                .unreadCount(count)
                .build();
    }

    // ── Delete Notification ───────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteNotification(Integer notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new ResourceNotFoundException(
                    "Notification not found with id: " + notificationId);
        }
        notificationRepository.deleteByNotificationId(notificationId);
    }

    // ── Send Email Alert ──────────────────────────────────────────────────────

    @Override
    public void sendEmailAlert(String toEmail, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Email sent to {} | subject: {}", toEmail, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
            // Do NOT rethrow — email failure must not break the main flow
        }
    }

    // ── Get All (Admin) ───────────────────────────────────────────────────────

    @Override
    public List<NotificationDTO.NotificationResponse> getAll() {
        return notificationRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Get By Type ───────────────────────────────────────────────────────────

    @Override
    public List<NotificationDTO.NotificationResponse> getByType(String type) {
        return notificationRepository
                .findByTypeOrderByCreatedAtDesc(type)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private NotificationDTO.NotificationResponse toResponse(Notification n) {
        return NotificationDTO.NotificationResponse.builder()
                .notificationId(n.getNotificationId())
                .userId(n.getUserId())
                .type(n.getType())
                .message(n.getMessage())
                .isRead(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
package com.booknext.notification.service;

import com.booknext.notification.dto.NotificationDTO;

import java.util.List;

public interface NotificationService {

    /** Persist and dispatch an in-app notification */
    NotificationDTO.NotificationResponse sendNotification(NotificationDTO.SendNotificationRequest request);

    /** Mark a single notification as read */
    void markAsRead(Integer notificationId);

    /** Mark all notifications for a user as read */
    void markAllRead(Integer userId);

    /** Get all notifications for a user (newest first) */
    List<NotificationDTO.NotificationResponse> getByUser(Integer userId);

    /** Get unread count for a user (badge number) */
    NotificationDTO.UnreadCountResponse getUnreadCount(Integer userId);

    /** Delete a notification by id */
    void deleteNotification(Integer notificationId);

    /** Send an email alert (can be called from other services or internally) */
    void sendEmailAlert(String toEmail, String subject, String body);

    /** Admin: get all notifications */
    List<NotificationDTO.NotificationResponse> getAll();

    /** Get notifications filtered by type */
    List<NotificationDTO.NotificationResponse> getByType(String type);
}
package com.booknext.notification.repository;

import com.booknext.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    /** All notifications for a user, newest first */
    List<Notification> findByUserIdOrderByCreatedAtDesc(Integer userId);

    /** Unread or read notifications for a user */
    List<Notification> findByUserIdAndIsReadOrderByCreatedAtDesc(Integer userId, boolean isRead);

    /** Unread badge count for a user */
    long countByUserIdAndIsRead(Integer userId, boolean isRead);

    /** All notifications of a given type (e.g. for admin) */
    List<Notification> findByTypeOrderByCreatedAtDesc(String type);

    /** Mark a single notification as read */
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.notificationId = :id")
    void markAsReadById(@Param("id") Integer id);

    /** Mark all notifications for a user as read */
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.userId = :userId")
    void markAllReadByUserId(@Param("userId") Integer userId);

    void deleteByNotificationId(Integer notificationId);
}
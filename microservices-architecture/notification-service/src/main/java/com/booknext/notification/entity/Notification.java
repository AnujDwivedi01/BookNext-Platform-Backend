package com.booknext.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer notificationId;

    /** The user this notification belongs to */
    @Column(nullable = false)
    private Integer userId;

    /**
     * Notification type — e.g.
     * ORDER_PLACED, ORDER_CONFIRMED, ORDER_DISPATCHED,
     * ORDER_DELIVERED, ORDER_CANCELLED,
     * PAYMENT_SUCCESS, PAYMENT_FAILED,
     * LOW_STOCK (admin), NEW_ORDER (admin), GENERAL
     */
    @Column(nullable = false, length = 50)
    private String type;

    @Column(nullable = false, length = 500)
    private String message;

    /** false = unread, true = read */
    @Column(nullable = false)
    private boolean isRead;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.isRead    = false;
    }
}
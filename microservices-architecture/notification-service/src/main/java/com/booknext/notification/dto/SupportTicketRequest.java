package com.booknext.notification.dto;

import lombok.Data;

@Data
public class SupportTicketRequest {
    private Long userId;
    private String userName;
    private String userEmail;
    private String message;
}

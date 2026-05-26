package com.booknext.auth.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO received from order-service at POST /auth/internal/send-order-email.
 *
 * ✅ FIX: @JsonFormat on orderDate so Jackson correctly deserializes
 * LocalDateTime sent by order-service over HTTP.
 * Without this, the JSON string "2025-05-02T14:30:00" fails to map
 * to LocalDateTime and throws a 400/500 before the email is ever sent.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderEmailRequest {

    private Long   orderId;
    private String fullName;
    private String mobileNumber;
    private String flatNumber;
    private String city;
    private String pincode;
    private String state;
    private String modeOfPayment;
    private Double totalAmount;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime orderDate;

    private String userEmail;          // recipient address
    private List<OrderItemInfo> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemInfo {
        private Long    bookId;
        private String  bookTitle;
        private String  bookAuthor;
        private Double  price;
        private Integer quantity;
        private Double  subtotal;
    }
}
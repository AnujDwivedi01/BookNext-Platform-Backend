package com.booknext.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Sent by order-service → auth-service /auth/internal/send-order-email.
 *
 * ✅ @JsonFormat ensures LocalDateTime serializes as "yyyy-MM-dd'T'HH:mm:ss"
 * so auth-service can deserialize it correctly.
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

    private String userEmail;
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
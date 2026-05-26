package com.booknext.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

public class OrderDTO {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PlaceOrderRequest {

        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Mobile number is required")
        private String mobileNumber;

        @NotBlank(message = "Flat/House number is required")
        private String flatNumber;

        @NotBlank(message = "City is required")
        private String city;

        @NotBlank(message = "Pincode is required")
        private String pincode;

        @NotBlank(message = "State is required")
        private String state;

        @NotBlank(message = "Mode of payment is required")
        private String modeOfPayment;

        // userEmail is populated by the frontend (from AuthContext user.email)
        // and used by order-service to fire the confirmation email.
        // Optional — if absent, email is skipped silently (non-blocking).
        private String userEmail;

        @NotNull
        @Size(min = 1, message = "Order must have at least one item")
        @Valid
        private List<OrderItemRequest> items;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemRequest {

        @NotNull(message = "Book ID is required")
        private Long bookId;

        @NotBlank(message = "Book title is required")
        private String bookTitle;

        @NotBlank(message = "Book author is required")
        private String bookAuthor;

        @NotNull(message = "Price is required")
        @Min(value = 0, message = "Price must be >= 0")
        private Double price;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateStatusRequest {
        @NotBlank(message = "Status is required")
        private String status;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemResponse {
        private Long    itemId;
        private Long    bookId;
        private String  bookTitle;
        private String  bookAuthor;
        private Double  price;
        private Integer quantity;
        private Double  subtotal;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderResponse {
        private Long           orderId;
        private Long           userId;
        private String         fullName;
        private String         mobileNumber;
        private String         flatNumber;
        private String         city;
        private String         pincode;
        private String         state;
        private String         modeOfPayment;
        private String         orderStatus;
        private Double         totalAmount;
        private LocalDateTime  orderDate;
        private List<OrderItemResponse> items;
    }
}
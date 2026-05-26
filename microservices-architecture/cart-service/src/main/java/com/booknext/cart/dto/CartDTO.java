package com.booknext.cart.dto;

import lombok.*;

// ─── Request: Add item to cart ───────────────────────────────────────────────
// Frontend sends this when user clicks "Add to Cart"
// bookId comes from book-service; price/title are sent from frontend (already fetched)
// This avoids cart-service calling book-service synchronously on every add

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CartDTO {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AddItemRequest {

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

    // ─── Request: Update quantity ─────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateQuantityRequest {

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;
    }

    // ─── Response: CartItem detail ────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartItemResponse {
        private Long itemId;
        private Long bookId;
        private String bookTitle;
        private String bookAuthor;
        private Double price;
        private Integer quantity;
        private Double subtotal;   // price * quantity
    }

    // ─── Response: Full Cart ──────────────────────────────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CartResponse {
        private Long cartId;
        private Long userId;
        private java.util.List<CartItemResponse> items;
        private Double totalPrice;
        private Integer totalItems;
    }
}
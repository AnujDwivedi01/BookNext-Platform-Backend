package com.booknext.wishlist.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

public class WishlistDTO {

    // ── Inbound: Add a book to wishlist ───────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AddBookRequest {

        @NotNull(message = "bookId is required")
        private Integer bookId;

        @NotNull(message = "bookTitle is required")
        private String bookTitle;

        @NotNull(message = "bookPrice is required")
        @Positive(message = "bookPrice must be positive")
        private Double bookPrice;

        private String coverImageUrl;

        private String author;
    }

    // ── Inbound: Move item to cart ────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MoveToCartRequest {

        @NotNull(message = "bookId is required")
        private Integer bookId;

        /** Quantity to add to cart; defaults to 1 */
        @Builder.Default
        private Integer quantity = 1;
    }

    // ── Outbound: Single WishlistItem ─────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WishlistItemResponse {
        private Integer itemId;
        private Integer bookId;
        private String  bookTitle;
        private Double  bookPrice;
        private String  coverImageUrl;
        private String  author;
    }

    // ── Outbound: Full Wishlist ────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WishlistResponse {
        private Integer                   wishlistId;
        private Integer                   userId;
        private LocalDate                 createdAt;
        private int                       totalItems;
        private List<WishlistItemResponse> items;
    }

    // ── Outbound: Move-to-cart result ─────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MoveToCartResponse {
        private String  message;
        private Integer bookId;
        private String  bookTitle;
    }
}
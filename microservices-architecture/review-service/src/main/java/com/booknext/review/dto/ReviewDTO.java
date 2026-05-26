package com.booknext.review.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

public class ReviewDTO {

    // ── Inbound ──────────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AddReviewRequest {

        @NotNull(message = "bookId is required")
        private Integer bookId;

        @NotNull(message = "rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        private Integer rating;

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        private String comment;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateReviewRequest {

        @NotNull(message = "rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating must be at most 5")
        private Integer rating;

        @Size(max = 1000, message = "Comment must not exceed 1000 characters")
        private String comment;
    }

    // ── Outbound ─────────────────────────────────────────────────────────────

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReviewResponse {

        private Integer reviewId;
        private Integer bookId;
        private Integer userId;
        private Integer rating;
        private String  comment;
        private LocalDate reviewDate;
        private boolean verified;
    }
}
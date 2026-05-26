package com.booknext.review.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReviewDtoCoverageTest {

    @Test
    void builders() {
        ReviewDTO.AddReviewRequest a = ReviewDTO.AddReviewRequest.builder()
                .bookId(1).rating(5).comment("c").build();
        ReviewDTO.UpdateReviewRequest u = ReviewDTO.UpdateReviewRequest.builder()
                .rating(4).comment("d").build();
        ReviewDTO.ReviewResponse r = ReviewDTO.ReviewResponse.builder()
                .reviewId(1).bookId(2).userId(3).rating(5).comment("x")
                .reviewDate(LocalDate.now()).verified(true).build();
        assertEquals(5, a.getRating());
        assertEquals(4, u.getRating());
        assertEquals(3, r.getUserId());
    }
}

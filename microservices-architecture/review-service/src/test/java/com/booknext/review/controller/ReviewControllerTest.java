package com.booknext.review.controller;

import com.booknext.review.dto.ReviewDTO;
import com.booknext.review.exception.ResourceNotFoundException;
import com.booknext.review.service.ReviewService;
import com.booknext.review.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewControllerTest {

    @Mock
    private ReviewService reviewService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private ReviewController reviewController;

    @Test
    void addReview() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(5L);
        when(jwtUtil.extractVerified("t")).thenReturn(true);
        ReviewDTO.AddReviewRequest req = ReviewDTO.AddReviewRequest.builder()
                .bookId(1).rating(5).comment("c").build();
        ReviewDTO.ReviewResponse resp = ReviewDTO.ReviewResponse.builder()
                .reviewId(1).verified(true).build();
        when(reviewService.addReview(req, 5, true)).thenReturn(resp);
        assertEquals(201, reviewController.addReview(req, httpRequest).getStatusCode().value());
    }

    @Test
    void getByBook() {
        when(reviewService.getByBook(1)).thenReturn(List.of());
        assertTrueEmpty(reviewController.getByBook(1).getBody());
    }

    private void assertTrueEmpty(List<?> list) {
        org.junit.jupiter.api.Assertions.assertTrue(list.isEmpty());
    }

    @Test
    void getByUser() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(3L);
        when(reviewService.getByUser(3)).thenReturn(List.of());
        assertTrueEmpty(reviewController.getByUser(httpRequest).getBody());
    }

    @Test
    void getAllReviews() {
        when(reviewService.getAllReviews()).thenReturn(List.of());
        assertTrueEmpty(reviewController.getAllReviews().getBody());
    }

    @Test
    void getReviewById_found() {
        ReviewDTO.ReviewResponse r = ReviewDTO.ReviewResponse.builder().reviewId(1).build();
        when(reviewService.getReviewById(1)).thenReturn(Optional.of(r));
        assertEquals(1, reviewController.getReviewById(1).getBody().getReviewId());
    }

    @Test
    void getReviewById_missing() {
        when(reviewService.getReviewById(9)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> reviewController.getReviewById(9));
    }

    @Test
    void getAvgRating() {
        List<ReviewDTO.ReviewResponse> two = List.of(
                ReviewDTO.ReviewResponse.builder().rating(4).build(),
                ReviewDTO.ReviewResponse.builder().rating(2).build());
        when(reviewService.getAvgRating(1)).thenReturn(3.0);
        when(reviewService.getByBook(1)).thenReturn(two);
        var body = reviewController.getAvgRating(1).getBody();
        assertEquals(3.0, body.get("avgRating"));
        assertEquals(2, ((Number) body.get("totalReviews")).intValue());
    }

    @Test
    void updateReview() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        ReviewDTO.UpdateReviewRequest u = ReviewDTO.UpdateReviewRequest.builder().rating(3).comment("x").build();
        ReviewDTO.ReviewResponse out = ReviewDTO.ReviewResponse.builder().reviewId(9).build();
        when(reviewService.updateReview(eq(9), eq(u), eq(1))).thenReturn(out);
        assertEquals(9, reviewController.updateReview(9, u, httpRequest).getBody().getReviewId());
    }

    @Test
    void deleteReview() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        assertEquals(HttpStatus.OK, reviewController.deleteReview(9, httpRequest).getStatusCode());
        verify(reviewService).deleteReview(9, 1);
    }

    @Test
    void adminDeleteReview() {
        ReviewDTO.ReviewResponse r = ReviewDTO.ReviewResponse.builder().reviewId(9).userId(2).build();
        when(reviewService.getReviewById(9)).thenReturn(Optional.of(r));
        reviewController.adminDeleteReview(9);
        verify(reviewService).deleteReview(9, 2);
    }

    @Test
    void adminDeleteReview_missing() {
        when(reviewService.getReviewById(9)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> reviewController.adminDeleteReview(9));
    }
}

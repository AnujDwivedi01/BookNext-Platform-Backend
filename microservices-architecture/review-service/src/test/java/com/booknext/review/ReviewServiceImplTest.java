package com.booknext.review;

import com.booknext.review.dto.ReviewDTO;
import com.booknext.review.entity.Review;
import com.booknext.review.exception.ResourceNotFoundException;
import com.booknext.review.repository.ReviewRepository;
import com.booknext.review.service.impl.ReviewServiceImpl;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewServiceImpl - Unit Tests")
class ReviewServiceImplTest {

    @InjectMocks
    private ReviewServiceImpl reviewService;

    @Mock
    private ReviewRepository reviewRepository;

    private Review sampleReview(Integer id, Integer bookId, Integer userId) {
        return Review.builder()
                .reviewId(id)
                .bookId(bookId)
                .userId(userId)
                .rating(5)
                .comment("Excellent book!")
                .reviewDate(LocalDate.now())
                .verified(true)
                .build();
    }

    // ── Add Review ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("addReview()")
    class AddReviewTests {

        @Test
        @DisplayName("Success - adds new review for user")
        void addReview_success() {
            ReviewDTO.AddReviewRequest req = ReviewDTO.AddReviewRequest.builder()
                    .bookId(101)
                    .rating(5)
                    .comment("Great!")
                    .build();

            when(reviewRepository.findByBookIdAndUserId(101, 1)).thenReturn(Optional.empty());
            when(reviewRepository.save(any(Review.class))).thenAnswer(i -> {
                Review r = (Review) i.getArguments()[0];
                r.setReviewId(10);
                return r;
            });

            ReviewDTO.ReviewResponse result = reviewService.addReview(req, 1, true);

            assertNotNull(result);
            assertEquals(10, result.getReviewId());
            assertEquals(101, result.getBookId());
            verify(reviewRepository).save(any(Review.class));
        }

        @Test
        @DisplayName("Fail - throws exception if user already reviewed the book")
        void addReview_alreadyReviewed() {
            ReviewDTO.AddReviewRequest req = ReviewDTO.AddReviewRequest.builder()
                    .bookId(101)
                    .build();

            when(reviewRepository.findByBookIdAndUserId(101, 1))
                    .thenReturn(Optional.of(sampleReview(10, 101, 1)));

            assertThrows(RuntimeException.class, () -> reviewService.addReview(req, 1, true));
            verify(reviewRepository, never()).save(any());
        }
    }

    // ── Get by Book ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByBook()")
    class GetByBookTests {

        @Test
        @DisplayName("Success - returns all reviews for a book")
        void getByBook_success() {
            when(reviewRepository.findByBookId(101)).thenReturn(List.of(
                    sampleReview(1, 101, 1),
                    sampleReview(2, 101, 2)
            ));

            List<ReviewDTO.ReviewResponse> result = reviewService.getByBook(101);

            assertEquals(2, result.size());
        }
    }

    // ── Get by User ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getByUser()")
    class GetByUserTests {

        @Test
        @DisplayName("Success - returns all reviews by a user")
        void getByUser_success() {
            when(reviewRepository.findByUserId(1)).thenReturn(List.of(
                    sampleReview(1, 101, 1),
                    sampleReview(2, 202, 1)
            ));

            List<ReviewDTO.ReviewResponse> result = reviewService.getByUser(1);

            assertEquals(2, result.size());
        }
    }

    // ── Update Review ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateReview()")
    class UpdateReviewTests {

        @Test
        @DisplayName("Success - updates rating and comment")
        void updateReview_success() {
            Review review = sampleReview(10, 101, 1);
            ReviewDTO.UpdateReviewRequest req = ReviewDTO.UpdateReviewRequest.builder()
                    .rating(4)
                    .comment("Updated comment")
                    .build();

            when(reviewRepository.findById(10)).thenReturn(Optional.of(review));
            when(reviewRepository.save(any(Review.class))).thenAnswer(i -> i.getArguments()[0]);

            ReviewDTO.ReviewResponse result = reviewService.updateReview(10, req, 1);

            assertEquals(4, result.getRating());
            assertEquals("Updated comment", result.getComment());
        }

        @Test
        @DisplayName("Fail - cannot update other user's review")
        void updateReview_unauthorized() {
            Review review = sampleReview(10, 101, 1);
            ReviewDTO.UpdateReviewRequest req = ReviewDTO.UpdateReviewRequest.builder().build();

            when(reviewRepository.findById(10)).thenReturn(Optional.of(review));

            assertThrows(RuntimeException.class, () -> reviewService.updateReview(10, req, 2));
        }
    }

    // ── Delete Review ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteReview()")
    class DeleteReviewTests {

        @Test
        @DisplayName("Success - owner can delete review")
        void deleteReview_success() {
            Review review = sampleReview(10, 101, 1);
            when(reviewRepository.findById(10)).thenReturn(Optional.of(review));
            doNothing().when(reviewRepository).deleteByReviewId(10);

            assertDoesNotThrow(() -> reviewService.deleteReview(10, 1));

            verify(reviewRepository).deleteByReviewId(10);
        }

        @Test
        @DisplayName("Fail - non-owner cannot delete review")
        void deleteReview_unauthorized() {
            Review review = sampleReview(10, 101, 1);
            when(reviewRepository.findById(10)).thenReturn(Optional.of(review));

            assertThrows(RuntimeException.class, () -> reviewService.deleteReview(10, 2));
        }
    }

    // ── Average Rating ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAvgRating()")
    class GetAvgRatingTests {

        @Test
        @DisplayName("Success - calculates average rounded to 1 decimal")
        void getAvgRating_success() {
            when(reviewRepository.avgRatingByBookId(101)).thenReturn(4.6666);

            Double result = reviewService.getAvgRating(101);

            assertEquals(4.7, result);
        }

        @Test
        @DisplayName("Success - returns 0.0 if no reviews exist")
        void getAvgRating_none() {
            when(reviewRepository.avgRatingByBookId(101)).thenReturn(null);

            Double result = reviewService.getAvgRating(101);

            assertEquals(0.0, result);
        }
    }
}

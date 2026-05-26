package com.booknext.review.service.impl;

import com.booknext.review.dto.ReviewDTO;
import com.booknext.review.entity.Review;
import com.booknext.review.exception.ResourceNotFoundException;
import com.booknext.review.repository.ReviewRepository;
import com.booknext.review.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;

    // ── Add Review ────────────────────────────────────────────────────────────

    @Override
    public ReviewDTO.ReviewResponse addReview(ReviewDTO.AddReviewRequest request,
                                              Integer userId,
                                              boolean verified) {

        // Only one review per user per book
        reviewRepository.findByBookIdAndUserId(request.getBookId(), userId)
                .ifPresent(r -> {
                    throw new RuntimeException("You have already reviewed this book.");
                });

        Review review = Review.builder()
                .bookId(request.getBookId())
                .userId(userId)
                .rating(request.getRating())
                .comment(request.getComment())
                .reviewDate(LocalDate.now())
                .verified(verified)
                .build();

        return toResponse(reviewRepository.save(review));
    }

    // ── Get by Book ───────────────────────────────────────────────────────────

    @Override
    public List<ReviewDTO.ReviewResponse> getByBook(Integer bookId) {
        return reviewRepository.findByBookId(bookId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Get by User ───────────────────────────────────────────────────────────

    @Override
    public List<ReviewDTO.ReviewResponse> getByUser(Integer userId) {
        return reviewRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Update Review ─────────────────────────────────────────────────────────

    @Override
    public ReviewDTO.ReviewResponse updateReview(Integer reviewId,
                                                  ReviewDTO.UpdateReviewRequest request,
                                                  Integer userId) {

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));

        if (!review.getUserId().equals(userId)) {
            throw new RuntimeException("You are not authorized to update this review.");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());
        review.setReviewDate(LocalDate.now());

        return toResponse(reviewRepository.save(review));
    }

    // ── Delete Review ─────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteReview(Integer reviewId, Integer userId) {

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));

        // Allow deletion by the owner OR by admin (admin check handled at controller via @PreAuthorize)
        if (!review.getUserId().equals(userId)) {
            throw new RuntimeException("You are not authorized to delete this review.");
        }

        reviewRepository.deleteByReviewId(reviewId);
    }

    // ── Average Rating ────────────────────────────────────────────────────────

    @Override
    public Double getAvgRating(Integer bookId) {
        Double avg = reviewRepository.avgRatingByBookId(bookId);
        return avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
    }

    // ── Get All Reviews ───────────────────────────────────────────────────────

    @Override
    public List<ReviewDTO.ReviewResponse> getAllReviews() {
        return reviewRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Get Review By Id ──────────────────────────────────────────────────────

    @Override
    public Optional<ReviewDTO.ReviewResponse> getReviewById(Integer reviewId) {
        return reviewRepository.findById(reviewId)
                .map(this::toResponse);
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    private ReviewDTO.ReviewResponse toResponse(Review review) {
        return ReviewDTO.ReviewResponse.builder()
                .reviewId(review.getReviewId())
                .bookId(review.getBookId())
                .userId(review.getUserId())
                .rating(review.getRating())
                .comment(review.getComment())
                .reviewDate(review.getReviewDate())
                .verified(review.isVerified())
                .build();
    }
}
package com.booknext.review.service;

import com.booknext.review.dto.ReviewDTO;

import java.util.List;
import java.util.Optional;

public interface ReviewService {

    ReviewDTO.ReviewResponse addReview(ReviewDTO.AddReviewRequest request, Integer userId, boolean verified);

    List<ReviewDTO.ReviewResponse> getByBook(Integer bookId);

    List<ReviewDTO.ReviewResponse> getByUser(Integer userId);

    ReviewDTO.ReviewResponse updateReview(Integer reviewId, ReviewDTO.UpdateReviewRequest request, Integer userId);

    void deleteReview(Integer reviewId, Integer userId);

    Double getAvgRating(Integer bookId);

    List<ReviewDTO.ReviewResponse> getAllReviews();

    Optional<ReviewDTO.ReviewResponse> getReviewById(Integer reviewId);
}
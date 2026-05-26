package com.booknext.review.repository;

import com.booknext.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Integer> {

    List<Review> findByBookId(Integer bookId);

    List<Review> findByUserId(Integer userId);

    Optional<Review> findByBookIdAndUserId(Integer bookId, Integer userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.bookId = :bookId")
    Double avgRatingByBookId(@Param("bookId") Integer bookId);

    long countByBookId(Integer bookId);

    void deleteByReviewId(Integer reviewId);
}
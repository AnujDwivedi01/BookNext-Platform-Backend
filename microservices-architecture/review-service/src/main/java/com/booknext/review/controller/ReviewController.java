package com.booknext.review.controller;

import com.booknext.review.dto.ReviewDTO;
import com.booknext.review.exception.ResourceNotFoundException;
import com.booknext.review.service.ReviewService;
import com.booknext.review.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final JwtUtil jwtUtil;

    // ── POST /reviews  →  Add a review (any logged-in user) ──────────────────
    // NOTE: verified flag is read from JWT but NOT used to block submission.
    // All authenticated users can write reviews. The verified=true badge is
    // shown in the UI only when the claim is present in the token.
    @PostMapping
    public ResponseEntity<ReviewDTO.ReviewResponse> addReview(
            @Valid @RequestBody ReviewDTO.AddReviewRequest request,
            HttpServletRequest httpRequest) {

        Integer userId   = extractUserId(httpRequest);
        boolean verified = extractVerified(httpRequest); // kept for badge display only

        ReviewDTO.ReviewResponse response = reviewService.addReview(request, userId, verified);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ── GET /reviews/book/{bookId}  →  All reviews for a book ────────────────
    @GetMapping("/book/{bookId}")
    public ResponseEntity<List<ReviewDTO.ReviewResponse>> getByBook(@PathVariable Integer bookId) {
        return ResponseEntity.ok(reviewService.getByBook(bookId));
    }

    // ── GET /reviews/user  →  All reviews by the logged-in user ──────────────
    @GetMapping("/user")
    public ResponseEntity<List<ReviewDTO.ReviewResponse>> getByUser(HttpServletRequest httpRequest) {
        Integer userId = extractUserId(httpRequest);
        return ResponseEntity.ok(reviewService.getByUser(userId));
    }

    // ── GET /reviews/user/{userId}  →  Admin: reviews by any user ────────────
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReviewDTO.ReviewResponse>> getByUserId(@PathVariable Integer userId) {
        return ResponseEntity.ok(reviewService.getByUser(userId));
    }

    // ── GET /reviews  →  Admin: all reviews ──────────────────────────────────
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReviewDTO.ReviewResponse>> getAllReviews() {
        return ResponseEntity.ok(reviewService.getAllReviews());
    }

    // ── GET /reviews/{reviewId}  →  Get a single review ──────────────────────
    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewDTO.ReviewResponse> getReviewById(@PathVariable Integer reviewId) {
        return reviewService.getReviewById(reviewId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));
    }

    // ── GET /reviews/book/{bookId}/avg-rating  →  Average rating for a book ──
    @GetMapping("/book/{bookId}/avg-rating")
    public ResponseEntity<Map<String, Object>> getAvgRating(@PathVariable Integer bookId) {
        Double avg   = reviewService.getAvgRating(bookId);
        long   count = reviewService.getByBook(bookId).size();
        return ResponseEntity.ok(Map.of(
                "bookId",       bookId,
                "avgRating",    avg,
                "totalReviews", count
        ));
    }

    // ── PUT /reviews/{reviewId}  →  Update own review ─────────────────────────
    @PutMapping("/{reviewId}")
    public ResponseEntity<ReviewDTO.ReviewResponse> updateReview(
            @PathVariable Integer reviewId,
            @Valid @RequestBody ReviewDTO.UpdateReviewRequest request,
            HttpServletRequest httpRequest) {

        Integer userId = extractUserId(httpRequest);
        return ResponseEntity.ok(reviewService.updateReview(reviewId, request, userId));
    }

    // ── DELETE /reviews/{reviewId}  →  Delete own review ─────────────────────
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Map<String, String>> deleteReview(
            @PathVariable Integer reviewId,
            HttpServletRequest httpRequest) {

        Integer userId = extractUserId(httpRequest);
        reviewService.deleteReview(reviewId, userId);
        return ResponseEntity.ok(Map.of("message", "Review deleted successfully."));
    }

    // ── DELETE /reviews/{reviewId}/admin  →  Admin force-delete ──────────────
    @DeleteMapping("/{reviewId}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> adminDeleteReview(@PathVariable Integer reviewId) {
        reviewService.getReviewById(reviewId)
                .ifPresentOrElse(
                        r -> reviewService.deleteReview(reviewId, r.getUserId()),
                        () -> { throw new ResourceNotFoundException("Review not found with id: " + reviewId); }
                );
        return ResponseEntity.ok(Map.of("message", "Review deleted by admin successfully."));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header.");
        }
        return header.substring(7);
    }

    private Integer extractUserId(HttpServletRequest request) {
        return jwtUtil.extractUserId(extractToken(request)).intValue();
    }

    private boolean extractVerified(HttpServletRequest request) {
        return jwtUtil.extractVerified(extractToken(request));
    }
}
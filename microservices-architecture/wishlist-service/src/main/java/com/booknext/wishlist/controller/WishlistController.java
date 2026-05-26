package com.booknext.wishlist.controller;

import com.booknext.wishlist.dto.WishlistDTO;
import com.booknext.wishlist.service.WishlistService;
import com.booknext.wishlist.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;
    private final JwtUtil         jwtUtil;

    // ── GET /wishlist/me  →  Get current user's wishlist ─────────────────────
    @GetMapping("/me")
    public ResponseEntity<WishlistDTO.WishlistResponse> getMyWishlist(
            HttpServletRequest request) {

        Integer userId = extractUserId(request);
        return ResponseEntity.ok(wishlistService.getWishlistByUser(userId));
    }

    // ── POST /wishlist/me/add  →  Add a book to wishlist ─────────────────────
    @PostMapping("/me/add")
    public ResponseEntity<WishlistDTO.WishlistResponse> addBook(
            HttpServletRequest request,
            @Valid @RequestBody WishlistDTO.AddBookRequest body) {

        Integer userId = extractUserId(request);
        return ResponseEntity.ok(wishlistService.addBook(userId, body));
    }

    // ── DELETE /wishlist/me/remove/{bookId}  →  Remove a book from wishlist ──
    @DeleteMapping("/me/remove/{bookId}")
    public ResponseEntity<WishlistDTO.WishlistResponse> removeBook(
            HttpServletRequest request,
            @PathVariable Integer bookId) {

        Integer userId = extractUserId(request);
        return ResponseEntity.ok(wishlistService.removeBook(userId, bookId));
    }

    // ── DELETE /wishlist/me/clear  →  Clear entire wishlist ──────────────────
    @DeleteMapping("/me/clear")
    public ResponseEntity<Map<String, String>> clearWishlist(
            HttpServletRequest request) {

        Integer userId = extractUserId(request);
        wishlistService.clearWishlist(userId);
        return ResponseEntity.ok(Map.of("message", "Wishlist cleared successfully."));
    }

    // ── POST /wishlist/me/move-to-cart  →  Move a book to the shopping cart ──
    @PostMapping("/me/move-to-cart")
    public ResponseEntity<WishlistDTO.MoveToCartResponse> moveToCart(
            HttpServletRequest request,
            @Valid @RequestBody WishlistDTO.MoveToCartRequest body) {

        Integer userId = extractUserId(request);
        String jwtToken = request.getHeader("Authorization"); // ✅ extract the full "Bearer xxx" header
        return ResponseEntity.ok(wishlistService.moveToCart(userId, body, jwtToken));
    }

    // ── GET /wishlist/all  →  Admin: get all wishlists ────────────────────────
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<WishlistDTO.WishlistResponse>> getAllWishlists() {
        return ResponseEntity.ok(wishlistService.getAllWishlists());
    }

    // ── GET /wishlist/user/{userId}  →  Admin: any user's wishlist ────────────
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WishlistDTO.WishlistResponse> getByUserId(
            @PathVariable Integer userId) {

        return ResponseEntity.ok(wishlistService.getWishlistByUser(userId));
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private Integer extractUserId(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header.");
        }
        Long id = jwtUtil.extractUserId(header.substring(7));
        if (id == null) {
            throw new RuntimeException("User ID not found in token.");
        }
        return id.intValue();
    }
}
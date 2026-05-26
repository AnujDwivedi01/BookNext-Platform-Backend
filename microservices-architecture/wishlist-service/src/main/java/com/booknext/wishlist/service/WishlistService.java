package com.booknext.wishlist.service;

import com.booknext.wishlist.dto.WishlistDTO;

import java.util.List;

public interface WishlistService {

    /** Get or create the wishlist for a given user */
    WishlistDTO.WishlistResponse getWishlistByUser(Integer userId);

    /** Add a book to the user's wishlist (idempotent — no duplicate entries) */
    WishlistDTO.WishlistResponse addBook(Integer userId, WishlistDTO.AddBookRequest request);

    /** Remove a specific book from the user's wishlist */
    WishlistDTO.WishlistResponse removeBook(Integer userId, Integer bookId);

    /** Clear all items from the user's wishlist */
    void clearWishlist(Integer userId);

    /**
     * Move a wishlist item to the shopping cart.
     * Calls cart-service via RestTemplate (forwarding the user's JWT), then removes the item from the wishlist.
     */
    WishlistDTO.MoveToCartResponse moveToCart(Integer userId, WishlistDTO.MoveToCartRequest request, String jwtToken); // ✅ FIXED

    /** Admin: get all wishlists */
    List<WishlistDTO.WishlistResponse> getAllWishlists();
}
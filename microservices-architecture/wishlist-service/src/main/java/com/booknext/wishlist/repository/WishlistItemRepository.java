package com.booknext.wishlist.repository;

import com.booknext.wishlist.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Integer> {

    /** Find a specific item inside a wishlist by bookId */
    Optional<WishlistItem> findByWishlist_WishlistIdAndBookId(Integer wishlistId, Integer bookId);

    /** Check if a book is already in a wishlist */
    boolean existsByWishlist_WishlistIdAndBookId(Integer wishlistId, Integer bookId);

    /** Remove a specific book from a wishlist */
    void deleteByWishlist_WishlistIdAndBookId(Integer wishlistId, Integer bookId);
}
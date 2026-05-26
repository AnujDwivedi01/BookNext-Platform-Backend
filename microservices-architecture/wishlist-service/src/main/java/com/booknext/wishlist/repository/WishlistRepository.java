package com.booknext.wishlist.repository;

import com.booknext.wishlist.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository extends JpaRepository<Wishlist, Integer> {

    /** Find the wishlist for a given user */
    Optional<Wishlist> findByUserId(Integer userId);

    /** Check whether a wishlist already exists for a user */
    boolean existsByUserId(Integer userId);

    /** Admin: all wishlists */
    List<Wishlist> findAll();

    void deleteByUserId(Integer userId);
}
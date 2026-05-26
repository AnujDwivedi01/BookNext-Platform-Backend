package com.booknext.cart.repository;

import com.booknext.cart.entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    // Find cart by user ID (each user has exactly one cart)
    Optional<Cart> findByUserId(Long userId);

    // Check if a cart exists for the user
    boolean existsByUserId(Long userId);

    // Delete entire cart for a user (used on logout / account delete)
    void deleteByUserId(Long userId);
}
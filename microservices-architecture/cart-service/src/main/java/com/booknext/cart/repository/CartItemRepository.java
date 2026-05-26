package com.booknext.cart.repository;

import com.booknext.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // Find a specific item in a cart by bookId (to check duplicates on add)
    Optional<CartItem> findByCart_CartIdAndBookId(Long cartId, Long bookId);
}
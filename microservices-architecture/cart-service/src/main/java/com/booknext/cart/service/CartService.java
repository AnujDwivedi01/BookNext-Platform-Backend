package com.booknext.cart.service;

import com.booknext.cart.dto.CartDTO;

import java.util.List;

public interface CartService {

    // Get the cart for a specific user (creates one if it doesn't exist)
    CartDTO.CartResponse getCartByUser(Long userId);

    // Add an item to the user's cart (or increase qty if already exists)
    CartDTO.CartResponse addItem(Long userId, CartDTO.AddItemRequest request);

    // Remove a specific item from cart by itemId
    CartDTO.CartResponse removeItem(Long userId, Long itemId);

    // Update quantity of a specific item
    CartDTO.CartResponse updateQuantity(Long userId, Long itemId, CartDTO.UpdateQuantityRequest request);

    // Clear all items from the cart (but keep the cart record)
    CartDTO.CartResponse clearCart(Long userId);

    // Admin: get all carts
    List<CartDTO.CartResponse> getAllCarts();
}
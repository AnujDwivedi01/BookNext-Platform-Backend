package com.booknext.cart.service.impl;

import com.booknext.cart.dto.CartDTO;
import com.booknext.cart.entity.Cart;
import com.booknext.cart.entity.CartItem;
import com.booknext.cart.exception.ResourceNotFoundException;
import com.booknext.cart.repository.CartItemRepository;
import com.booknext.cart.repository.CartRepository;
import com.booknext.cart.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

   
    @Override
    public CartDTO.CartResponse getCartByUser(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return mapToResponse(cart);
    }

    // ─── ADD ITEM ─────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public CartDTO.CartResponse addItem(Long userId, CartDTO.AddItemRequest request) {
        Cart cart = getOrCreateCart(userId);

        // Check if this book is already in the cart → just increase quantity
        Optional<CartItem> existingItem =
                cartItemRepository.findByCart_CartIdAndBookId(cart.getCartId(), request.getBookId());

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + request.getQuantity());
            cartItemRepository.save(item);
        } else {
            // New item — add to cart
            CartItem newItem = CartItem.builder()
                    .bookId(request.getBookId())
                    .bookTitle(request.getBookTitle())
                    .bookAuthor(request.getBookAuthor())
                    .price(request.getPrice())
                    .quantity(request.getQuantity())
                    .cart(cart)
                    .build();
            cart.getItems().add(newItem);
        }

        // Recalculate total and save
        recalculateTotal(cart);
        Cart saved = cartRepository.save(cart);
        return mapToResponse(saved);
    }

    // ─── REMOVE ITEM ──────────────────────────────────────────────────────────
    @Override
    @Transactional
    public CartDTO.CartResponse removeItem(Long userId, Long itemId) {
        Cart cart = getOrCreateCart(userId);

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + itemId));

        cart.getItems().remove(item);
        recalculateTotal(cart);
        Cart saved = cartRepository.save(cart);
        return mapToResponse(saved);
    }

    // ─── UPDATE QUANTITY ──────────────────────────────────────────────────────
    @Override
    @Transactional
    public CartDTO.CartResponse updateQuantity(Long userId, Long itemId, CartDTO.UpdateQuantityRequest request) {
        Cart cart = getOrCreateCart(userId);

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getItemId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found with id: " + itemId));

        item.setQuantity(request.getQuantity());
        recalculateTotal(cart);
        Cart saved = cartRepository.save(cart);
        return mapToResponse(saved);
    }

    // ─── CLEAR CART ───────────────────────────────────────────────────────────
    @Override
    @Transactional
    public CartDTO.CartResponse clearCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        cart.getItems().clear();
        cart.setTotalPrice(0.0);
        Cart saved = cartRepository.save(cart);
        return mapToResponse(saved);
    }

    // ─── GET ALL CARTS (Admin) ────────────────────────────────────────────────
    @Override
    public List<CartDTO.CartResponse> getAllCarts() {
        return cartRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ─── PRIVATE HELPERS ──────────────────────────────────────────────────────

    // Get cart or create a new empty one for the user
    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> cartRepository.save(
                        Cart.builder()
                                .userId(userId)
                                .totalPrice(0.0)
                                .build()
                ));
    }

    // Recompute total price from all items
    private void recalculateTotal(Cart cart) {
        double total = cart.getItems().stream()
                .mapToDouble(item -> item.getPrice() * item.getQuantity())
                .sum();
        cart.setTotalPrice(total);
    }

    // Map Cart entity → CartResponse DTO
    private CartDTO.CartResponse mapToResponse(Cart cart) {
        List<CartDTO.CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> CartDTO.CartItemResponse.builder()
                        .itemId(item.getItemId())
                        .bookId(item.getBookId())
                        .bookTitle(item.getBookTitle())
                        .bookAuthor(item.getBookAuthor())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .subtotal(item.getPrice() * item.getQuantity())
                        .build())
                .collect(Collectors.toList());

        return CartDTO.CartResponse.builder()
                .cartId(cart.getCartId())
                .userId(cart.getUserId())
                .items(itemResponses)
                .totalPrice(cart.getTotalPrice())
                .totalItems(itemResponses.size())
                .build();
    }
}
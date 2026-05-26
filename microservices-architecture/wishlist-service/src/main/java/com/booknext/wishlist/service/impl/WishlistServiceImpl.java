package com.booknext.wishlist.service.impl;

import com.booknext.wishlist.dto.WishlistDTO;
import com.booknext.wishlist.entity.Wishlist;
import com.booknext.wishlist.entity.WishlistItem;
import com.booknext.wishlist.exception.ResourceNotFoundException;
import com.booknext.wishlist.repository.WishlistItemRepository;
import com.booknext.wishlist.repository.WishlistRepository;
import com.booknext.wishlist.service.WishlistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WishlistServiceImpl implements WishlistService {



    private final WishlistRepository     wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final RestTemplate           restTemplate;

    @Value("${cart-service.base-url}")
    private String cartServiceBaseUrl;

    // ── Get or Create Wishlist ────────────────────────────────────────────────

    @Override
    public WishlistDTO.WishlistResponse getWishlistByUser(Integer userId) {
        Wishlist wishlist = wishlistRepository.findByUserId(userId)
                .orElseGet(() -> createEmptyWishlist(userId));
        return toResponse(wishlist);
    }

    // ── Add Book ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public WishlistDTO.WishlistResponse addBook(Integer userId, WishlistDTO.AddBookRequest request) {

        Wishlist wishlist = wishlistRepository.findByUserId(userId)
                .orElseGet(() -> createEmptyWishlist(userId));

        boolean alreadyExists = wishlistItemRepository
                .existsByWishlist_WishlistIdAndBookId(wishlist.getWishlistId(), request.getBookId());

        if (alreadyExists) {
            log.info("Book {} is already in wishlist for user {}", request.getBookId(), userId);
            return toResponse(wishlist);
        }

        WishlistItem item = WishlistItem.builder()
                .bookId(request.getBookId())
                .bookTitle(request.getBookTitle())
                .bookPrice(request.getBookPrice())
                .coverImageUrl(request.getCoverImageUrl())
                .author(request.getAuthor())
                .wishlist(wishlist)
                .build();

        wishlist.getItems().add(item);
        Wishlist saved = wishlistRepository.save(wishlist);
        log.info("Book {} added to wishlist for user {}", request.getBookId(), userId);

        return toResponse(saved);
    }

    // ── Remove Book ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public WishlistDTO.WishlistResponse removeBook(Integer userId, Integer bookId) {

        Wishlist wishlist = wishlistRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Wishlist not found for user: " + userId));

        WishlistItem item = wishlistItemRepository
                .findByWishlist_WishlistIdAndBookId(wishlist.getWishlistId(), bookId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Book " + bookId + " not found in your wishlist"));

        wishlist.getItems().remove(item);
        Wishlist saved = wishlistRepository.save(wishlist);
        log.info("Book {} removed from wishlist for user {}", bookId, userId);

        return toResponse(saved);
    }

    // ── Clear Wishlist ────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void clearWishlist(Integer userId) {
        Wishlist wishlist = wishlistRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Wishlist not found for user: " + userId));

        wishlist.getItems().clear();
        wishlistRepository.save(wishlist);
        log.info("Wishlist cleared for user {}", userId);
    }

    // ── Move to Cart ──────────────────────────────────────────────────────────

    @Override
    @Transactional
    public WishlistDTO.MoveToCartResponse moveToCart(Integer userId, WishlistDTO.MoveToCartRequest request, String jwtToken) {

        Wishlist wishlist = wishlistRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Wishlist not found for user: " + userId));

        WishlistItem item = wishlistItemRepository
                .findByWishlist_WishlistIdAndBookId(wishlist.getWishlistId(), request.getBookId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Book " + request.getBookId() + " not found in your wishlist"));

        // ── Call cart-service to add item ─────────────────────────────────────
        String cartUrl = cartServiceBaseUrl + "/cart/" + userId + "/add";

        Map<String, Object> cartPayload = Map.of(
                "bookId",     item.getBookId(),
                "bookTitle",  item.getBookTitle(),
                "bookAuthor", item.getAuthor() != null ? item.getAuthor() : "Unknown",
                "price",      item.getBookPrice(),
                "quantity",   request.getQuantity() != null ? request.getQuantity() : 1
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", jwtToken);  // ✅ Forward the user's JWT to cart-service
        HttpEntity<Map<String, Object>> httpEntity = new HttpEntity<>(cartPayload, headers);

        try {
            ResponseEntity<String> cartResponse =
                    restTemplate.postForEntity(cartUrl, httpEntity, String.class);

            if (!cartResponse.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("Cart service rejected the request. Please try again.");
            }
        } catch (Exception e) {
            log.error("Failed to add book {} to cart for user {}: {}", request.getBookId(), userId, e.getMessage());
            throw new RuntimeException("Failed to add item to cart. Cart service may be unavailable.");
        }

        // ── Remove from wishlist after successful cart add ────────────────────
        wishlist.getItems().remove(item);
        wishlistRepository.save(wishlist);

        log.info("Book {} moved from wishlist to cart for user {}", request.getBookId(), userId);

        return WishlistDTO.MoveToCartResponse.builder()
                .message("'" + item.getBookTitle() + "' has been moved to your cart!")
                .bookId(item.getBookId())
                .bookTitle(item.getBookTitle())
                .build();
    }

    // ── Admin: Get All Wishlists ──────────────────────────────────────────────

    @Override
    public List<WishlistDTO.WishlistResponse> getAllWishlists() {
        return wishlistRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Wishlist createEmptyWishlist(Integer userId) {
        Wishlist wishlist = Wishlist.builder()
                .userId(userId)
                .build();
        return wishlistRepository.save(wishlist);
    }

    private WishlistDTO.WishlistResponse toResponse(Wishlist wishlist) {
        List<WishlistDTO.WishlistItemResponse> itemResponses = wishlist.getItems().stream()
                .map(i -> WishlistDTO.WishlistItemResponse.builder()
                        .itemId(i.getItemId())
                        .bookId(i.getBookId())
                        .bookTitle(i.getBookTitle())
                        .bookPrice(i.getBookPrice())
                        .coverImageUrl(i.getCoverImageUrl())
                        .author(i.getAuthor())
                        .build())
                .collect(Collectors.toList());

        return WishlistDTO.WishlistResponse.builder()
                .wishlistId(wishlist.getWishlistId())
                .userId(wishlist.getUserId())
                .createdAt(wishlist.getCreatedAt())
                .totalItems(itemResponses.size())
                .items(itemResponses)
                .build();
    }
}
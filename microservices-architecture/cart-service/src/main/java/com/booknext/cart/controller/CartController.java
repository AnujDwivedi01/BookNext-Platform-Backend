package com.booknext.cart.controller;

import com.booknext.cart.dto.CartDTO;
import com.booknext.cart.service.CartService;
import com.booknext.cart.util.JwtUtil;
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
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    
    private final JwtUtil jwtUtil;

   
    @GetMapping("/{userId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<?> getCart(
            @PathVariable Long userId,
            HttpServletRequest request) {

        
        ResponseEntity<?> ownershipError = validateOwnership(userId, request);
        if (ownershipError != null) return ownershipError;

        return ResponseEntity.ok(cartService.getCartByUser(userId));
    }

    
    @PostMapping("/{userId}/add")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<?> addItem(
            @PathVariable Long userId,
            @Valid @RequestBody CartDTO.AddItemRequest request,
            HttpServletRequest httpRequest) {

       
        ResponseEntity<?> ownershipError = validateOwnership(userId, httpRequest);
        if (ownershipError != null) return ownershipError;

        return ResponseEntity.ok(cartService.addItem(userId, request));
    }


    @DeleteMapping("/{userId}/remove/{itemId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<?> removeItem(
            @PathVariable Long userId,
            @PathVariable Long itemId,
            HttpServletRequest request) {

        
        ResponseEntity<?> ownershipError = validateOwnership(userId, request);
        if (ownershipError != null) return ownershipError;

        return ResponseEntity.ok(cartService.removeItem(userId, itemId));
    }


    @PutMapping("/{userId}/update/{itemId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<?> updateQuantity(
            @PathVariable Long userId,
            @PathVariable Long itemId,
            @Valid @RequestBody CartDTO.UpdateQuantityRequest request,
            HttpServletRequest httpRequest) {

       
        ResponseEntity<?> ownershipError = validateOwnership(userId, httpRequest);
        if (ownershipError != null) return ownershipError;

        return ResponseEntity.ok(cartService.updateQuantity(userId, itemId, request));
    }

    
    @DeleteMapping("/{userId}/clear")
    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    public ResponseEntity<?> clearCart(
            @PathVariable Long userId,
            HttpServletRequest request) {

      
        ResponseEntity<?> ownershipError = validateOwnership(userId, request);
        if (ownershipError != null) return ownershipError;

        return ResponseEntity.ok(cartService.clearCart(userId));
    }

  
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CartDTO.CartResponse>> getAllCarts() {
        return ResponseEntity.ok(cartService.getAllCarts());
    }

   
    private ResponseEntity<?> validateOwnership(Long pathUserId, HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Missing token"));
        }

        String token = header.substring(7);
        Long tokenUserId = jwtUtil.extractUserId(token);
        String role      = jwtUtil.extractRole(token);

        if ("ADMIN".equals(role)) return null;

        if (tokenUserId == null || !tokenUserId.equals(pathUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied: you can only access your own cart"));
        }

        return null; 
    }
}
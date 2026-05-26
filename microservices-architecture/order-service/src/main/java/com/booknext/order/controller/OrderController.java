package com.booknext.order.controller;

import com.booknext.order.dto.OrderDTO;
import com.booknext.order.service.OrderService;
import com.booknext.order.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final JwtUtil      jwtUtil;

    // ── Helper: extract userId from JWT ───────────────────────────────────────
    private Long extractUserId(HttpServletRequest request) {
        String token = extractToken(request);
        Long userId = jwtUtil.extractUserId(token);
        if (userId == null) throw new RuntimeException("userId not found in token");
        return userId;
    }

    // ✅ FIX: extract email directly from JWT so we NEVER depend on the
    // frontend sending userEmail in the body. JWT subject IS the email
    // (set by auth-service when generating the token).
    private String extractEmail(HttpServletRequest request) {
        try {
            return jwtUtil.extractEmail(extractToken(request));
        } catch (Exception e) {
            return null;
        }
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Missing or invalid Authorization header");
        }
        return header.substring(7);
    }

    // ── POST /orders/place ────────────────────────────────────────────────────
    @PostMapping("/place")
    public ResponseEntity<OrderDTO.OrderResponse> placeOrder(
            @Valid @RequestBody OrderDTO.PlaceOrderRequest request,
            HttpServletRequest httpRequest) {

        Long   userId    = extractUserId(httpRequest);
        // ✅ Always use JWT-extracted email — reliable, no frontend dependency
        String userEmail = extractEmail(httpRequest);

        // Overwrite whatever the frontend sent with the JWT-sourced value
        request.setUserEmail(userEmail);

        OrderDTO.OrderResponse response = orderService.placeOrder(userId, request);
        return ResponseEntity.ok(response);
    }

    // ── GET /orders/my ────────────────────────────────────────────────────────
    @GetMapping("/my")
    public ResponseEntity<List<OrderDTO.OrderResponse>> getMyOrders(HttpServletRequest httpRequest) {
        Long userId = extractUserId(httpRequest);
        return ResponseEntity.ok(orderService.getOrdersByUser(userId));
    }

    // ── GET /orders/{orderId} ─────────────────────────────────────────────────
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderDTO.OrderResponse> getOrderById(
            @PathVariable Long orderId,
            HttpServletRequest httpRequest) {

        Long userId = extractUserId(httpRequest);
        OrderDTO.OrderResponse order = orderService.getOrderById(orderId);
        if (!order.getUserId().equals(userId)) return ResponseEntity.status(403).build();
        return ResponseEntity.ok(order);
    }

    // ── PUT /orders/{orderId}/cancel ──────────────────────────────────────────
    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<OrderDTO.OrderResponse> cancelOrder(
            @PathVariable Long orderId,
            HttpServletRequest httpRequest) {

        Long userId = extractUserId(httpRequest);
        return ResponseEntity.ok(orderService.cancelOrder(orderId, userId));
    }

    // ── GET /orders/all (ADMIN) ───────────────────────────────────────────────
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<OrderDTO.OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    // ── PUT /orders/{orderId}/status (ADMIN) ──────────────────────────────────
    @PutMapping("/{orderId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderDTO.OrderResponse> updateStatus(
            @PathVariable Long orderId,
            @RequestParam String status) {
        return ResponseEntity.ok(orderService.updateStatus(orderId, status));
    }

    // ── DELETE /orders/{orderId} (ADMIN) ──────────────────────────────────────
    @DeleteMapping("/{orderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long orderId) {
        orderService.deleteOrder(orderId);
        return ResponseEntity.noContent().build();
    }
}
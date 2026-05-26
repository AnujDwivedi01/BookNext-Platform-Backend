package com.booknext.cart.controller;

import com.booknext.cart.dto.CartDTO;
import com.booknext.cart.service.CartService;
import com.booknext.cart.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    @Mock
    private CartService cartService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private CartController cartController;

    @Test
    void getCart_missingToken_returns401() {
        when(request.getHeader("Authorization")).thenReturn(null);
        ResponseEntity<?> res = cartController.getCart(1L, request);
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
    }

    @Test
    void getCart_wrongUser_returns403() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(2L);
        when(jwtUtil.extractRole("t")).thenReturn("USER");
        ResponseEntity<?> res = cartController.getCart(1L, request);
        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
    }

    @Test
    void getCart_adminBypassesOwnership() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(99L);
        when(jwtUtil.extractRole("t")).thenReturn("ADMIN");
        CartDTO.CartResponse body = CartDTO.CartResponse.builder().cartId(1L).userId(1L).build();
        when(cartService.getCartByUser(1L)).thenReturn(body);
        ResponseEntity<?> res = cartController.getCart(1L, request);
        assertEquals(200, res.getStatusCode().value());
        assertEquals(body, res.getBody());
    }

    @Test
    void addItem_sameUser_ok() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(5L);
        when(jwtUtil.extractRole("t")).thenReturn("USER");
        CartDTO.AddItemRequest req = CartDTO.AddItemRequest.builder()
                .bookId(1L).bookTitle("t").bookAuthor("a").price(1.0).quantity(1).build();
        CartDTO.CartResponse out = CartDTO.CartResponse.builder().userId(5L).build();
        when(cartService.addItem(5L, req)).thenReturn(out);
        ResponseEntity<?> res = cartController.addItem(5L, req, request);
        assertEquals(out, res.getBody());
    }

    @Test
    void clearCart_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(3L);
        when(jwtUtil.extractRole("t")).thenReturn("USER");
        CartDTO.CartResponse empty = CartDTO.CartResponse.builder().userId(3L).totalItems(0).build();
        when(cartService.clearCart(3L)).thenReturn(empty);
        assertEquals(empty, cartController.clearCart(3L, request).getBody());
    }

    @Test
    void getAllCarts_delegates() {
        when(cartService.getAllCarts()).thenReturn(List.of());
        assertTrue(cartController.getAllCarts().getBody().isEmpty());
    }

    @Test
    void removeItem_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        when(jwtUtil.extractRole("t")).thenReturn("USER");
        CartDTO.CartResponse out = CartDTO.CartResponse.builder().userId(1L).build();
        when(cartService.removeItem(1L, 9L)).thenReturn(out);
        assertEquals(out, cartController.removeItem(1L, 9L, request).getBody());
    }

    @Test
    void updateQuantity_delegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        when(jwtUtil.extractRole("t")).thenReturn("USER");
        CartDTO.UpdateQuantityRequest u = new CartDTO.UpdateQuantityRequest(2);
        CartDTO.CartResponse out = CartDTO.CartResponse.builder().userId(1L).build();
        when(cartService.updateQuantity(1L, 9L, u)).thenReturn(out);
        assertEquals(out, cartController.updateQuantity(1L, 9L, u, request).getBody());
        verify(cartService).updateQuantity(1L, 9L, u);
    }
}

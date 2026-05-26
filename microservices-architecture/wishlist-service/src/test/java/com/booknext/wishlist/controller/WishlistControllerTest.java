package com.booknext.wishlist.controller;

import com.booknext.wishlist.dto.WishlistDTO;
import com.booknext.wishlist.service.WishlistService;
import com.booknext.wishlist.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WishlistControllerTest {

    @Mock
    private WishlistService wishlistService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private WishlistController wishlistController;

    @Test
    void getMyWishlistDelegatesWithExtractedUserId() {
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUserId("abc")).thenReturn(10L);
        WishlistDTO.WishlistResponse serviceResponse = WishlistDTO.WishlistResponse.builder().userId(10).totalItems(0).build();
        when(wishlistService.getWishlistByUser(10)).thenReturn(serviceResponse);

        ResponseEntity<WishlistDTO.WishlistResponse> response = wishlistController.getMyWishlist(request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(10, response.getBody().getUserId());
    }

    @Test
    void addBookDelegatesToService() {
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUserId("abc")).thenReturn(10L);
        WishlistDTO.AddBookRequest body = WishlistDTO.AddBookRequest.builder()
                .bookId(1).bookTitle("Atomic Habits").bookPrice(399.0).build();
        WishlistDTO.WishlistResponse out = WishlistDTO.WishlistResponse.builder().userId(10).totalItems(1).build();
        when(wishlistService.addBook(10, body)).thenReturn(out);

        ResponseEntity<WishlistDTO.WishlistResponse> response = wishlistController.addBook(request, body);

        assertEquals(1, response.getBody().getTotalItems());
    }

    @Test
    void moveToCartPassesAuthorizationHeaderToService() {
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUserId("abc")).thenReturn(10L);
        WishlistDTO.MoveToCartRequest body = WishlistDTO.MoveToCartRequest.builder().bookId(1).quantity(2).build();
        WishlistDTO.MoveToCartResponse out = WishlistDTO.MoveToCartResponse.builder().bookId(1).message("done").build();
        when(wishlistService.moveToCart(10, body, "Bearer abc")).thenReturn(out);

        ResponseEntity<WishlistDTO.MoveToCartResponse> response = wishlistController.moveToCart(request, body);

        assertEquals(1, response.getBody().getBookId());
    }

    @Test
    void clearWishlistCallsServiceAndReturnsMessage() {
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUserId("abc")).thenReturn(10L);

        ResponseEntity<java.util.Map<String, String>> response = wishlistController.clearWishlist(request);

        verify(wishlistService).clearWishlist(10);
        assertEquals("Wishlist cleared successfully.", response.getBody().get("message"));
    }

    @Test
    void getAllWishlistsDelegates() {
        when(wishlistService.getAllWishlists()).thenReturn(List.of(WishlistDTO.WishlistResponse.builder().userId(10).build()));

        ResponseEntity<List<WishlistDTO.WishlistResponse>> response = wishlistController.getAllWishlists();

        assertEquals(1, response.getBody().size());
    }

    @Test
    void throwsOnInvalidAuthorizationHeader() {
        when(request.getHeader("Authorization")).thenReturn("bad");

        assertThrows(RuntimeException.class, () -> wishlistController.getMyWishlist(request));
    }

    @Test
    void removeBookDelegates() {
        when(request.getHeader("Authorization")).thenReturn("Bearer abc");
        when(jwtUtil.extractUserId("abc")).thenReturn(10L);
        WishlistDTO.WishlistResponse out = WishlistDTO.WishlistResponse.builder().userId(10).totalItems(0).build();
        when(wishlistService.removeBook(10, 5)).thenReturn(out);
        assertEquals(0, wishlistController.removeBook(request, 5).getBody().getTotalItems());
    }

    @Test
    void getByUserId_adminDelegates() {
        WishlistDTO.WishlistResponse out = WishlistDTO.WishlistResponse.builder().userId(7).build();
        when(wishlistService.getWishlistByUser(7)).thenReturn(out);
        assertEquals(7, wishlistController.getByUserId(7).getBody().getUserId());
    }
}

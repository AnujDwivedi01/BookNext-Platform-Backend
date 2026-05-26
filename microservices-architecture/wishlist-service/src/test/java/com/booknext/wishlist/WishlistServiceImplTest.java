package com.booknext.wishlist;

import com.booknext.wishlist.dto.WishlistDTO;
import com.booknext.wishlist.entity.Wishlist;
import com.booknext.wishlist.entity.WishlistItem;
import com.booknext.wishlist.exception.ResourceNotFoundException;
import com.booknext.wishlist.repository.WishlistItemRepository;
import com.booknext.wishlist.repository.WishlistRepository;
import com.booknext.wishlist.service.impl.WishlistServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WishlistServiceImplTest {

    @Mock
    private WishlistRepository wishlistRepository;
    @Mock
    private WishlistItemRepository wishlistItemRepository;
    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private WishlistServiceImpl wishlistService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(wishlistService, "cartServiceBaseUrl", "http://cart-service");
    }

    @Test
    void getWishlistByUserCreatesWhenMissing() {
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.empty());
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> {
            Wishlist w = inv.getArgument(0);
            w.setWishlistId(100);
            return w;
        });

        WishlistDTO.WishlistResponse response = wishlistService.getWishlistByUser(10);

        assertEquals(10, response.getUserId());
        assertEquals(0, response.getTotalItems());
    }

    @Test
    void addBookAddsNewItem() {
        Wishlist wishlist = wishlist(1, 10);
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(wishlist));
        when(wishlistItemRepository.existsByWishlist_WishlistIdAndBookId(1, 55)).thenReturn(false);
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> inv.getArgument(0));

        WishlistDTO.AddBookRequest request = WishlistDTO.AddBookRequest.builder()
                .bookId(55)
                .bookTitle("Clean Code")
                .bookPrice(499.0)
                .author("Robert Martin")
                .build();

        WishlistDTO.WishlistResponse response = wishlistService.addBook(10, request);

        assertEquals(1, response.getTotalItems());
        assertEquals(55, response.getItems().get(0).getBookId());
    }

    @Test
    void addBookReturnsExistingWhenAlreadyPresent() {
        Wishlist wishlist = wishlist(1, 10);
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(wishlist));
        when(wishlistItemRepository.existsByWishlist_WishlistIdAndBookId(1, 55)).thenReturn(true);

        WishlistDTO.AddBookRequest request = WishlistDTO.AddBookRequest.builder()
                .bookId(55)
                .bookTitle("Clean Code")
                .bookPrice(499.0)
                .build();

        wishlistService.addBook(10, request);

        verify(wishlistRepository, never()).save(any(Wishlist.class));
    }

    @Test
    void removeBookThrowsWhenWishlistMissing() {
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> wishlistService.removeBook(10, 55));
    }

    @Test
    void clearWishlistRemovesItems() {
        Wishlist wishlist = wishlist(1, 10);
        wishlist.getItems().add(WishlistItem.builder().itemId(2).bookId(55).wishlist(wishlist).build());
        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(wishlist));
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> inv.getArgument(0));

        wishlistService.clearWishlist(10);

        assertTrue(wishlist.getItems().isEmpty());
        verify(wishlistRepository).save(wishlist);
    }

    @Test
    void moveToCartMovesBookWhenCartAccepts() {
        Wishlist wishlist = wishlist(1, 10);
        WishlistItem item = WishlistItem.builder()
                .itemId(2)
                .bookId(55)
                .bookTitle("Clean Code")
                .bookPrice(499.0)
                .author("Robert Martin")
                .wishlist(wishlist)
                .build();
        wishlist.getItems().add(item);

        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(wishlist));
        when(wishlistItemRepository.findByWishlist_WishlistIdAndBookId(1, 55)).thenReturn(Optional.of(item));
        when(restTemplate.postForEntity(eq("http://cart-service/cart/10/add"), any(), eq(String.class)))
                .thenReturn(new ResponseEntity<>("ok", HttpStatus.OK));
        when(wishlistRepository.save(any(Wishlist.class))).thenAnswer(inv -> inv.getArgument(0));

        WishlistDTO.MoveToCartRequest request = WishlistDTO.MoveToCartRequest.builder().bookId(55).quantity(2).build();
        WishlistDTO.MoveToCartResponse response = wishlistService.moveToCart(10, request, "Bearer abc");

        assertEquals(55, response.getBookId());
        assertTrue(response.getMessage().contains("moved"));
        assertTrue(wishlist.getItems().isEmpty());
    }

    @Test
    void moveToCartThrowsWhenCartFails() {
        Wishlist wishlist = wishlist(1, 10);
        WishlistItem item = WishlistItem.builder().itemId(2).bookId(55).bookTitle("Clean Code").wishlist(wishlist).build();
        wishlist.getItems().add(item);

        when(wishlistRepository.findByUserId(10)).thenReturn(Optional.of(wishlist));
        when(wishlistItemRepository.findByWishlist_WishlistIdAndBookId(1, 55)).thenReturn(Optional.of(item));
        lenient().when(restTemplate.postForEntity(eq("http://cart-service/cart/10/add"), any(), eq(String.class)))
                .thenThrow(new RuntimeException("down"));

        assertThrows(RuntimeException.class,
                () -> wishlistService.moveToCart(10, WishlistDTO.MoveToCartRequest.builder().bookId(55).build(), "Bearer abc"));
    }

    @Test
    void getAllWishlistsMapsItems() {
        Wishlist wishlist = wishlist(1, 10);
        wishlist.getItems().add(WishlistItem.builder().itemId(2).bookId(55).bookTitle("Clean Code").bookPrice(499.0).wishlist(wishlist).build());
        when(wishlistRepository.findAll()).thenReturn(List.of(wishlist));

        List<WishlistDTO.WishlistResponse> responses = wishlistService.getAllWishlists();

        assertEquals(1, responses.size());
        assertEquals(1, responses.get(0).getTotalItems());
    }

    private Wishlist wishlist(int wishlistId, int userId) {
        return Wishlist.builder()
                .wishlistId(wishlistId)
                .userId(userId)
                .items(new ArrayList<>())
                .build();
    }
}

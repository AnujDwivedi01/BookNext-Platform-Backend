package com.booknext.wishlist.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WishlistDtoCoverageTest {

    @Test
    void addBookRequest_builderAndCopy() {
        WishlistDTO.AddBookRequest a = WishlistDTO.AddBookRequest.builder()
                .bookId(1)
                .bookTitle("t")
                .bookPrice(9.9)
                .coverImageUrl("u")
                .author("auth")
                .build();
        WishlistDTO.AddBookRequest copy = new WishlistDTO.AddBookRequest(
                a.getBookId(), a.getBookTitle(), a.getBookPrice(),
                a.getCoverImageUrl(), a.getAuthor());
        assertEquals(a.getBookTitle(), copy.getBookTitle());
    }

    @Test
    void moveToCartRequest_defaultQuantity() {
        WishlistDTO.MoveToCartRequest m = WishlistDTO.MoveToCartRequest.builder()
                .bookId(2)
                .build();
        assertEquals(1, m.getQuantity());
    }

    @Test
    void responses() {
        WishlistDTO.WishlistItemResponse item = WishlistDTO.WishlistItemResponse.builder()
                .itemId(1).bookId(2).bookTitle("t").bookPrice(1.0)
                .coverImageUrl("c").author("a")
                .build();
        WishlistDTO.WishlistResponse w = WishlistDTO.WishlistResponse.builder()
                .wishlistId(10).userId(20).createdAt(LocalDate.now())
                .totalItems(1).items(List.of(item))
                .build();
        assertNotNull(w.getItems());
        WishlistDTO.MoveToCartResponse mv = WishlistDTO.MoveToCartResponse.builder()
                .message("ok").bookId(3).bookTitle("bt")
                .build();
        assertEquals("ok", mv.getMessage());
    }
}

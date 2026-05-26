package com.booknext.cart.dto;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CartDtoCoverageTest {

    private void assertEquality(Object o1, Object o2, boolean expected) {
        boolean result = o1.equals(o2);
        assertEquals(expected, result);
    }

    @Test
    void testAddItemRequestLombokCoverage_Part1() {
        CartDTO.AddItemRequest dto1 = new CartDTO.AddItemRequest();
        dto1.setBookId(1L);
        dto1.setBookTitle("Title");
        dto1.setBookAuthor("Author");
        dto1.setPrice(10.0);
        dto1.setQuantity(2);

        CartDTO.AddItemRequest dto2 = new CartDTO.AddItemRequest(1L, "Title", "Author", 10.0, 2);

        assertEquals(1L, dto1.getBookId());
        assertEquals("Title", dto1.getBookTitle());
        assertEquals("Author", dto1.getBookAuthor());
        assertEquals(10.0, dto1.getPrice());
        assertEquals(2, dto1.getQuantity());

        // Equals
        assertEquality(dto1, dto1, true);
        assertEquality(dto1, dto2, true);
        assertEquality(dto1, null, false);
        assertEquality(dto1, new Object(), false);
        
        // canEqual
        assertTrue(dto1.canEqual(dto2));
        assertFalse(dto1.canEqual(new Object()));
    }

    @Test
    void testAddItemRequestLombokCoverage_Part2() {
        CartDTO.AddItemRequest dto1 = new CartDTO.AddItemRequest(1L, "Title", "Author", 10.0, 2);
        CartDTO.AddItemRequest dtoNull1 = new CartDTO.AddItemRequest();
        CartDTO.AddItemRequest dtoNull2 = new CartDTO.AddItemRequest();

        // Null checks
        assertEquality(dtoNull1, dtoNull2, true);
        assertEquality(dto1, dtoNull1, false);
        assertEquality(dtoNull1, dto1, false);

        // Individual field diffs
        assertEquality(dto1, CartDTO.AddItemRequest.builder().bookId(2L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).build(), false);
        assertEquality(dto1, CartDTO.AddItemRequest.builder().bookId(1L).bookTitle("T2").bookAuthor("Author").price(10.0).quantity(2).build(), false);
        assertEquality(dto1, CartDTO.AddItemRequest.builder().bookId(1L).bookTitle("Title").bookAuthor("A2").price(10.0).quantity(2).build(), false);
        assertEquality(dto1, CartDTO.AddItemRequest.builder().bookId(1L).bookTitle("Title").bookAuthor("Author").price(99.0).quantity(2).build(), false);
        assertEquality(dto1, CartDTO.AddItemRequest.builder().bookId(1L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(99).build(), false);

        assertNotNull(CartDTO.AddItemRequest.builder().bookId(1L).toString());
        assertEquals(dto1.hashCode(), new CartDTO.AddItemRequest(1L, "Title", "Author", 10.0, 2).hashCode());
        assertNotEquals(dto1.hashCode(), dtoNull1.hashCode());
        assertNotNull(dto1.toString());
        assertNotNull(dtoNull1.toString());
    }

    @Test
    void testUpdateQuantityRequestLombokCoverage() {
        CartDTO.UpdateQuantityRequest dto1 = new CartDTO.UpdateQuantityRequest();
        dto1.setQuantity(5);
        CartDTO.UpdateQuantityRequest dto2 = new CartDTO.UpdateQuantityRequest(5);
        CartDTO.UpdateQuantityRequest dtoNull1 = new CartDTO.UpdateQuantityRequest();
        CartDTO.UpdateQuantityRequest dtoNull2 = new CartDTO.UpdateQuantityRequest();

        assertEquals(5, dto1.getQuantity());
        assertEquality(dto1, dto2, true);
        assertEquality(dto1, null, false);
        assertEquality(dto1, new Object(), false);
        assertEquality(dtoNull1, dtoNull2, true);
        assertEquality(dto1, dtoNull1, false);
        assertEquality(dto1, new CartDTO.UpdateQuantityRequest(99), false);

        assertEquals(dto1.hashCode(), dto2.hashCode());
        assertNotEquals(dto1.hashCode(), dtoNull1.hashCode());
        assertNotNull(dto1.toString());
        assertTrue(dto1.canEqual(dto2));
        assertFalse(dto1.canEqual(new Object()));
    }

    @Test
    void testCartItemResponseLombokCoverage_Part1() {
        CartDTO.CartItemResponse dto1 = new CartDTO.CartItemResponse();
        dto1.setItemId(1L);
        dto1.setBookId(10L);
        dto1.setBookTitle("Title");
        dto1.setBookAuthor("Author");
        dto1.setPrice(10.0);
        dto1.setQuantity(2);
        dto1.setSubtotal(20.0);

        CartDTO.CartItemResponse dto2 = new CartDTO.CartItemResponse(1L, 10L, "Title", "Author", 10.0, 2, 20.0);
        
        assertEquals(1L, dto1.getItemId());
        assertEquals(10L, dto1.getBookId());
        assertEquals("Title", dto1.getBookTitle());
        assertEquals("Author", dto1.getBookAuthor());
        assertEquals(10.0, dto1.getPrice());
        assertEquals(2, dto1.getQuantity());
        assertEquals(20.0, dto1.getSubtotal());

        assertEquality(dto1, dto1, true);
        assertEquality(dto1, dto2, true);
        assertEquality(dto1, null, false);
        assertEquality(dto1, new Object(), false);
        
        assertTrue(dto1.canEqual(dto2));
        assertFalse(dto1.canEqual(new Object()));
    }

    @Test
    void testCartItemResponseLombokCoverage_Part2() {
        CartDTO.CartItemResponse dto1 = new CartDTO.CartItemResponse(1L, 10L, "Title", "Author", 10.0, 2, 20.0);
        CartDTO.CartItemResponse dtoNull1 = new CartDTO.CartItemResponse();
        CartDTO.CartItemResponse dtoNull2 = new CartDTO.CartItemResponse();

        assertEquality(dtoNull1, dtoNull2, true);
        assertEquality(dto1, dtoNull1, false);
        assertEquality(dtoNull1, dto1, false);

        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(2L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(99L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(10L).bookTitle("T2").bookAuthor("Author").price(10.0).quantity(2).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("A2").price(10.0).quantity(2).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(99.0).quantity(2).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(99).subtotal(20.0).build(), false);
        assertEquality(dto1, CartDTO.CartItemResponse.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).subtotal(99.0).build(), false);

        assertNotNull(CartDTO.CartItemResponse.builder().itemId(1L).toString());
        assertEquals(dto1.hashCode(), new CartDTO.CartItemResponse(1L, 10L, "Title", "Author", 10.0, 2, 20.0).hashCode());
        assertNotNull(dto1.toString());
    }

    @Test
    void testCartResponseLombokCoverage_Part1() {
        List<CartDTO.CartItemResponse> items = new ArrayList<>();
        CartDTO.CartResponse dto1 = new CartDTO.CartResponse();
        dto1.setCartId(1L);
        dto1.setUserId(10L);
        dto1.setItems(items);
        dto1.setTotalPrice(10.0);
        dto1.setTotalItems(2);

        CartDTO.CartResponse dto2 = new CartDTO.CartResponse(1L, 10L, items, 10.0, 2);
        
        assertEquals(1L, dto1.getCartId());
        assertEquals(10L, dto1.getUserId());
        assertEquals(items, dto1.getItems());
        assertEquals(10.0, dto1.getTotalPrice());
        assertEquals(2, dto1.getTotalItems());

        assertEquality(dto1, dto1, true);
        assertEquality(dto1, dto2, true);
        assertEquality(dto1, null, false);
        assertEquality(dto1, new Object(), false);
        
        assertTrue(dto1.canEqual(dto2));
        assertFalse(dto1.canEqual(new Object()));
    }

    @Test
    void testCartResponseLombokCoverage_Part2() {
        List<CartDTO.CartItemResponse> items = new ArrayList<>();
        CartDTO.CartResponse dto1 = new CartDTO.CartResponse(1L, 10L, items, 10.0, 2);
        CartDTO.CartResponse dtoNull1 = new CartDTO.CartResponse();
        CartDTO.CartResponse dtoNull2 = new CartDTO.CartResponse();

        assertEquality(dtoNull1, dtoNull2, true);
        assertEquality(dto1, dtoNull1, false);
        assertEquality(dtoNull1, dto1, false);

        assertEquality(dto1, CartDTO.CartResponse.builder().cartId(2L).userId(10L).items(items).totalPrice(10.0).totalItems(2).build(), false);
        assertEquality(dto1, CartDTO.CartResponse.builder().cartId(1L).userId(99L).items(items).totalPrice(10.0).totalItems(2).build(), false);
        assertEquality(dto1, CartDTO.CartResponse.builder().cartId(1L).userId(10L).items(new ArrayList<>(List.of(new CartDTO.CartItemResponse()))).totalPrice(10.0).totalItems(2).build(), false);
        assertEquality(dto1, CartDTO.CartResponse.builder().cartId(1L).userId(10L).items(items).totalPrice(99.0).totalItems(2).build(), false);
        assertEquality(dto1, CartDTO.CartResponse.builder().cartId(1L).userId(10L).items(items).totalPrice(10.0).totalItems(99).build(), false);

        assertNotNull(CartDTO.CartResponse.builder().cartId(1L).toString());
        assertEquals(dto1.hashCode(), new CartDTO.CartResponse(1L, 10L, items, 10.0, 2).hashCode());
        assertNotNull(dto1.toString());
    }
}

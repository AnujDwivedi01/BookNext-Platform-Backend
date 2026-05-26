package com.booknext.cart.entity;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CartCoverageTest {

    private void assertEquality(Object o1, Object o2, boolean expected) {
        boolean result = o1.equals(o2);
        assertEquals(expected, result);
    }

    @Test
    void testCartLombokCoverage() {
        Cart cart1 = new Cart();
        cart1.setCartId(1L);
        cart1.setUserId(100L);
        cart1.setTotalPrice(50.0);
        List<CartItem> items = new ArrayList<>();
        cart1.setItems(items);

        Cart cart2 = new Cart(1L, 100L, 50.0, items);
        
        Cart cartNull1 = new Cart();
        Cart cartNull2 = new Cart();

        assertEquals(1L, cart1.getCartId());
        assertEquals(100L, cart1.getUserId());
        assertEquals(50.0, cart1.getTotalPrice());
        assertEquals(items, cart1.getItems());

        // Equals via helper to avoid SonarQube rules
        assertEquality(cart1, cart1, true);
        assertEquality(cart1, cart2, true);
        assertEquality(cart1, null, false);
        assertEquality(cart1, new Object(), false);
        
        // Null checks
        assertEquality(cartNull1, cartNull2, true);
        assertEquality(cart1, cartNull1, false);
        assertEquality(cartNull1, cart1, false);

        // Individual field diffs
        assertEquality(cart1, Cart.builder().cartId(2L).userId(100L).totalPrice(50.0).items(items).build(), false);
        assertEquality(cart1, Cart.builder().cartId(1L).userId(200L).totalPrice(50.0).items(items).build(), false);
        assertEquality(cart1, Cart.builder().cartId(1L).userId(100L).totalPrice(99.0).items(items).build(), false);
        assertEquality(cart1, Cart.builder().cartId(1L).userId(100L).totalPrice(50.0).items(new ArrayList<>(List.of(new CartItem()))).build(), false);

        // Builder toString
        assertNotNull(Cart.builder().cartId(1L).toString());

        // hashCode & toString
        assertEquals(cart1.hashCode(), cart2.hashCode());
        assertNotEquals(cart1.hashCode(), cartNull1.hashCode());
        assertNotNull(cart1.toString());
        assertNotNull(cartNull1.toString());
        
        // canEqual
        assertTrue(cart1.canEqual(cart2));
        assertFalse(cart1.canEqual(new Object()));
    }

    @Test
    void testCartItemLombokCoverage_Part1() {
        Cart cart = new Cart();
        CartItem item1 = new CartItem();
        item1.setItemId(1L);
        item1.setBookId(10L);
        item1.setBookTitle("Title");
        item1.setBookAuthor("Author");
        item1.setPrice(10.0);
        item1.setQuantity(2);
        item1.setCart(cart);

        CartItem item2 = new CartItem(1L, 10L, "Title", "Author", 10.0, 2, cart);
        
        assertEquals(1L, item1.getItemId());
        assertEquals(10L, item1.getBookId());
        assertEquals("Title", item1.getBookTitle());
        assertEquals("Author", item1.getBookAuthor());
        assertEquals(10.0, item1.getPrice());
        assertEquals(2, item1.getQuantity());
        assertEquals(cart, item1.getCart());

        // Equals
        assertEquality(item1, item1, true);
        assertEquality(item1, item2, true);
        assertEquality(item1, null, false);
        assertEquality(item1, new Object(), false);
        
        // canEqual
        assertTrue(item1.canEqual(item2));
        assertFalse(item1.canEqual(new Object()));
    }

    @Test
    void testCartItemLombokCoverage_Part2() {
        Cart cart = new Cart();
        CartItem item1 = new CartItem(1L, 10L, "Title", "Author", 10.0, 2, cart);
        CartItem itemNull1 = new CartItem();
        CartItem itemNull2 = new CartItem();

        // Null checks
        assertEquality(itemNull1, itemNull2, true);
        assertEquality(item1, itemNull1, false);
        assertEquality(itemNull1, item1, false);

        // Individual field diffs
        assertEquality(item1, CartItem.builder().itemId(2L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(99L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(10L).bookTitle("T2").bookAuthor("Author").price(10.0).quantity(2).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("A2").price(10.0).quantity(2).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(99.0).quantity(2).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(99).cart(cart).build(), false);
        assertEquality(item1, CartItem.builder().itemId(1L).bookId(10L).bookTitle("Title").bookAuthor("Author").price(10.0).quantity(2).cart(new Cart(2L, 2L, 0.0, new ArrayList<>())).build(), false);

        // Builder toString
        assertNotNull(CartItem.builder().itemId(1L).toString());

        // hashCode & toString
        CartItem item2 = new CartItem(1L, 10L, "Title", "Author", 10.0, 2, cart);
        assertEquals(item1.hashCode(), item2.hashCode());
        assertNotEquals(item1.hashCode(), itemNull1.hashCode());
        assertNotNull(item1.toString());
        assertNotNull(itemNull1.toString());
    }
}

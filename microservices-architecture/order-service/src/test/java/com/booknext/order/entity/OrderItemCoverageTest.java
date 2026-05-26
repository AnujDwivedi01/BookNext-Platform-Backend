package com.booknext.order.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class OrderItemCoverageTest {

    @Test
    void accessors() {
        Order parent = Order.builder().orderId(1L).userId(2L).build();
        OrderItem item = OrderItem.builder()
                .itemId(10L).bookId(20L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(2).subtotal(2.0).order(parent)
                .build();
        assertSame(parent, item.getOrder());
        item.setOrder(null);
        assertNull(item.getOrder());

        OrderItem clone = OrderItem.builder()
                .itemId(10L).bookId(20L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(2).subtotal(2.0).build();
        clone.setBookTitle("x");
        assertEquals("x", clone.getBookTitle());
    }
}

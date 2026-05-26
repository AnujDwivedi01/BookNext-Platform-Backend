package com.booknext.order.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises Lombok-generated code on DTOs for coverage.
 */
class OrderDtoCoverageTest {

    @Test
    void placeOrderRequestAndNested() {
        OrderDTO.OrderItemRequest item = OrderDTO.OrderItemRequest.builder()
                .bookId(1L)
                .bookTitle("t")
                .bookAuthor("a")
                .price(1.0)
                .quantity(1)
                .build();
        OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                .fullName("f")
                .mobileNumber("m")
                .flatNumber("fl")
                .city("c")
                .pincode("p")
                .state("s")
                .modeOfPayment("COD")
                .userEmail("e@e.com")
                .items(List.of(item))
                .build();
        assertEquals("e@e.com", req.getUserEmail());
        assertEquals(1, req.getItems().size());

        OrderDTO.PlaceOrderRequest copy = new OrderDTO.PlaceOrderRequest(
                req.getFullName(), req.getMobileNumber(), req.getFlatNumber(),
                req.getCity(), req.getPincode(), req.getState(), req.getModeOfPayment(),
                req.getUserEmail(), req.getItems());
        assertEquals(req.getCity(), copy.getCity());

        OrderDTO.OrderItemRequest empty = new OrderDTO.OrderItemRequest();
        empty.setBookId(1L);
        empty.setBookTitle("t");
        empty.setBookAuthor("a");
        empty.setPrice(9.0);
        empty.setQuantity(2);
        assertEquals("t", empty.getBookTitle());
    }

    @Test
    void updateStatusRequest() {
        OrderDTO.UpdateStatusRequest u = new OrderDTO.UpdateStatusRequest("PLACED");
        assertEquals("PLACED", u.getStatus());
        OrderDTO.UpdateStatusRequest s = new OrderDTO.UpdateStatusRequest();
        s.setStatus("SHIPPED");
        assertEquals("SHIPPED", s.getStatus());
    }

    @Test
    void orderResponses() {
        OrderDTO.OrderItemResponse ir = OrderDTO.OrderItemResponse.builder()
                .itemId(1L).bookId(2L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(1).subtotal(1.0).build();
        OrderDTO.OrderResponse or = OrderDTO.OrderResponse.builder()
                .orderId(1L).userId(2L).fullName("f").mobileNumber("m")
                .flatNumber("fl").city("c").pincode("p").state("s")
                .modeOfPayment("UPI").orderStatus("PLACED").totalAmount(10.0)
                .orderDate(LocalDateTime.now())
                .items(List.of(ir))
                .build();
        assertNotNull(or.getItems());

        OrderDTO.OrderItemResponse irClone = OrderDTO.OrderItemResponse.builder()
                .itemId(1L).bookId(2L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(1).subtotal(1.0).build();
        assertEquals(or, or);
        assertEquals(ir, irClone);
        assertEquals(ir.hashCode(), irClone.hashCode());
        assertTrue(or.toString().contains("orderId"));
        assertTrue(ir.toString().contains("bookTitle"));
    }

    @Test
    void orderEmailRequest() {
        OrderEmailRequest.OrderItemInfo ii = OrderEmailRequest.OrderItemInfo.builder()
                .bookId(1L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(1).subtotal(1.0).build();
        OrderEmailRequest email = OrderEmailRequest.builder()
                .orderId(1L).fullName("f").mobileNumber("m")
                .flatNumber("fl").city("c").pincode("p").state("s")
                .modeOfPayment("WALLET").totalAmount(10.0)
                .orderDate(LocalDateTime.now())
                .userEmail("u@u.com")
                .items(List.of(ii))
                .build();
        assertEquals("u@u.com", email.getUserEmail());

        OrderEmailRequest.OrderItemInfo ii2 = OrderEmailRequest.OrderItemInfo.builder()
                .bookId(1L).bookTitle("t").bookAuthor("a")
                .price(1.0).quantity(1).subtotal(1.0).build();
        assertEquals(ii, ii2);
        assertEquals(ii.hashCode(), ii2.hashCode());
        assertTrue(email.toString().contains("userEmail"));

        OrderEmailRequest copy = new OrderEmailRequest(
                email.getOrderId(), email.getFullName(), email.getMobileNumber(),
                email.getFlatNumber(), email.getCity(), email.getPincode(), email.getState(),
                email.getModeOfPayment(), email.getTotalAmount(), email.getOrderDate(),
                email.getUserEmail(), email.getItems());
        assertEquals(email, copy);
        assertEquals(email.hashCode(), copy.hashCode());
        OrderEmailRequest b = OrderEmailRequest.builder()
                .orderId(email.getOrderId()).fullName("x").mobileNumber(email.getMobileNumber())
                .flatNumber(email.getFlatNumber()).city(email.getCity()).pincode(email.getPincode())
                .state(email.getState()).modeOfPayment(email.getModeOfPayment())
                .totalAmount(email.getTotalAmount()).orderDate(email.getOrderDate())
                .userEmail(email.getUserEmail()).items(email.getItems())
                .build();
        assertNotEquals(email, b);
    }
}

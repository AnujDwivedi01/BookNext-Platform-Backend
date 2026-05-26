package com.booknext.order.controller;

import com.booknext.order.dto.OrderDTO;
import com.booknext.order.service.OrderService;
import com.booknext.order.util.JwtUtil;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderService orderService;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private HttpServletRequest httpRequest;

    @InjectMocks
    private OrderController controller;

    private OrderDTO.PlaceOrderRequest placeReq() {
        OrderDTO.OrderItemRequest item = OrderDTO.OrderItemRequest.builder()
                .bookId(1L)
                .bookTitle("T")
                .bookAuthor("A")
                .price(10.0)
                .quantity(1)
                .build();
        return OrderDTO.PlaceOrderRequest.builder()
                .fullName("N")
                .mobileNumber("1")
                .flatNumber("f")
                .city("c")
                .pincode("p")
                .state("s")
                .modeOfPayment("COD")
                .items(List.of(item))
                .build();
    }

    @Test
    void placeOrder_overwritesUserEmailFromJwt() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer tok");
        when(jwtUtil.extractUserId("tok")).thenReturn(5L);
        when(jwtUtil.extractEmail("tok")).thenReturn("u@e.com");
        OrderDTO.OrderResponse resp = OrderDTO.OrderResponse.builder()
                .orderId(1L)
                .userId(5L)
                .orderStatus("PLACED")
                .build();
        when(orderService.placeOrder(eq(5L), any())).thenReturn(resp);

        OrderDTO.PlaceOrderRequest req = placeReq();
        ResponseEntity<OrderDTO.OrderResponse> out = controller.placeOrder(req, httpRequest);

        assertEquals("u@e.com", req.getUserEmail());
        assertEquals(1L, out.getBody().getOrderId());
    }

    @Test
    void getMyOrders_delegates() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(3L);
        when(orderService.getOrdersByUser(3L)).thenReturn(List.of());

        assertTrue(controller.getMyOrders(httpRequest).getBody().isEmpty());
    }

    @Test
    void getOrderById_forbiddenWhenDifferentUser() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        OrderDTO.OrderResponse order = OrderDTO.OrderResponse.builder().orderId(9L).userId(2L).build();
        when(orderService.getOrderById(9L)).thenReturn(order);

        ResponseEntity<OrderDTO.OrderResponse> res = controller.getOrderById(9L, httpRequest);
        assertEquals(403, res.getStatusCode().value());
    }

    @Test
    void getOrderById_okWhenSameUser() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(2L);
        OrderDTO.OrderResponse order = OrderDTO.OrderResponse.builder().orderId(9L).userId(2L).build();
        when(orderService.getOrderById(9L)).thenReturn(order);

        assertEquals(200, controller.getOrderById(9L, httpRequest).getStatusCode().value());
    }

    @Test
    void cancelOrder_delegates() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(1L);
        when(orderService.cancelOrder(5L, 1L))
                .thenReturn(OrderDTO.OrderResponse.builder().orderId(5L).build());

        assertEquals(5L, controller.cancelOrder(5L, httpRequest).getBody().getOrderId());
    }

    @Test
    void getAllOrders_delegates() {
        when(orderService.getAllOrders()).thenReturn(List.of());
        assertTrue(controller.getAllOrders().getBody().isEmpty());
    }

    @Test
    void updateStatus_delegates() {
        when(orderService.updateStatus(1L, "CONFIRMED"))
                .thenReturn(OrderDTO.OrderResponse.builder().orderStatus("CONFIRMED").build());
        assertEquals("CONFIRMED", controller.updateStatus(1L, "CONFIRMED").getBody().getOrderStatus());
    }

    @Test
    void deleteOrder_returnsNoContent() {
        doNothing().when(orderService).deleteOrder(1L);
        ResponseEntity<Void> res = controller.deleteOrder(1L);
        assertEquals(HttpStatus.NO_CONTENT, res.getStatusCode());
    }

    @Test
    void placeOrder_throwsWhenAuthMissing() {
        when(httpRequest.getHeader("Authorization")).thenReturn(null);
        assertThrows(RuntimeException.class, () -> controller.placeOrder(placeReq(), httpRequest));
    }

    @Test
    void placeOrder_setsNullEmailWhenJwtSubjectUnreadable() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer tok");
        when(jwtUtil.extractUserId("tok")).thenReturn(5L);
        when(jwtUtil.extractEmail("tok")).thenThrow(new RuntimeException("bad jwt"));
        when(orderService.placeOrder(eq(5L), any())).thenAnswer(inv -> {
            OrderDTO.PlaceOrderRequest r = inv.getArgument(1);
            assertEquals(null, r.getUserEmail());
            return OrderDTO.OrderResponse.builder().orderId(1L).build();
        });

        ResponseEntity<OrderDTO.OrderResponse> out =
                controller.placeOrder(placeReq(), httpRequest);

        assertEquals(1L, out.getBody().getOrderId());
    }

    @Test
    void extractUserId_throwsWhenClaimMissing() {
        when(httpRequest.getHeader("Authorization")).thenReturn("Bearer t");
        when(jwtUtil.extractUserId("t")).thenReturn(null);

        assertThrows(RuntimeException.class, () -> controller.getMyOrders(httpRequest));
    }
}

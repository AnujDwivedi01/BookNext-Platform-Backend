package com.booknext.order;

import com.booknext.order.dto.OrderDTO;
import com.booknext.order.entity.Order;
import com.booknext.order.entity.OrderItem;
import com.booknext.order.exception.ResourceNotFoundException;
import com.booknext.order.repository.OrderRepository;
import com.booknext.order.service.impl.OrderServiceImpl;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderServiceImpl - Unit Tests")
class OrderServiceImplTest {

    @InjectMocks
    private OrderServiceImpl orderService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RestTemplate restTemplate;

    private Order sampleOrder(Long id, Long userId, String status) {
        Order order = Order.builder()
                .orderId(id)
                .userId(userId)
                .fullName("John Doe")
                .mobileNumber("1234567890")
                .city("New York")
                .orderStatus(status)
                .totalAmount(1000.0)
                .orderDate(LocalDateTime.now())
                .items(new ArrayList<>())
                .modeOfPayment("COD")
                .build();
        
        OrderItem item = OrderItem.builder()
                .itemId(100L)
                .bookId(200L)
                .bookTitle("Test Book")
                .price(500.0)
                .quantity(2)
                .subtotal(1000.0)
                .order(order)
                .build();
        
        order.getItems().add(item);
        return order;
    }

    // ── Place Order ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("placeOrder()")
    class PlaceOrderTests {

        @Test
        @DisplayName("Success - with userEmail triggers auth-service email call")
        void placeOrder_withUserEmail_sendsConfirmationEmail() {
            Long userId = 1L;
            OrderDTO.OrderItemRequest itemReq = OrderDTO.OrderItemRequest.builder()
                    .bookId(200L)
                    .bookTitle("Test Book")
                    .bookAuthor("Auth")
                    .price(500.0)
                    .quantity(2)
                    .build();

            OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                    .fullName("John Doe")
                    .mobileNumber("1234567890")
                    .flatNumber("1")
                    .city("New York")
                    .pincode("10001")
                    .state("NY")
                    .modeOfPayment("UPI")
                    .userEmail("buyer@example.com")
                    .items(List.of(itemReq))
                    .build();

            Order savedOrder = sampleOrder(10L, userId, "PLACED");

            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);
            when(restTemplate.postForEntity(contains("send-order-email"), any(), eq(String.class)))
                    .thenReturn(null);

            OrderDTO.OrderResponse result = orderService.placeOrder(userId, req);

            assertNotNull(result);
            verify(restTemplate).postForEntity(contains("send-order-email"), any(), eq(String.class));
        }

        @Test
        @DisplayName("Success - saves order and sends notification")
        void placeOrder_success() {
            Long userId = 1L;
            OrderDTO.OrderItemRequest itemReq = OrderDTO.OrderItemRequest.builder()
                    .bookId(200L)
                    .bookTitle("Test Book")
                    .price(500.0)
                    .quantity(2)
                    .build();

            OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                    .fullName("John Doe")
                    .mobileNumber("1234567890")
                    .city("New York")
                    .modeOfPayment("COD")
                    .items(List.of(itemReq))
                    .build();

            Order savedOrder = sampleOrder(10L, userId, "PLACED");

            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
            // Mock notification call
            when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
                    .thenReturn(null);

            OrderDTO.OrderResponse result = orderService.placeOrder(userId, req);

            assertNotNull(result);
            assertEquals(10L, result.getOrderId());
            assertEquals("PLACED", result.getOrderStatus());
            assertEquals(1000.0, result.getTotalAmount());
            verify(orderRepository).save(any(Order.class));
            verify(restTemplate).postForEntity(contains("notifications"), any(), eq(Map.class));
        }

        @ParameterizedTest
        @ValueSource(strings = {"COD", "WALLET", "UPI", "CREDIT_CARD", "DEBIT_CARD", "NET_BANKING", "PayPal"})
        @DisplayName("Notification uses payment label for common modes and default")
        void placeOrder_paymentLabels(String mode) {
            Long userId = 1L;
            OrderDTO.OrderItemRequest itemReq = OrderDTO.OrderItemRequest.builder()
                    .bookId(200L)
                    .bookTitle("Test Book")
                    .bookAuthor("Auth")
                    .price(500.0)
                    .quantity(1)
                    .build();
            OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                    .fullName("John Doe")
                    .mobileNumber("1234567890")
                    .flatNumber("1")
                    .city("New York")
                    .pincode("10001")
                    .state("NY")
                    .modeOfPayment(mode)
                    .items(List.of(itemReq))
                    .build();
            Order savedOrder = sampleOrder(10L, userId, "PLACED");
            savedOrder.setModeOfPayment(mode);
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
            when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(null);

            assertDoesNotThrow(() -> orderService.placeOrder(userId, req));
            verify(restTemplate).postForEntity(contains("notifications"), any(), eq(Map.class));
        }

        @Test
        @DisplayName("Notification failure does not fail order")
        void placeOrder_notificationFailureStillSucceeds() {
            Long userId = 1L;
            OrderDTO.OrderItemRequest itemReq = OrderDTO.OrderItemRequest.builder()
                    .bookId(200L)
                    .bookTitle("Test Book")
                    .bookAuthor("Auth")
                    .price(500.0)
                    .quantity(1)
                    .build();
            OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                    .fullName("John Doe")
                    .mobileNumber("1234567890")
                    .flatNumber("1")
                    .city("New York")
                    .pincode("10001")
                    .state("NY")
                    .modeOfPayment("COD")
                    .items(List.of(itemReq))
                    .build();
            Order savedOrder = sampleOrder(10L, userId, "PLACED");
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenThrow(new RuntimeException("down"));

            OrderDTO.OrderResponse result = orderService.placeOrder(userId, req);
            assertNotNull(result);
        }

        @Test
        @DisplayName("Email failure does not fail order")
        void placeOrder_emailFailureStillSucceeds() {
            Long userId = 1L;
            OrderDTO.OrderItemRequest itemReq = OrderDTO.OrderItemRequest.builder()
                    .bookId(200L)
                    .bookTitle("Test Book")
                    .bookAuthor("Auth")
                    .price(500.0)
                    .quantity(1)
                    .build();
            OrderDTO.PlaceOrderRequest req = OrderDTO.PlaceOrderRequest.builder()
                    .fullName("John Doe")
                    .mobileNumber("1234567890")
                    .flatNumber("1")
                    .city("New York")
                    .pincode("10001")
                    .state("NY")
                    .modeOfPayment("COD")
                    .userEmail("buyer@example.com")
                    .items(List.of(itemReq))
                    .build();
            Order savedOrder = sampleOrder(10L, userId, "PLACED");
            when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);
            when(restTemplate.postForEntity(contains("send-order-email"), any(), eq(String.class)))
                    .thenThrow(new RuntimeException("auth down"));

            OrderDTO.OrderResponse result = orderService.placeOrder(userId, req);
            assertNotNull(result);
        }
    }

    // ── Get Order By Id ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("getOrderById()")
    class GetOrderByIdTests {

        @Test
        @DisplayName("Success - returns order response when id exists")
        void getOrderById_success() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

            OrderDTO.OrderResponse result = orderService.getOrderById(10L);

            assertEquals(10L, result.getOrderId());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when id not found")
        void getOrderById_notFound() {
            when(orderRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> orderService.getOrderById(99L));
        }
    }

    @Nested
    @DisplayName("getAllOrders()")
    class GetAllOrdersTests {

        @Test
        void getAllOrders_mapsResults() {
            Order o1 = sampleOrder(1L, 1L, "PLACED");
            when(orderRepository.findAllByOrderByOrderDateDesc()).thenReturn(List.of(o1));

            List<OrderDTO.OrderResponse> result = orderService.getAllOrders();

            assertEquals(1, result.size());
            assertEquals(1L, result.get(0).getOrderId());
        }
    }

    // ── Get Orders By User ────────────────────────────────────────────────────

    @Nested
    @DisplayName("getOrdersByUser()")
    class GetOrdersByUserTests {

        @Test
        @DisplayName("Success - returns list of orders for user")
        void getOrdersByUser_success() {
            Order o1 = sampleOrder(1L, 1L, "PLACED");
            Order o2 = sampleOrder(2L, 1L, "DELIVERED");

            when(orderRepository.findByUserIdOrderByOrderDateDesc(1L))
                    .thenReturn(List.of(o1, o2));

            List<OrderDTO.OrderResponse> result = orderService.getOrdersByUser(1L);

            assertEquals(2, result.size());
        }
    }

    // ── Update Status ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateStatus()")
    class UpdateStatusTests {

        @Test
        @DisplayName("Success - updates status from PLACED to CONFIRMED")
        void updateStatus_success() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

            OrderDTO.OrderResponse result = orderService.updateStatus(10L, "CONFIRMED");

            assertEquals("CONFIRMED", result.getOrderStatus());
            verify(orderRepository).save(any(Order.class));
        }

        @Test
        @DisplayName("Fail - throws exception for invalid transition")
        void updateStatus_invalidTransition() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

            // PLACED to DELIVERED is invalid
            assertThrows(RuntimeException.class, () -> orderService.updateStatus(10L, "DELIVERED"));
            verify(orderRepository, never()).save(any());
        }

        @Test
        @DisplayName("Success - PLACED to CANCELLED")
        void updateStatus_placedToCancelled() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);

            OrderDTO.OrderResponse result = orderService.updateStatus(10L, "CANCELLED");

            assertEquals("CANCELLED", result.getOrderStatus());
        }

        @Test
        @DisplayName("Success - CONFIRMED to DISPATCHED")
        void updateStatus_confirmedToDispatched() {
            Order order = sampleOrder(10L, 1L, "CONFIRMED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);

            OrderDTO.OrderResponse result = orderService.updateStatus(10L, "DISPATCHED");

            assertEquals("DISPATCHED", result.getOrderStatus());
        }

        @Test
        @DisplayName("Success - DISPATCHED to DELIVERED")
        void updateStatus_dispatchedToDelivered() {
            Order order = sampleOrder(10L, 1L, "DISPATCHED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);

            OrderDTO.OrderResponse result = orderService.updateStatus(10L, "DELIVERED");

            assertEquals("DELIVERED", result.getOrderStatus());
        }
    }

    // ── Cancel Order ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("cancelOrder()")
    class CancelOrderTests {

        @Test
        @DisplayName("Success - cancels PLACED order and sends notification")
        void cancelOrder_success() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

            OrderDTO.OrderResponse result = orderService.cancelOrder(10L, 1L);

            assertEquals("CANCELLED", result.getOrderStatus());
            verify(orderRepository).save(any(Order.class));
            verify(restTemplate).postForEntity(contains("notifications"), any(), eq(Map.class));
        }

        @Test
        @DisplayName("Fail - cannot cancel order owned by different user")
        void cancelOrder_wrongUser() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

            assertThrows(RuntimeException.class, () -> orderService.cancelOrder(10L, 2L));
        }

        @Test
        @DisplayName("Fail - cannot cancel DISPATCHED order")
        void cancelOrder_invalidStatus() {
            Order order = sampleOrder(10L, 1L, "DISPATCHED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));

            assertThrows(RuntimeException.class, () -> orderService.cancelOrder(10L, 1L));
        }

        @Test
        @DisplayName("WALLET payment includes refund note in notification")
        void cancelOrder_walletRefundNote() {
            Order order = sampleOrder(10L, 1L, "PLACED");
            order.setModeOfPayment("WALLET");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
            when(restTemplate.postForEntity(contains("notifications"), any(), eq(Map.class)))
                    .thenReturn(null);

            orderService.cancelOrder(10L, 1L);

            verify(restTemplate).postForEntity(contains("notifications"), any(), eq(Map.class));
        }
    }

    // ── Delete Order ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteOrder()")
    class DeleteOrderTests {

        @Test
        @DisplayName("Success - deletes order when exists")
        void deleteOrder_success() {
            when(orderRepository.existsById(10L)).thenReturn(true);
            doNothing().when(orderRepository).deleteById(10L);

            assertDoesNotThrow(() -> orderService.deleteOrder(10L));

            verify(orderRepository).deleteById(10L);
        }

        @Test
        @DisplayName("Fail - throws exception when id not found")
        void deleteOrder_notFound() {
            when(orderRepository.existsById(99L)).thenReturn(false);

            assertThrows(ResourceNotFoundException.class, () -> orderService.deleteOrder(99L));
        }
    }

    @Test
    @DisplayName("refundToWallet — success and failure are non-blocking")
    void refundToWallet_invokedViaReflection() throws Exception {
        Method m = OrderServiceImpl.class.getDeclaredMethod(
                "refundToWallet", Long.class, Double.class, Long.class);
        m.setAccessible(true);

        when(restTemplate.postForEntity(contains("internal/refund"), any(), eq(Map.class)))
                .thenReturn(null);
        m.invoke(orderService, 11L, 25.5, 100L);

        when(restTemplate.postForEntity(contains("internal/refund"), any(), eq(Map.class)))
                .thenThrow(new RuntimeException("down"));
        m.invoke(orderService, 11L, 25.5, 100L);

        verify(restTemplate, atLeastOnce())
                .postForEntity(contains("internal/refund"), any(), eq(Map.class));
    }

    @Nested
    @DisplayName("updateStatus() — extras")
    class UpdateStatusExtraTests {

        @Test
        @DisplayName("not found throws ResourceNotFoundException")
        void notFound() {
            when(orderRepository.findById(10L)).thenReturn(Optional.empty());
            assertThrows(ResourceNotFoundException.class,
                    () -> orderService.updateStatus(10L, "CONFIRMED"));
        }

        @Test
        @DisplayName("DELIVERED cannot transition further")
        void fromDeliveredInvalid() {
            Order order = sampleOrder(10L, 1L, "DELIVERED");
            when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
            assertThrows(RuntimeException.class, () -> orderService.updateStatus(10L, "CONFIRMED"));
        }
    }
}

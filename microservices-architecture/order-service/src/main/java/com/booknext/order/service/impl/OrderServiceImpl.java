package com.booknext.order.service.impl;

import com.booknext.order.dto.OrderDTO;
import com.booknext.order.dto.OrderEmailRequest;
import com.booknext.order.entity.Order;
import com.booknext.order.entity.OrderItem;
import com.booknext.order.exception.ResourceNotFoundException;
import com.booknext.order.repository.OrderRepository;
import com.booknext.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;

    //  Direct port — no Eureka, no JWT needed (endpoint is permit-all internally)
    private static final String NOTIFICATION_URL = "http://localhost:8088/notifications";

    // Wallet internal refund endpoint (permit-all, no JWT needed)
    private static final String WALLET_INTERNAL_REFUND_URL = "http://localhost:8087/wallet/internal/refund";

    //  auth-service internal endpoint for sending order confirmation email
    private static final String AUTH_ORDER_EMAIL_URL = "http://localhost:8080/auth/internal/send-order-email";



    // ─── PLACE ORDER ──────────────────────────────────────────────────────────
    @Override
    @Transactional
    public OrderDTO.OrderResponse placeOrder(Long userId, OrderDTO.PlaceOrderRequest request) {

        List<OrderItem> items = request.getItems().stream()
                .map(i -> OrderItem.builder()
                        .bookId(i.getBookId())
                        .bookTitle(i.getBookTitle())
                        .bookAuthor(i.getBookAuthor())
                        .price(i.getPrice())
                        .quantity(i.getQuantity())
                        .subtotal(i.getPrice() * i.getQuantity())
                        .build())
                .collect(Collectors.toList());

        double total = items.stream()
                .mapToDouble(OrderItem::getSubtotal)
                .sum();

        Order order = Order.builder()
                .userId(userId)
                .fullName(request.getFullName())
                .mobileNumber(request.getMobileNumber())
                .flatNumber(request.getFlatNumber())
                .city(request.getCity())
                .pincode(request.getPincode())
                .state(request.getState())
                .modeOfPayment(request.getModeOfPayment())
                .orderStatus("PLACED")
                .totalAmount(total)
                .orderDate(LocalDateTime.now())
                .items(items)
                .build();

        items.forEach(item -> item.setOrder(order));
        Order saved = orderRepository.save(order);

        // ✅ Send in-app notification
        String bookList = saved.getItems().stream()
                .map(OrderItem::getBookTitle)
                .collect(Collectors.joining(", "));

        String paymentMode = buildPaymentLabel(saved.getModeOfPayment());

        sendNotification(
                userId.intValue(),
                "ORDER_PLACED",
                "🛒 Order #" + saved.getOrderId() + " placed! " +
                        "Books: " + bookList + " | ₹" + String.format("%.2f", saved.getTotalAmount()) +
                        " via " + paymentMode + ".");

        //  Send order confirmation email with 2 PDF attachments
        // The user email comes from the JWT claim passed in the request.
        // If userEmail is provided in request (see updated PlaceOrderRequest below),
        // we use it; otherwise we log a warning and skip.
        if (request.getUserEmail() != null && !request.getUserEmail().isBlank()) {
            sendOrderConfirmationEmail(saved, request.getUserEmail());
        } else {
            log.warn("⚠️ userEmail not provided in PlaceOrderRequest — skipping order email for orderId={}",
                    saved.getOrderId());
        }

        return mapToResponse(saved);
    }

    // ─── GET ORDER BY ID ──────────────────────────────────────────────────────
    @Override
    public OrderDTO.OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        return mapToResponse(order);
    }

    // ─── GET ORDERS BY USER ───────────────────────────────────────────────────
    @Override
    public List<OrderDTO.OrderResponse> getOrdersByUser(Long userId) {
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    // ─── GET ALL ORDERS (Admin) ───────────────────────────────────────────────
    @Override
    public List<OrderDTO.OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc()
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    // ─── UPDATE STATUS (Admin) ────────────────────────────────────────────────
    @Override
    @Transactional
    public OrderDTO.OrderResponse updateStatus(Long orderId, String status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        validateStatusTransition(order.getOrderStatus(), status);
        order.setOrderStatus(status);
        Order saved = orderRepository.save(order);

        sendNotification(
                saved.getUserId().intValue(),
                buildStatusType(status),
                buildStatusMessage(saved, status));

        return mapToResponse(saved);
    }

    // ─── CANCEL ORDER (Customer) ──────────────────────────────────────────────
    @Override
    @Transactional
    public OrderDTO.OrderResponse cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied: you can only cancel your own orders");
        }
        if (!"PLACED".equals(order.getOrderStatus())) {
            throw new RuntimeException("Only PLACED orders can be cancelled");
        }

        order.setOrderStatus("CANCELLED");
        Order saved = orderRepository.save(order);

        boolean isWalletPaid = "WALLET".equalsIgnoreCase(saved.getModeOfPayment());

        String refundNote = isWalletPaid
                ? " ₹" + String.format("%.2f", saved.getTotalAmount()) + " refunded to your wallet. 💰"
                : "";

        sendNotification(
                userId.intValue(),
                "ORDER_CANCELLED",
                "❌ Order #" + saved.getOrderId() + " cancelled." + refundNote);

        return mapToResponse(saved);
    }

    // ─── DELETE ORDER (Admin) ─────────────────────────────────────────────────
    @Override
    @Transactional
    public void deleteOrder(Long orderId) {
        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }
        orderRepository.deleteById(orderId);
    }

    // ─── EMAIL HELPER ─────────────────────────────────────────────────────────

    /**
     * Calls auth-service's internal endpoint to send order confirmation email
     * with 2 PDF attachments (order confirmation + payment invoice).
     * Non-blocking — failure is logged but does NOT roll back the order.
     */
    private void sendOrderConfirmationEmail(Order saved, String userEmail) {
        try {
            List<OrderEmailRequest.OrderItemInfo> itemInfos = saved.getItems().stream()
                    .map(item -> OrderEmailRequest.OrderItemInfo.builder()
                            .bookId(item.getBookId())
                            .bookTitle(item.getBookTitle())
                            .bookAuthor(item.getBookAuthor())
                            .price(item.getPrice())
                            .quantity(item.getQuantity())
                            .subtotal(item.getSubtotal())
                            .build())
                    .collect(Collectors.toList());

            OrderEmailRequest emailReq = OrderEmailRequest.builder()
                    .orderId(saved.getOrderId())
                    .fullName(saved.getFullName())
                    .mobileNumber(saved.getMobileNumber())
                    .flatNumber(saved.getFlatNumber())
                    .city(saved.getCity())
                    .pincode(saved.getPincode())
                    .state(saved.getState())
                    .modeOfPayment(saved.getModeOfPayment())
                    .totalAmount(saved.getTotalAmount())
                    .orderDate(saved.getOrderDate())
                    .userEmail(userEmail)
                    .items(itemInfos)
                    .build();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<OrderEmailRequest> entity = new HttpEntity<>(emailReq, headers);

            restTemplate.postForEntity(AUTH_ORDER_EMAIL_URL, entity, String.class);
            log.info("✅ Order confirmation email triggered → orderId={} email={}", saved.getOrderId(), userEmail);

        } catch (Exception e) {
            log.warn("⚠️ Order email failed (non-blocking) for orderId={}: {}", saved.getOrderId(), e.getMessage());
        }
    }

    // ─── WALLET REFUND HELPER ─────────────────────────────────────────────────
    private void refundToWallet(Long userId, Double amount, Long orderId) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("amount", amount);
            payload.put("description", "Refund for cancelled Order #" + orderId);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);
            restTemplate.postForEntity(WALLET_INTERNAL_REFUND_URL, request, Map.class);

            log.info("✅ Wallet refund issued → userId={} amount={} orderId={}", userId, amount, orderId);
        } catch (Exception e) {
            log.error("⚠️ Wallet refund FAILED for userId={} orderId={}: {}", userId, orderId, e.getMessage());
        }
    }

    // ─── NOTIFICATION HELPER ──────────────────────────────────────────────────
    private void sendNotification(int userId, String type, String message) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("userId", userId);
            payload.put("type", type);
            payload.put("message", message);
            restTemplate.postForEntity(NOTIFICATION_URL, payload, Map.class);
            log.info("✅ Notification sent → userId={} type={}", userId, type);
        } catch (Exception e) {
            log.warn("⚠️ Notification failed (non-blocking) userId={} type={}: {}",
                    userId, type, e.getMessage());
        }
    }

    private String buildPaymentLabel(String modeOfPayment) {
        return switch (modeOfPayment == null ? "" : modeOfPayment.toUpperCase()) {
            case "COD" -> "Cash on Delivery";
            case "WALLET" -> "Wallet";
            case "UPI" -> "UPI (Razorpay)";
            case "CREDIT_CARD" -> "Credit Card (Razorpay)";
            case "DEBIT_CARD" -> "Debit Card (Razorpay)";
            case "NET_BANKING" -> "Net Banking (Razorpay)";
            default -> modeOfPayment != null ? modeOfPayment : "Unknown";
        };
    }

    private String buildStatusType(String status) {
        return switch (status) {
            case "CONFIRMED" -> "ORDER_CONFIRMED";
            case "DISPATCHED" -> "ORDER_DISPATCHED";
            case "DELIVERED" -> "ORDER_DELIVERED";
            case "CANCELLED" -> "ORDER_CANCELLED";
            default -> "GENERAL";
        };
    }

    private String buildStatusMessage(Order order, String status) {
        String id = "#" + order.getOrderId();
        return switch (status) {
            case "CONFIRMED" ->
                "✅ Order " + id + " confirmed! Preparing your books for dispatch.";
            case "DISPATCHED" ->
                "🚚 Order " + id + " dispatched! On the way to " + order.getCity() + ".";
            case "DELIVERED" ->
                "📦 Order " + id + " delivered! Enjoy your books. Don't forget to leave a review!";
            case "CANCELLED" ->
                "❌ Order " + id + " was cancelled by admin.";
            default ->
                "Order " + id + " status updated to " + status + ".";
        };
    }

    // ─── STATUS VALIDATION ────────────────────────────────────────────────────
    private void validateStatusTransition(String current, String next) {
        boolean valid = switch (current) {
            case "PLACED" -> next.equals("CONFIRMED") || next.equals("CANCELLED");
            case "CONFIRMED" -> next.equals("DISPATCHED");
            case "DISPATCHED" -> next.equals("DELIVERED");
            default -> false;
        };
        if (!valid) {
            throw new RuntimeException("Invalid transition: " + current + " → " + next);
        }
    }

    // ─── MAPPER ───────────────────────────────────────────────────────────────
    private OrderDTO.OrderResponse mapToResponse(Order order) {
        List<OrderDTO.OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderDTO.OrderItemResponse.builder()
                        .itemId(item.getItemId())
                        .bookId(item.getBookId())
                        .bookTitle(item.getBookTitle())
                        .bookAuthor(item.getBookAuthor())
                        .price(item.getPrice())
                        .quantity(item.getQuantity())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderDTO.OrderResponse.builder()
                .orderId(order.getOrderId())
                .userId(order.getUserId())
                .fullName(order.getFullName())
                .mobileNumber(order.getMobileNumber())
                .flatNumber(order.getFlatNumber())
                .city(order.getCity())
                .pincode(order.getPincode())
                .state(order.getState())
                .modeOfPayment(order.getModeOfPayment())
                .orderStatus(order.getOrderStatus())
                .totalAmount(order.getTotalAmount())
                .orderDate(order.getOrderDate())
                .items(itemResponses)
                .build();
    }
}
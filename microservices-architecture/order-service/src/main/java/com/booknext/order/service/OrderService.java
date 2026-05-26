package com.booknext.order.service;

import com.booknext.order.dto.OrderDTO;

import java.util.List;

public interface OrderService {

    // Place a new order (COD or WALLET) for a user
    OrderDTO.OrderResponse placeOrder(Long userId, OrderDTO.PlaceOrderRequest request);

    // Get a single order by ID
    OrderDTO.OrderResponse getOrderById(Long orderId);

    // Get all orders for a user (order history)
    List<OrderDTO.OrderResponse> getOrdersByUser(Long userId);

    // Get all orders — admin only
    List<OrderDTO.OrderResponse> getAllOrders();

    // Update order status — admin only
    OrderDTO.OrderResponse updateStatus(Long orderId, String status);

    // Cancel an order — customer (only if PLACED)
    OrderDTO.OrderResponse cancelOrder(Long orderId, Long userId);

    // Delete an order — admin only
    void deleteOrder(Long orderId);
}
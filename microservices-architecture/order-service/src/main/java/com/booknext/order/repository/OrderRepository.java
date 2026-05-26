package com.booknext.order.repository;

import com.booknext.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // All orders for a specific user (order history)
    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);

    // All orders with a specific status (admin filtering)
    List<Order> findByOrderStatus(String status);

    // All orders ordered by date desc (admin view)
    List<Order> findAllByOrderByOrderDateDesc();
}
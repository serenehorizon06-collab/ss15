package com.rikkei.ss15.repository;

import com.rikkei.ss15.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByOrderUserIdAndProductIdAndOrderStatus(Long userId, Long productId, com.rikkei.ss15.entity.OrderStatus status);
}

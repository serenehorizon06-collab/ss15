package com.rikkei.ss15.dto.order;

import com.rikkei.ss15.dto.user.UserResponse;
import com.rikkei.ss15.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        UserResponse user,
        LocalDateTime createdDate,
        OrderStatus status,
        BigDecimal totalMoney,
        List<OrderItemResponse> items
) {
}

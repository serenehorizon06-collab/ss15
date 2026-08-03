package com.rikkei.ss15.dto.order;

import com.rikkei.ss15.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull OrderStatus status) {
}

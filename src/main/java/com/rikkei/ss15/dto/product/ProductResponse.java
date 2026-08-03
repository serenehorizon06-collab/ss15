package com.rikkei.ss15.dto.product;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String size,
        String toppings
) {
}

package com.rikkei.ss15.dto.report;

import java.math.BigDecimal;

public record RevenueResponse(
        String type,
        BigDecimal totalRevenue
) {
}

package com.rikkei.ss15.dto.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record OrderRequest(
        @NotEmpty List<@Valid OrderItemRequest> items
) {
}

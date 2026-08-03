package com.rikkei.ss15.dto.review;

import com.rikkei.ss15.dto.user.UserResponse;
import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        UserResponse user,
        Long productId,
        Integer rating,
        String comment,
        LocalDateTime createdDate
) {
}

package com.rikkei.ss15.dto.user;

import com.rikkei.ss15.entity.Role;

public record UserResponse(
        Long id,
        String phone,
        String email,
        Role role
) {
}

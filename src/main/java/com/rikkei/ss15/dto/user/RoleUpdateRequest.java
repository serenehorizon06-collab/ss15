package com.rikkei.ss15.dto.user;

import com.rikkei.ss15.entity.Role;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(@NotNull Role role) {
}

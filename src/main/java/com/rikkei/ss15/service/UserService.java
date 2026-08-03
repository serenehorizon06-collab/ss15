package com.rikkei.ss15.service;

import com.rikkei.ss15.dto.user.RoleUpdateRequest;
import com.rikkei.ss15.dto.user.UserResponse;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.exception.NotFoundException;
import com.rikkei.ss15.repository.UserRepository;
import com.rikkei.ss15.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public UserResponse me() {
        return AuthService.toUserResponse(currentUser());
    }

    @Transactional
    public UserResponse updateRole(Long id, RoleUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setRole(request.role());
        return AuthService.toUserResponse(userRepository.save(user));
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ((CustomUserDetails) authentication.getPrincipal()).user();
    }
}

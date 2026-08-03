package com.rikkei.ss15.service;

import com.rikkei.ss15.dto.auth.AuthResponse;
import com.rikkei.ss15.dto.auth.LoginRequest;
import com.rikkei.ss15.dto.auth.RefreshTokenRequest;
import com.rikkei.ss15.dto.auth.RegisterRequest;
import com.rikkei.ss15.dto.user.UserResponse;
import com.rikkei.ss15.entity.Role;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.exception.ConflictException;
import com.rikkei.ss15.exception.UnauthorizedException;
import com.rikkei.ss15.repository.UserRepository;
import com.rikkei.ss15.security.CustomUserDetails;
import com.rikkei.ss15.security.CustomUserDetailsService;
import com.rikkei.ss15.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email already exists");
        }
        if (userRepository.existsByPhone(request.phone())) {
            throw new ConflictException("Phone already exists");
        }
        User user = new User();
        user.setPhone(request.phone());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.CUSTOMER);
        return toUserResponse(userRepository.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password");
        }
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return new AuthResponse(jwtService.generateAccessToken(user), jwtService.generateRefreshToken(user));
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        String email;
        try {
            email = jwtService.extractUsername(request.refreshToken());
        } catch (RuntimeException ex) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        if (!jwtService.isValidRefreshToken(request.refreshToken(), userDetails)) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        User user = ((CustomUserDetails) userDetails).user();
        return new AuthResponse(jwtService.generateAccessToken(user), request.refreshToken());
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getPhone(), user.getEmail(), user.getRole());
    }
}

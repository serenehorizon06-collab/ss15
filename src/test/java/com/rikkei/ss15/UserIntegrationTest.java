package com.rikkei.ss15;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkei.ss15.entity.Role;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.repository.OrderItemRepository;
import com.rikkei.ss15.repository.OrderRepository;
import com.rikkei.ss15.repository.ProductRepository;
import com.rikkei.ss15.repository.ReviewRepository;
import com.rikkei.ss15.repository.UserRepository;
import com.rikkei.ss15.security.JwtService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    OrderItemRepository orderItemRepository;

    @Autowired
    ReviewRepository reviewRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    JwtService jwtService;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void adminCanUpdateUserRole() throws Exception {
        String adminToken = token("admin-users@example.com", Role.ADMIN);
        User target = savedUser("target-users@example.com", Role.CUSTOMER);

        mockMvc.perform(put("/api/users/{id}/role", target.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "role", "STAFF",
                                "password", "should-be-ignored"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STAFF"))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(userRepository.findById(target.getId()).orElseThrow().getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    void staffCustomerAndAnonymousCannotUpdateRole() throws Exception {
        User target = savedUser("target-denied@example.com", Role.CUSTOMER);

        mockMvc.perform(put("/api/users/{id}/role", target.getId())
                        .header("Authorization", bearer(token("staff-users@example.com", Role.STAFF)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "ADMIN"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/users/{id}/role", target.getId())
                        .header("Authorization", bearer(token("customer-users@example.com", Role.CUSTOMER)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "ADMIN"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/users/{id}/role", target.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "ADMIN"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void notFoundAndInvalidRoleAreHandled() throws Exception {
        String adminToken = token("admin-invalid-role@example.com", Role.ADMIN);

        mockMvc.perform(put("/api/users/99999/role")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", "STAFF"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/users/1/role")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"SUPER_ADMIN\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void meReturnsCurrentUserWithoutPassword() throws Exception {
        String customerToken = token("me-users@example.com", Role.CUSTOMER);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me-users@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    private String token(String email, Role role) {
        return jwtService.generateAccessToken(savedUser(email, role));
    }

    private User savedUser(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPhone("09" + String.format("%08d", Math.floorMod(email.hashCode(), 100_000_000)));
        user.setPassword(passwordEncoder.encode("12345678"));
        user.setRole(role);
        return userRepository.save(user);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}

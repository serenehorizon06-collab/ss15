package com.rikkei.ss15;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkei.ss15.entity.OrderStatus;
import com.rikkei.ss15.entity.Product;
import com.rikkei.ss15.entity.Role;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.repository.OrderItemRepository;
import com.rikkei.ss15.repository.OrderRepository;
import com.rikkei.ss15.repository.ProductRepository;
import com.rikkei.ss15.repository.ReviewRepository;
import com.rikkei.ss15.repository.UserRepository;
import com.rikkei.ss15.security.JwtService;
import java.math.BigDecimal;
import java.util.List;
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
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderIntegrationTest {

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
    void customerCanPlaceOrderWithServerCalculatedTotalAndPriceSnapshot() throws Exception {
        Product product = savedProduct("Taro milk tea", "30000");
        String customerToken = token("order-customer@example.com", Role.CUSTOMER);

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.getId(), 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalMoney").value(60000.0))
                .andExpect(jsonPath("$.items[0].priceBuy").value(30000.0))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        product.setPrice(new BigDecimal("99000"));
        productRepository.save(product);
        assertThat(orderItemRepository.findAll().get(0).getPriceBuy()).isEqualByComparingTo("30000");
    }

    @Test
    void invalidProductOrQuantityDoesNotCreatePartialOrder() throws Exception {
        Product product = savedProduct("Thai tea", "25000");
        String customerToken = token("invalid-order@example.com", Role.CUSTOMER);

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("items", List.of(
                                Map.of("productId", product.getId(), "quantity", 1),
                                Map.of("productId", 99999, "quantity", 1))))))
                .andExpect(status().isNotFound());
        assertThat(orderRepository.count()).isZero();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.getId(), 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void usersSeeOnlyAllowedOrderViews() throws Exception {
        Product product = savedProduct("Chocolate milk tea", "40000");
        String customerToken = token("my-orders@example.com", Role.CUSTOMER);
        String otherCustomerToken = token("other-orders@example.com", Role.CUSTOMER);
        String staffToken = token("staff-orders@example.com", Role.STAFF);

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.getId(), 1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(otherCustomerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.getId(), 1)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/orders")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/orders")
                        .header("Authorization", bearer(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void staffAndAdminCanUpdateStatusButCustomerCannot() throws Exception {
        Product product = savedProduct("Jasmine milk tea", "30000");
        String customerToken = token("status-customer@example.com", Role.CUSTOMER);
        String staffToken = token("status-staff@example.com", Role.STAFF);
        String adminToken = token("status-admin@example.com", Role.ADMIN);

        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson(product.getId(), 1)))
                .andExpect(status().isCreated())
                .andReturn();
        Long orderId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/orders/{id}/status", orderId)
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", OrderStatus.CONFIRMED))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/orders/{id}/status", orderId)
                        .header("Authorization", bearer(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", OrderStatus.CONFIRMED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(put("/api/orders/{id}/status", orderId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", OrderStatus.COMPLETED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    private Product savedProduct(String name, String price) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Fresh tea");
        product.setPrice(new BigDecimal(price));
        product.setSize("M");
        product.setToppings("Pearl");
        return productRepository.save(product);
    }

    private String token(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPhone("09" + String.format("%08d", Math.floorMod(email.hashCode(), 100_000_000)));
        user.setPassword(passwordEncoder.encode("12345678"));
        user.setRole(role);
        return jwtService.generateAccessToken(userRepository.save(user));
    }

    private String orderJson(Long productId, int quantity) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("productId", productId, "quantity", quantity)),
                "totalMoney", "1",
                "userId", 999));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}

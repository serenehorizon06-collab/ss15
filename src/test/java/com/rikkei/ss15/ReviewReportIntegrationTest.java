package com.rikkei.ss15;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkei.ss15.entity.CustomerOrder;
import com.rikkei.ss15.entity.OrderItem;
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
class ReviewReportIntegrationTest {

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
    void customerWithCompletedPurchaseCanReviewAndReviewsArePublic() throws Exception {
        User customer = savedUser("review-customer@example.com", Role.CUSTOMER);
        Product product = savedProduct("Cheese foam tea", "45000");
        savedOrder(customer, product, OrderStatus.COMPLETED, "45000");

        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", bearer(jwtService.generateAccessToken(customer)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson(product.getId(), 5, "Great milk tea")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        mockMvc.perform(get("/api/products/{id}/reviews", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].comment").value("Great milk tea"))
                .andExpect(jsonPath("$[0].user.email").value("review-customer@example.com"));
    }

    @Test
    void customerWithoutOwnCompletedPurchaseCannotReview() throws Exception {
        User customer = savedUser("no-purchase@example.com", Role.CUSTOMER);
        User other = savedUser("other-purchase@example.com", Role.CUSTOMER);
        Product product = savedProduct("Winter melon tea", "30000");
        savedOrder(other, product, OrderStatus.COMPLETED, "30000");
        savedOrder(customer, product, OrderStatus.PENDING, "30000");

        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", bearer(jwtService.generateAccessToken(customer)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson(product.getId(), 5, "Should fail")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidRatingIsRejected() throws Exception {
        User customer = savedUser("invalid-rating@example.com", Role.CUSTOMER);
        Product product = savedProduct("Coffee milk tea", "35000");
        savedOrder(customer, product, OrderStatus.COMPLETED, "35000");

        mockMvc.perform(post("/api/reviews")
                        .header("Authorization", bearer(jwtService.generateAccessToken(customer)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson(product.getId(), 6, "Too much")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdminCanViewRevenueAndOnlyCompletedOrdersCount() throws Exception {
        User customer = savedUser("revenue-customer@example.com", Role.CUSTOMER);
        Product product = savedProduct("Revenue tea", "10000");
        savedOrder(customer, product, OrderStatus.COMPLETED, "10000");
        savedOrder(customer, product, OrderStatus.COMPLETED, "25000");
        savedOrder(customer, product, OrderStatus.PENDING, "99999");
        savedOrder(customer, product, OrderStatus.CANCELLED, "99999");

        mockMvc.perform(get("/api/reports/revenue?type=month")
                        .header("Authorization", bearer(token("admin-report@example.com", Role.ADMIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("month"))
                .andExpect(jsonPath("$.totalRevenue").value(35000.0));

        mockMvc.perform(get("/api/reports/revenue?type=month")
                        .header("Authorization", bearer(token("staff-report@example.com", Role.STAFF))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reports/revenue?type=month")
                        .header("Authorization", bearer(jwtService.generateAccessToken(customer))))
                .andExpect(status().isForbidden());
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

    private Product savedProduct(String name, String price) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Fresh tea");
        product.setPrice(new BigDecimal(price));
        product.setSize("M");
        product.setToppings("Pearl");
        return productRepository.save(product);
    }

    private CustomerOrder savedOrder(User user, Product product, OrderStatus status, String total) {
        CustomerOrder order = new CustomerOrder();
        order.setUser(user);
        order.setStatus(status);
        order.setTotalMoney(new BigDecimal(total));
        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setQuantity(1);
        item.setPriceBuy(product.getPrice());
        order.addItem(item);
        return orderRepository.save(order);
    }

    private String reviewJson(Long productId, int rating, String comment) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "productId", productId,
                "rating", rating,
                "comment", comment));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}

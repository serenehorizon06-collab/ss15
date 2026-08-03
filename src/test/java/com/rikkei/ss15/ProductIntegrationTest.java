package com.rikkei.ss15;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkei.ss15.entity.Product;
import com.rikkei.ss15.entity.Role;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.repository.ProductRepository;
import com.rikkei.ss15.repository.OrderItemRepository;
import com.rikkei.ss15.repository.OrderRepository;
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
class ProductIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    OrderItemRepository orderItemRepository;

    @Autowired
    ReviewRepository reviewRepository;

    @Autowired
    UserRepository userRepository;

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
    void getProductsAndDetailArePublic() throws Exception {
        Product product = savedProduct("Brown sugar milk tea", "M");

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Brown sugar milk tea"));

        mockMvc.perform(get("/api/products/{id}", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(product.getId()));
    }

    @Test
    void adminAndStaffCanCreateUpdateDeleteProducts() throws Exception {
        String adminToken = token("admin-product@example.com", Role.ADMIN);
        String staffToken = token("staff-product@example.com", Role.STAFF);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Matcha latte", "L", "32000")))
                .andExpect(status().isCreated());

        Product product = savedProduct("Oolong milk tea", "M");
        mockMvc.perform(put("/api/products/{id}", product.getId())
                        .header("Authorization", bearer(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Oolong milk tea updated", "M", "35000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Oolong milk tea updated"));

        mockMvc.perform(delete("/api/products/{id}", product.getId())
                        .header("Authorization", bearer(staffToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void customerAndAnonymousCannotMutateProducts() throws Exception {
        Product product = savedProduct("Classic milk tea", "M");
        String customerToken = token("customer-product@example.com", Role.CUSTOMER);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Denied", "M", "25000")))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/products/{id}", product.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Anonymous", "M", "25000")))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/products/{id}", product.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validationAndNotFoundAreHandled() throws Exception {
        String adminToken = token("admin-validation@example.com", Role.ADMIN);

        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("", "M", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists());

        mockMvc.perform(get("/api/products/99999"))
                .andExpect(status().isNotFound());
    }

    private Product savedProduct(String name, String size) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Fresh tea");
        product.setPrice(new BigDecimal("30000"));
        product.setSize(size);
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

    private String productJson(String name, String size, String price) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "name", name,
                "description", "Fresh tea",
                "price", price,
                "size", size,
                "toppings", "Pearl"));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}

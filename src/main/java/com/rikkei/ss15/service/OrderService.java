package com.rikkei.ss15.service;

import com.rikkei.ss15.dto.order.OrderItemResponse;
import com.rikkei.ss15.dto.order.OrderRequest;
import com.rikkei.ss15.dto.order.OrderResponse;
import com.rikkei.ss15.dto.order.OrderStatusRequest;
import com.rikkei.ss15.entity.CustomerOrder;
import com.rikkei.ss15.entity.OrderItem;
import com.rikkei.ss15.entity.OrderStatus;
import com.rikkei.ss15.entity.Product;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.exception.NotFoundException;
import com.rikkei.ss15.repository.OrderRepository;
import com.rikkei.ss15.security.CustomUserDetails;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    @Transactional
    public OrderResponse create(OrderRequest request) {
        User user = currentUser();
        CustomerOrder order = new CustomerOrder();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        BigDecimal total = BigDecimal.ZERO;

        for (var itemRequest : request.items()) {
            Product product = productService.findProduct(itemRequest.productId());
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(itemRequest.quantity());
            item.setPriceBuy(product.getPrice());
            order.addItem(item);
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(itemRequest.quantity())));
        }

        order.setTotalMoney(total);
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findMine() {
        return orderRepository.findByUserId(currentUser().getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return orderRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatusRequest request) {
        CustomerOrder order = findOrder(id);
        order.setStatus(request.status());
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public CustomerOrder findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order not found"));
    }

    public OrderResponse toResponse(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                AuthService.toUserResponse(order.getUser()),
                order.getCreatedDate(),
                order.getStatus(),
                order.getTotalMoney(),
                order.getItems().stream().map(this::toItemResponse).toList());
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        Product product = item.getProduct();
        return new OrderItemResponse(
                item.getId(),
                product.getId(),
                product.getName(),
                item.getQuantity(),
                item.getPriceBuy());
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ((CustomUserDetails) authentication.getPrincipal()).user();
    }
}

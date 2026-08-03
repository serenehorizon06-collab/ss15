package com.rikkei.ss15.service;

import com.rikkei.ss15.dto.review.ReviewRequest;
import com.rikkei.ss15.dto.review.ReviewResponse;
import com.rikkei.ss15.entity.OrderStatus;
import com.rikkei.ss15.entity.Product;
import com.rikkei.ss15.entity.Review;
import com.rikkei.ss15.entity.User;
import com.rikkei.ss15.exception.ForbiddenException;
import com.rikkei.ss15.repository.OrderItemRepository;
import com.rikkei.ss15.repository.ReviewRepository;
import com.rikkei.ss15.security.CustomUserDetails;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductService productService;
    private final OrderItemRepository orderItemRepository;

    @Transactional
    public ReviewResponse create(ReviewRequest request) {
        User user = currentUser();
        Product product = productService.findProduct(request.productId());
        boolean bought = orderItemRepository.existsByOrderUserIdAndProductIdAndOrderStatus(
                user.getId(), product.getId(), OrderStatus.COMPLETED);
        if (!bought) {
            throw new ForbiddenException("Only customers who bought the completed product can review it");
        }

        Review review = new Review();
        review.setUser(user);
        review.setProduct(product);
        review.setRating(request.rating());
        review.setComment(request.comment());
        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> findByProduct(Long productId) {
        productService.findProduct(productId);
        return reviewRepository.findByProductId(productId).stream()
                .map(this::toResponse)
                .toList();
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                AuthService.toUserResponse(review.getUser()),
                review.getProduct().getId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedDate());
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ((CustomUserDetails) authentication.getPrincipal()).user();
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Review;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.ReviewRepository;
import com.utecoffe.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    @Test
    void addReview_shouldRejectMissingOrderId() {
        User user = User.builder().id(1L).email("u@utecoffe.vn").build();
        Product product = Product.builder().id(10L).name("Espresso").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());

        ReviewRequest req = new ReviewRequest(10L, 999L, 5, "Great coffee");
        assertThrows(IllegalArgumentException.class, () -> reviewService.addReview(req, 1L));
    }

    @Test
    void addReview_shouldRejectGuestOrderOrNonCompletedOrder() {
        User user = User.builder().id(1L).email("u@utecoffe.vn").build();
        Product product = Product.builder().id(10L).name("Espresso").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        Order guestOrder = Order.builder().id(50L).user(null).status(OrderStatus.COMPLETED).build();
        when(orderRepository.findById(50L)).thenReturn(Optional.of(guestOrder));
        assertThrows(IllegalArgumentException.class,
                () -> reviewService.addReview(new ReviewRequest(10L, 50L, 5, "Nice"), 1L));

        Order pendingOrder = Order.builder().id(51L).user(user).status(OrderStatus.PENDING).build();
        when(orderRepository.findById(51L)).thenReturn(Optional.of(pendingOrder));
        assertThrows(IllegalStateException.class,
                () -> reviewService.addReview(new ReviewRequest(10L, 51L, 5, "Nice"), 1L));
    }

    @Test
    void addReview_shouldRejectDuplicateReviewViaExistsCheck() {
        User user = User.builder().id(1L).email("u@utecoffe.vn").build();
        Product product = Product.builder().id(10L).name("Espresso").build();
        Order completedOrder = Order.builder().id(52L).user(user).status(OrderStatus.COMPLETED).build();
        OrderItem item = OrderItem.builder().product(product).build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(orderRepository.findById(52L)).thenReturn(Optional.of(completedOrder));
        when(orderItemRepository.findByOrderId(52L)).thenReturn(List.of(item));
        when(reviewRepository.existsByUserIdAndProductIdAndOrderId(1L, 10L, 52L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> reviewService.addReview(new ReviewRequest(10L, 52L, 5, "Duplicate"), 1L));
    }

    @Test
    void addReview_shouldSanitizeHtmlAndSaveValidVerifiedReview() {
        User user = User.builder().id(1L).email("u@utecoffe.vn").build();
        Product product = Product.builder().id(10L).name("Espresso").build();
        Order completedOrder = Order.builder().id(53L).user(user).status(OrderStatus.COMPLETED).build();
        OrderItem item = OrderItem.builder().product(product).build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(orderRepository.findById(53L)).thenReturn(Optional.of(completedOrder));
        when(orderItemRepository.findByOrderId(53L)).thenReturn(List.of(item));
        when(reviewRepository.existsByUserIdAndProductIdAndOrderId(1L, 10L, 53L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        Review saved = reviewService.addReview(
                new ReviewRequest(10L, 53L, 5, "<b>Thơm</b> ngon đậm đà"), 1L);

        assertEquals("Thơm ngon đậm đà", saved.getComment());
        assertEquals(completedOrder, saved.getOrder());
    }
}

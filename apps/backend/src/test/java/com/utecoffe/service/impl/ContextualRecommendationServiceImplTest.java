package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ContextualRecommendationDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Review;
import com.utecoffe.entity.User;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.ReviewRepository;
import com.utecoffe.service.TasteProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContextualRecommendationServiceImplTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private TasteProfileService tasteProfileService;

    @InjectMocks
    private ContextualRecommendationServiceImpl service;

    @Test
    void recommendForContext_shouldUseFindAvailableWithCategoryAndIgnoreUnapprovedReviews() {
        Category cat = Category.builder().id(1L).slug("ca-phe").name("Cà phê").build();
        Product p1 = Product.builder().id(1L).name("Espresso Signature").category(cat).isAvailable(true).build();
        User u1 = User.builder().id(10L).email("u1@utecoffe.vn").build();
        Review unapproved = Review.builder().id(1L).user(u1).product(p1).rating(1).isApproved(false).build();

        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(p1));
        when(orderItemRepository.findAll()).thenReturn(List.of());
        when(reviewRepository.findAll()).thenReturn(List.of(unapproved));
        when(tasteProfileService.matchPalate(3.5, 3.5, 3.8, 2.5, 4.2, 100)).thenReturn(List.of());

        List<ContextualRecommendationDto> recs = service.recommendForContext(10L, 8, 5);

        assertEquals(1, recs.size());
        assertTrue(Double.isFinite(recs.get(0).getHybridCompositeScore()));
        verify(productRepository, never()).findByIsAvailableTrue();
    }

    @Test
    void staticHelpers_shouldHandleNullsSafely() {
        assertEquals(0.0, ContextualRecommendationServiceImpl.computeAdjustedCosineItemSim(null, 1L, null, null));
        assertEquals(0.5, ContextualRecommendationServiceImpl.computeCircadianFit(null, 12));
    }
}

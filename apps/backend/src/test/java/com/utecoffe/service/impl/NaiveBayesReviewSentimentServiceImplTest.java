package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ReviewSentimentNbDto;
import com.utecoffe.entity.Review;
import com.utecoffe.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NaiveBayesReviewSentimentServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;

    @InjectMocks
    private NaiveBayesReviewSentimentServiceImpl service;

    @Test
    void classifyCustomerReviews_shouldUseBoundedTop30ApprovedQuery() {
        Review approved = Review.builder().id(1L).rating(5).isApproved(true)
                .comment("Cà phê thơm ngon đậm vị").build();
        when(reviewRepository.findTop30ByIsApprovedTrueOrderByCreatedAtDesc())
                .thenReturn(List.of(approved));

        ReviewSentimentNbDto dto = service.classifyCustomerReviews();

        assertEquals(1, dto.getReviewsAnalyzed());
        assertEquals(1, dto.getPositiveCount());
        verify(reviewRepository, times(1)).findTop30ByIsApprovedTrueOrderByCreatedAtDesc();
        verify(reviewRepository, never()).findAll();
    }

    @Test
    void classifyVietnameseText_shouldHandleNullTextSafely() {
        var pred = NaiveBayesReviewSentimentServiceImpl.classifyVietnameseText(null, 1);
        assertEquals("CRITICAL_DEFECT", pred.label());
        assertTrue(Double.isFinite(pred.confidencePercent()));
    }
}

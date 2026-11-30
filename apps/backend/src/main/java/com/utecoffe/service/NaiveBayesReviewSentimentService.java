package com.utecoffe.service;

import com.utecoffe.dto.response.ReviewSentimentNbDto;

public interface NaiveBayesReviewSentimentService {
    ReviewSentimentNbDto classifyCustomerReviews();
}

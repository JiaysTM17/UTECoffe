package com.utecoffe.service;

import com.utecoffe.dto.response.ContextualRecommendationDto;

import java.util.List;

public interface ContextualRecommendationService {
    List<ContextualRecommendationDto> recommendForContext(Long userId, Integer hourOfDay, int limit);
}

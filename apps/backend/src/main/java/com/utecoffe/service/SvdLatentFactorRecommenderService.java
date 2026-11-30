package com.utecoffe.service;

import com.utecoffe.dto.response.LatentFactorRecommendationDto;

public interface SvdLatentFactorRecommenderService {
    LatentFactorRecommendationDto recommendViaAlsMatrixFactorization(Long userId, int limit);
}

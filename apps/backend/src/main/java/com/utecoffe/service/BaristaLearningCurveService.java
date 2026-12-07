package com.utecoffe.service;

import com.utecoffe.dto.response.BaristaLearningCurveDto;

public interface BaristaLearningCurveService {
    BaristaLearningCurveDto fitOnboardingLearningCurve(Long storeId, double targetPrepMinutes);
}

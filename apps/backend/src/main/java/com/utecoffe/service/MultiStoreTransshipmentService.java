package com.utecoffe.service;

import com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto;

public interface MultiStoreTransshipmentService {
    MultiStoreTransshipmentPlanDto optimizeLateralTransshipments();
}

package com.utecoffe.service;

import com.utecoffe.dto.response.ShapleyMarginFairnessDto;

public interface ShapleyBundleAttributionService {
    ShapleyMarginFairnessDto computeShapleyComboFairness();
}

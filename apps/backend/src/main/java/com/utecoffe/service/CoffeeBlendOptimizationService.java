package com.utecoffe.service;

import com.utecoffe.dto.response.CoffeeBlendFormulaDto;

public interface CoffeeBlendOptimizationService {
    CoffeeBlendFormulaDto optimizeSpecialtyBlend(
            double targetAcidity,
            double targetBody,
            double targetSweetness,
            double targetBitterness,
            double targetAroma,
            double targetCaffeineMg,
            Long storeId);
}

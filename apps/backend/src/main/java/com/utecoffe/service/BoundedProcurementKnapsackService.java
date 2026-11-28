package com.utecoffe.service;

import com.utecoffe.dto.response.ProcurementKnapsackPlanDto;
import java.math.BigDecimal;

public interface BoundedProcurementKnapsackService {
    ProcurementKnapsackPlanDto optimizeBudgetedRestock(Long storeId, BigDecimal dailyBudgetVnd);
}

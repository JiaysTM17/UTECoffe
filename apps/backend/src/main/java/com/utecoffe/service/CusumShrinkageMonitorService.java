package com.utecoffe.service;

import com.utecoffe.dto.response.IngredientCusumAuditDto;

public interface CusumShrinkageMonitorService {
    IngredientCusumAuditDto monitorShrinkageCusum(Long storeId);
}

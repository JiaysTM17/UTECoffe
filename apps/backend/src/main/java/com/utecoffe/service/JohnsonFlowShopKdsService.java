package com.utecoffe.service;

import com.utecoffe.dto.response.FlowShopMakespanPlanDto;

public interface JohnsonFlowShopKdsService {
    FlowShopMakespanPlanDto optimizeBaristaFlowShop(Long storeId);
}

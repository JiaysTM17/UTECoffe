package com.utecoffe.service;

import com.utecoffe.dto.response.PerishableInventoryPlanDto;

public interface PerishableInventoryRoutingService {
    PerishableInventoryPlanDto optimizePerishableReplenishment(Long storeId);
}

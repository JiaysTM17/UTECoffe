package com.utecoffe.service;

import com.utecoffe.dto.response.LagrangianInventoryDualDto;

public interface LagrangianInventoryBalancerService {
    LagrangianInventoryDualDto balanceStoreInventoryDual(String sku, double commissaryCap);
}

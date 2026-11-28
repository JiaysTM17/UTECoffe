package com.utecoffe.service;

import com.utecoffe.dto.response.ColdChainPackingPlanDto;

public interface ColdChainBinPackingService {
    ColdChainPackingPlanDto optimizeColdStorageAndShowcase(Long storeId);
}

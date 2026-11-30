package com.utecoffe.service;

import com.utecoffe.dto.response.GrinderHopperPlanDto;

public interface BeanHopperSlottingService {
    GrinderHopperPlanDto optimizeGrinderHoppers(Long storeId, int hopperCount);
}

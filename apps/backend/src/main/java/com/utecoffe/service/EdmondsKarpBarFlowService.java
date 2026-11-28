package com.utecoffe.service;

import com.utecoffe.dto.response.StoreFlowBottleneckDto;

public interface EdmondsKarpBarFlowService {
    StoreFlowBottleneckDto analyzeBarMaxFlowMinCut(Long storeId);
}

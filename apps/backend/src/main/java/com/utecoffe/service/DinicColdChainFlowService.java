package com.utecoffe.service;

import com.utecoffe.dto.response.DinicDistributionFlowDto;

public interface DinicColdChainFlowService {
    DinicDistributionFlowDto optimizeColdChainMaxFlow(Long regionHubId);
}

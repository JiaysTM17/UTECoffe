package com.utecoffe.service;

import com.utecoffe.dto.response.BranchTransferRelayDto;

public interface BellmanFordTransferRelayService {
    BranchTransferRelayDto computeMinCostTransferRelays(Long sourceStoreId);
}

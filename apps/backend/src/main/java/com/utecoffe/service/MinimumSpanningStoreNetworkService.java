package com.utecoffe.service;

import com.utecoffe.dto.response.StoreSupplyBackboneDto;

public interface MinimumSpanningStoreNetworkService {
    StoreSupplyBackboneDto computeColdChainMstBackbone();
}

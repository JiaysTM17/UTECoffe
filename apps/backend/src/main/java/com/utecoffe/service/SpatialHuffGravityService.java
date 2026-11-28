package com.utecoffe.service;

import com.utecoffe.dto.response.SpatialHuffCatchmentDto;

public interface SpatialHuffGravityService {
    SpatialHuffCatchmentDto evaluateCatchmentAndOptimalExpansion(double alpha, double lambda);
}

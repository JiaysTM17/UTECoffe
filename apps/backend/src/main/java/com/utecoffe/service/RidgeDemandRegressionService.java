package com.utecoffe.service;

import com.utecoffe.dto.response.RidgeRegressionDto;

public interface RidgeDemandRegressionService {
    RidgeRegressionDto estimateDemandElasticityRidge(String productSegment, double lambda);
}

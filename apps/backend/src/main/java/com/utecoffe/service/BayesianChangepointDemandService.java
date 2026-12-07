package com.utecoffe.service;

import com.utecoffe.dto.response.DemandChangepointDto;

public interface BayesianChangepointDemandService {
    DemandChangepointDto detectDemandRegimeShifts(Long storeId, double hazardLambda);
}

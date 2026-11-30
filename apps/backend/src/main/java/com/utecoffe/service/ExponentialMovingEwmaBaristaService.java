package com.utecoffe.service;

import com.utecoffe.dto.response.EwmaServiceQualityDto;

public interface ExponentialMovingEwmaBaristaService {
    EwmaServiceQualityDto monitorBaristaPrepEwma(Long storeId, double lambda);
}

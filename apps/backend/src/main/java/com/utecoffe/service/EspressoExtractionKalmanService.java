package com.utecoffe.service;

import com.utecoffe.dto.response.EspressoKalmanTelemetryDto;

public interface EspressoExtractionKalmanService {
    EspressoKalmanTelemetryDto filterEspressoBurrDrift(Long storeId);
}

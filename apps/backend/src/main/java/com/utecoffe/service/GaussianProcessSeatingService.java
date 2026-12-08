package com.utecoffe.service;

import com.utecoffe.dto.response.GaussianProcessForecastDto;

public interface GaussianProcessSeatingService {
    GaussianProcessForecastDto forecastPatioOccupancyGp(Long storeId, double lengthScale);
}

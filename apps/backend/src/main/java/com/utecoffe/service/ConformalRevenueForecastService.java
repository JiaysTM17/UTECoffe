package com.utecoffe.service;

import com.utecoffe.dto.response.ConformalForecastReportDto;

public interface ConformalRevenueForecastService {
    ConformalForecastReportDto forecastRevenueWithConformalBounds(Long storeId, double alphaLevel);
}

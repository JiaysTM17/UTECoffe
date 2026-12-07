package com.utecoffe.service;

import com.utecoffe.dto.response.Tsp2OptRouteDto;

public interface Tsp2OptDeliveryService {
    Tsp2OptRouteDto optimizeDeliveryTour2Opt(Long storeId);
}

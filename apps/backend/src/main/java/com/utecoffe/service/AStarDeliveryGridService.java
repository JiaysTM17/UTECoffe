package com.utecoffe.service;

import com.utecoffe.dto.response.AStarStreetRouteDto;

public interface AStarDeliveryGridService {
    AStarStreetRouteDto routeWithObstacles(Long storeId);
}

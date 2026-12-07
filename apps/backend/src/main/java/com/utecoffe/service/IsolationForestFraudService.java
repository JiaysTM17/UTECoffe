package com.utecoffe.service;

import com.utecoffe.dto.response.IsolationForestOrderDto;

public interface IsolationForestFraudService {
    IsolationForestOrderDto detectCheckoutOutliers(int forestSize);
}

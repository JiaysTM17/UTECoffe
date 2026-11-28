package com.utecoffe.service;

import com.utecoffe.dto.response.BeverageThermodynamicsDto;

public interface BeverageThermodynamicsService {
    BeverageThermodynamicsDto simulateBeverageThermalAndTdsKinetics(
            Long productId,
            int transitMinutes,
            double ambientTempC,
            boolean thermalInsulatedBag);
}

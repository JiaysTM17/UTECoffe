package com.utecoffe.service;

import com.utecoffe.dto.response.ClarkeWrightFleetPlanDto;

public interface ClarkeWrightFleetService {
    ClarkeWrightFleetPlanDto optimizeFleetDispatch(Long storeId, int maxCupsPerRider, int maxSlaMinutes);
}

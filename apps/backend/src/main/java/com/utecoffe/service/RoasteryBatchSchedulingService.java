package com.utecoffe.service;

import com.utecoffe.dto.response.RoasteryLotSizingPlanDto;

public interface RoasteryBatchSchedulingService {
    RoasteryLotSizingPlanDto optimizeRoasteryLotSizing(int horizonDays, double maxDailyDrumKg);
}

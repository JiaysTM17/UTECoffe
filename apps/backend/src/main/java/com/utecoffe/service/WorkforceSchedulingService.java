package com.utecoffe.service;

import com.utecoffe.dto.response.WorkforceSchedulePlanDto;

public interface WorkforceSchedulingService {
    WorkforceSchedulePlanDto optimizeStoreShiftRoster(Long storeId, double targetSlaMinutes, double maxWaitProbability);
}

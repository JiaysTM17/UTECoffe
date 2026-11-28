package com.utecoffe.service;

import com.utecoffe.dto.response.ErlangStaffingQueueDto;

public interface ErlangStaffingQueueService {
    ErlangStaffingQueueDto optimizeBaristaHeadcount(Long storeId, double targetSlaSeconds, double maxBreachPercent);
}

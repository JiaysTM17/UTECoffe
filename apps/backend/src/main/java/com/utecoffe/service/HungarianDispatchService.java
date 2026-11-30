package com.utecoffe.service;

import com.utecoffe.dto.response.HungarianAssignmentPlanDto;

public interface HungarianDispatchService {
    HungarianAssignmentPlanDto solveOptimalRiderOrderAssignment(Long storeId);
}

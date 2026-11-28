package com.utecoffe.service;

import com.utecoffe.dto.response.CustomerSurvivalCurveDto;

public interface KaplanMeierChurnSurvivalService {
    CustomerSurvivalCurveDto estimateRetentionSurvival();
}

package com.utecoffe.service;

import com.utecoffe.dto.response.CaffeinePharmacokineticsDto;

public interface CaffeinePharmacokineticsService {
    CaffeinePharmacokineticsDto analyzeCaffeineProfileAndRecommend(Long userId, Integer currentHourOverride, Integer targetBedtimeHour, Double halfLifeHours);
}

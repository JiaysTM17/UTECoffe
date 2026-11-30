package com.utecoffe.service;

import com.utecoffe.dto.response.HoltWintersIntradayDto;

public interface SeasonalHoltWintersDaypartService {
    HoltWintersIntradayDto forecastIntradayDayparts(Long storeId);
}

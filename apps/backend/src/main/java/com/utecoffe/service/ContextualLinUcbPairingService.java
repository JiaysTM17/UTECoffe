package com.utecoffe.service;

import com.utecoffe.dto.response.LinUcbDaypartSlateDto;

public interface ContextualLinUcbPairingService {
    LinUcbDaypartSlateDto recommendContextualLinUcb(int hourOfDay, boolean rainyWeather, double alpha);
}

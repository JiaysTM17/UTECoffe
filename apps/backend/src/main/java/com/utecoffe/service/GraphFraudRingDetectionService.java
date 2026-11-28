package com.utecoffe.service;

import com.utecoffe.dto.response.FraudRingGraphReportDto;

public interface GraphFraudRingDetectionService {
    FraudRingGraphReportDto detectCollusionFraudRings(int maxOrdersWindow);
}

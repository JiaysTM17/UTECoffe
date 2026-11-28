package com.utecoffe.service;

import com.utecoffe.dto.response.OperationalAnomalyReportDto;

public interface OperationalAnomalyDetectionService {
    OperationalAnomalyReportDto detectOperationalAnomalies(Long storeId);
}

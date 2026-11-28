package com.utecoffe.service;

import com.utecoffe.dto.response.MenuEngineeringReportDto;

public interface MenuEngineeringService {
    MenuEngineeringReportDto analyzeMenuPortfolio(Long storeId);
}

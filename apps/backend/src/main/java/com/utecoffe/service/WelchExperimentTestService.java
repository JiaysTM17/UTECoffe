package com.utecoffe.service;

import com.utecoffe.dto.response.WelchExperimentReportDto;

public interface WelchExperimentTestService {
    WelchExperimentReportDto evaluateRecipeExperiment(String experimentName);
}

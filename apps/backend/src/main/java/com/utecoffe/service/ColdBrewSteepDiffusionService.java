package com.utecoffe.service;

import com.utecoffe.dto.response.ColdBrewSteepPlanDto;

public interface ColdBrewSteepDiffusionService {
    ColdBrewSteepPlanDto optimizeColdBrewSteep(String beanProfile, double steepTempCelsius);
}

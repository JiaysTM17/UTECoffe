package com.utecoffe.service;

import com.utecoffe.dto.response.SimulatedAnnealingExtractionDto;

public interface SimulatedAnnealingRoastService {
    SimulatedAnnealingExtractionDto optimizeEspressoExtraction(String originProfile, double targetYieldPct);
}

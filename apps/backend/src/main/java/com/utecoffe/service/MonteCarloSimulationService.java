package com.utecoffe.service;

import com.utecoffe.dto.response.MonteCarloRushSimulationDto;

public interface MonteCarloSimulationService {
    MonteCarloRushSimulationDto simulatePeakRushRisk(Long storeId, int activeBaristas, int windowMinutes);
}

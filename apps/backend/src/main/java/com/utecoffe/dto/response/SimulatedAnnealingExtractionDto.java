package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimulatedAnnealingExtractionDto {
    private String originProfile;
    private String algorithm;
    private int annealingIterations;
    private double initialEnergy;
    private double finalMinimumEnergy;
    private double improvementPercent;
    private double optimalBrewTempCelsius;
    private double optimalGrindMicron;
    private double optimalPressureBar;
    private double optimalDoseGrams;
    private double predictedExtractionYieldPct;
    private List<AnnealingStep> convergenceTrace;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnnealingStep {
        private int iteration;
        private double temperature;
        private double bestEnergy;
    }
}

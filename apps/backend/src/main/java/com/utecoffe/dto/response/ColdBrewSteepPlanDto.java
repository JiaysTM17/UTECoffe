package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ColdBrewSteepPlanDto {
    private String algorithm;
    private String beanProfile;
    private double steepTempCelsius;
    private double optimalSteepHours;
    private double peakSensoryUtilityScore;
    private double expectedExtractionYieldPercent;
    private double expectedTdsPercent;
    private String brewMasterGuidance;
    private List<SteepTimeSample> kineticSamples;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SteepTimeSample {
        private double steepHours;
        private double extractionYieldPercent;
        private double tdsPercent;
        private double bitternessTanninIndex;
        private double sensoryUtilityScore;
    }
}

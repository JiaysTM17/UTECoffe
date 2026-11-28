package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoastCurvePidProfileDto {
    private String algorithm;
    private String originLotName;
    private int totalRoastMinutes;
    private double developmentTimeRatioPercent;
    private double firstCrackTempCelsius;
    private double dropTempCelsius;
    private double rmsTrackingErrorCelsius;
    private double peakRateOfRiseDegPerMin;
    private String roastQualityVerdict;
    private List<RoastPidStep> curveSteps;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RoastPidStep {
        private int minute;
        private double targetTempCelsius;
        private double actualDrumTempCelsius;
        private double rateOfRiseDegPerMin;
        private double burnerPowerPercent;
        private String phase;
    }
}

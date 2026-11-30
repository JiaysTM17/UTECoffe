package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EspressoKalmanTelemetryDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private double targetShotSeconds;
    private double rawNoisyMeanShotSeconds;
    private double kalmanFilteredShotSeconds;
    private double estimatedBurrDriftSeconds;
    private double kalmanGainSteadyState;
    private int recommendedMicronStepDelta;
    private double noiseVarianceReductionPercent;
    private String calibrationStatus;
    private List<ShotStateStep> telemetryTrace;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShotStateStep {
        private int shotIndex;
        private double observedSeconds;
        private double priorEstimateSeconds;
        private double posteriorEstimateSeconds;
        private double kalmanGain;
        private double errorCovariance;
    }
}

package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EwmaServiceQualityDto {
    private String algorithm;
    private Long storeId;
    private double smoothingLambda;
    private double controlFactorL;
    private double nominalPrepSeconds;
    private int samplesEvaluated;
    private int outOfControlSignals;
    private double latestEwmaSeconds;
    private double steadyStateUclSeconds;
    private String queueHealthVerdict;
    private List<EwmaStep> controlTrace;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EwmaStep {
        private int sampleIndex;
        private double observedPrepSeconds;
        private double ewmaStatistic;
        private double lowerControlLimit;
        private double upperControlLimit;
        private boolean outOfControl;
    }
}

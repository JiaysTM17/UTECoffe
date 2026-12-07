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
public class DemandChangepointDto {
    private Long storeId;
    private String storeName;
    private String algorithm;
    private double hazardLambda;
    private int observedWindows;
    private int mapRunLength;
    private double latestChangepointProb;
    private double latestObservedDemand;
    private double posteriorPredictiveMean;
    private String regimeVerdict;
    private String staffingRecommendation;
    private List<ChangepointTick> ticks;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChangepointTick {
        private int timeIndex;
        private double observedDemand;
        private int mapRunLength;
        private double changepointProbability;
        private boolean changepointAlert;
    }
}

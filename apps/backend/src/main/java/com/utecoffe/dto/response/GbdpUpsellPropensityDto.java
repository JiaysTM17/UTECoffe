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
public class GbdpUpsellPropensityDto {
    private String algorithm;
    private int ensembleTrees;
    private double learningRateShrinkage;
    private double trainingLogLoss;
    private List<BoostedCartEvaluation> cartPredictions;
    private List<StumpFeatureGain> topSplitGains;

    @Data
@Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BoostedCartEvaluation {
        private String scenarioName;
        private double predictedUpsellProbability;
        private String upsellAction;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StumpFeatureGain {
        private String featureName;
        private double splitThreshold;
        private double squaredGain;
    }
}

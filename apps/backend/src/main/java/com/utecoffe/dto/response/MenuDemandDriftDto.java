package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuDemandDriftDto {
    private String algorithm;
    private double jensenShannonDivergence;
    private double populationStabilityIndex;
    private String overallDriftSeverity;
    private int breakoutProductsCount;
    private List<ProductTrendSignal> productSignals;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductTrendSignal {
        private Long productId;
        private String productName;
        private double baselineSharePercent;
        private double recentSharePercent;
        private double shareDeltaPercent;
        private double mannKendallTau;
        private double mannKendallZScore;
        private String trendRegime;
        private String merchandisingAction;
    }
}

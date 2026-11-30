package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerSurvivalCurveDto {
    private String algorithm;
    private int customerCohortsEvaluated;
    private int uncensoredChurnEvents;
    private int rightCensoredActiveCustomers;
    private int medianLifetimeDays;
    private int peakHazardWindowDay;
    private String winbackRecommendation;
    private List<SurvivalPoint> survivalCurve;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SurvivalPoint {
        private int dayHorizon;
        private int atRiskCount;
        private int churnedInInterval;
        private double survivalProbabilityPercent;
        private double greenwoodCi95LowerPercent;
        private double greenwoodCi95UpperPercent;
        private double intervalHazardRate;
    }
}

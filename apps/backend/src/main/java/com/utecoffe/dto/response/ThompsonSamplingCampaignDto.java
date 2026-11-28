package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ThompsonSamplingCampaignDto {
    private String algorithm;
    private int totalCouponsEvaluated;
    private String championCampaignCode;
    private double championWinProbabilityPercent;
    private double totalExpectedUpliftVnd;
    private List<BanditArmPosterior> campaignArms;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BanditArmPosterior {
        private String couponCode;
        private String campaignTitle;
        private long observedImpressions;
        private long observedConversions;
        private double posteriorMeanRate;
        private double credibleIntervalLow95;
        private double credibleIntervalHigh95;
        private double empiricalAvgTicketVnd;
        private double sampledExpectedRewardVnd;
        private double recommendedTrafficSharePercent;
        private double valueAtRiskEvsi;
        private String banditAction;
    }
}

package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkovClvSummaryDto {
    private int horizonMonths;
    private double monthlyDiscountRate;
    private int totalEvaluatedMembers;
    private BigDecimal totalPortfolio12MonthClvVnd;
    private BigDecimal averageCustomerClvVnd;
    private Map<String, Map<String, Double>> transitionProbabilityMatrix;
    private Map<String, BigDecimal> stateBaselineClvVnd;
    private String algorithm;
    private List<CustomerMarkovClvDto> customerForecasts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerMarkovClvDto {
        private Long userId;
        private String customerName;
        private String currentMarkovState;
        private String loyaltyTier;
        private double activeRetentionProb12M;
        private double vipUpgradeProb12M;
        private double churnAbsorptionProb12M;
        private BigDecimal expected12MonthClvVnd;
        private BigDecimal maxRetentionSubsidyVnd;
        private String nextBestOfferStrategy;
    }
}

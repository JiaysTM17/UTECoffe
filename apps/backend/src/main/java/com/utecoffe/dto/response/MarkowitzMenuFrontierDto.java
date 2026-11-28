package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkowitzMenuFrontierDto {
    private String algorithm;
    private double riskAversionLambda;
    private int menuAssetsCount;
    private BigDecimal expectedPortfolioMarginPer100CupsVnd;
    private double portfolioMarginVolatilityVnd;
    private double portfolioSharpeLikeRatio;
    private List<MenuAssetAllocation> allocations;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuAssetAllocation {
        private Long productId;
        private String productName;
        private double optimalWeightPercent;
        private BigDecimal unitContributionMarginVnd;
        private double demandVolatilityIndex;
        private String portfolioRole;
    }
}

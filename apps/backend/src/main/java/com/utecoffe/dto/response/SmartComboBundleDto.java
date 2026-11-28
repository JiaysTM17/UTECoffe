package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SmartComboBundleDto {
    private int totalCandidatePairsEvaluated;
    private int paretoSkylineBundlesCount;
    private String algorithm;
    private List<CuratedBundleItemDto> recommendedBundles;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CuratedBundleItemDto {
        private String bundleCode;
        private String bundleTitle;
        private Long beverageProductId;
        private String beverageName;
        private Long pastryProductId;
        private String pastryName;
        private BigDecimal originalCombinedPriceVnd;
        private BigDecimal bundleSpecialPriceVnd;
        private BigDecimal customerSavingsVnd;
        private BigDecimal storeNetContributionMarginVnd;
        private double grossMarginPercent;
        private double sensoryHarmonyObjective;
        private double customerValueObjective;
        private double topsisClosenessScore;
        private boolean paretoNonDominated;
        private String merchandisingPitch;
    }
}

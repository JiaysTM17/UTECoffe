package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuBundleVickreyAuctionDto {
    private String algorithm;
    private int bundlesEvaluated;
    private int biddersSimulated;
    private BigDecimal totalSocialWelfareVnd;
    private BigDecimal expectedClearingRevenueVnd;
    private double truthTellingIcRatePercent;
    private List<BundleClearingLot> lots;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BundleClearingLot {
        private String bundleCode;
        private String bundleTitle;
        private int allocatedUnits;
        private BigDecimal marginalCostFloorVnd;
        private BigDecimal highestBidVnd;
        private BigDecimal vcgSecondPriceClearingVnd;
        private BigDecimal vcgMarginPerBundleVnd;
        private double surplusCaptureRatio;
        private String pricingGuidance;
    }
}

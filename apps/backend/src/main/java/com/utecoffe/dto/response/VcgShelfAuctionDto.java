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
public class VcgShelfAuctionDto {
    private String campaignWindow;
    private String algorithm;
    private int competingLotsCount;
    private int slotCount;
    private double totalSocialWelfareVnd;
    private double totalVcgPlatformRevenueVnd;
    private boolean dominantStrategyIncentiveCompatible;
    private List<SlotAllocation> allocations;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SlotAllocation {
        private String slotName;
        private double ctrWeight;
        private String winnerBidder;
        private double truePerImpressionValueVnd;
        private double expectedGrossValueVnd;
        private double vcgExternalityPaymentVnd;
    }
}

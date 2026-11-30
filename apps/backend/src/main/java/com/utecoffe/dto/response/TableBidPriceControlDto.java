package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TableBidPriceControlDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int totalSeatCapacity;
    private int currentlyOccupiedSeats;
    private double marginalBidPricePerSeatVnd;
    private int optimalStoppingExploreSampleSize;
    private BigDecimal bestObservedWalkInBenchmarkVnd;
    private BigDecimal expectedControlledSessionRevenueVnd;
    private double yieldGainOverFcfsPercent;
    private List<PartyTierGateDecision> partyTierDecisions;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PartyTierGateDecision {
        private int partySize;
        private String segmentLabel;
        private BigDecimal expectedSpendingVnd;
        private BigDecimal opportunityDisplacementCostVnd;
        private BigDecimal netContributionValueVnd;
        private String gatingDecision;
    }
}

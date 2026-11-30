package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreDeaBenchmarkDto {
    private String algorithm;
    private int storesBenchmarked;
    private int frontierLeadersCount;
    private double chainAverageEfficiencyScore;
    private List<StoreEfficiencyProfile> storeBenchmarks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StoreEfficiencyProfile {
        private Long storeId;
        private String storeName;
        private int totalSeats;
        private double safetyStockCapitalMillions;
        private long completedOrdersCount;
        private BigDecimal completedRevenueVnd;
        private double deaEfficiencyScore;
        private double normalizedEfficiencyPercent;
        private boolean onEfficientFrontier;
        private String peerReferenceLeader;
        private double revenueExpansionTargetVnd;
        private String operationalAction;
    }
}

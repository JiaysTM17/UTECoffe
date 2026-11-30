package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewsvendorPoolingDto {
    private String algorithm;
    private int activeStoresCount;
    private int itemsEvaluated;
    private double averageCriticalFractile;
    private double decentralizedTotalBufferUnits;
    private double pooledCentralBufferUnits;
    private double squareRootRiskPoolingSavingsPercent;
    private BigDecimal expectedPooledDailyProfitVnd;
    private List<NewsvendorItemPolicy> policies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NewsvendorItemPolicy {
        private Long productId;
        private String productName;
        private BigDecimal sellingPriceVnd;
        private BigDecimal unitCostVnd;
        private BigDecimal salvageValueVnd;
        private double criticalFractile;
        private double decentralizedOrderQty;
        private double pooledOptimalOrderQty;
        private double riskPoolingBufferSavedUnits;
        private BigDecimal expectedDailyProfitVnd;
    }
}

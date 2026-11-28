package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ElasticityMarkdownPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int remainingHoursToClose;
    private int totalEvaluatedProducts;
    private BigDecimal projectedIncrementalGrossProfitVnd;
    private double expectedSpoilageReductionPercent;
    private List<ProductMarkdownPolicy> policies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductMarkdownPolicy {
        private Long productId;
        private String productName;
        private String categoryName;
        private boolean perishableClearanceCandidate;
        private BigDecimal basePriceVnd;
        private BigDecimal bomUnitCostVnd;
        private double estimatedPriceElasticity;
        private BigDecimal lernerUnconstrainedOptimalVnd;
        private BigDecimal recommendedDynamicPriceVnd;
        private double markdownPercent;
        private int estimatedRemainingBatchUnits;
        private double expectedClearanceUnits;
        private BigDecimal expectedGrossMarginVnd;
        private String rationale;
    }
}

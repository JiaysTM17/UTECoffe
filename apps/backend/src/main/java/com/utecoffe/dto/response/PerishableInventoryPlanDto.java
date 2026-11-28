package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerishableInventoryPlanDto {
    private Long storeId;
    private String storeName;
    private int totalIngredientsEvaluated;
    private int urgentFefoRotationCount;
    private int autoPoItemsCount;
    private BigDecimal totalEstimatedPurchaseOrderVnd;
    private BigDecimal projectedSpoilageSavingsVnd;
    private String algorithm;
    private List<PerishableBatchItemDto> batchEvaluations;
    private List<ConsolidatedSupplierPoDto> recommendedPurchaseOrders;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PerishableBatchItemDto {
        private Long ingredientId;
        private String ingredientName;
        private String sku;
        private String unit;
        private String perishabilityCategory;
        private BigDecimal currentStock;
        private double estimatedBatchAgeDays;
        private double weibullFreshnessPercent;
        private double coffeeCuppingReadinessScore;
        private double dailySpoilageHazardRate;
        private double classicEoqQuantity;
        private double perishableAdjustedEoq;
        private double dynamicReorderPoint;
        private String fefoActionDirective;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConsolidatedSupplierPoDto {
        private Long supplierId;
        private String supplierName;
        private String supplyChainChannel;
        private int lineItemCount;
        private BigDecimal subtotalVnd;
        private BigDecimal shippingFeeVnd;
        private BigDecimal grandTotalVnd;
        private boolean freeFreightQualified;
        private List<String> orderLinesSummary;
    }
}

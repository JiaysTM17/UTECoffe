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
public class LagrangianInventoryDualDto {
    private String ingredientName;
    private String sku;
    private String unit;
    private String algorithm;
    private double commissaryCapQuantity;
    private double optimalShadowPriceLambda;
    private double primalUtilityObjective;
    private double dualUpperBoundObjective;
    private double dualityGap;
    private int subgradientIterations;
    private double totalAllocatedQuantity;
    private List<StoreDualAllocation> allocations;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StoreDualAllocation {
        private Long storeId;
        private String storeName;
        private double currentStock;
        private double safetyStock;
        private double urgentPriorityWeight;
        private double allocatedTransferQty;
        private double postTransferCoverageRatio;
    }
}

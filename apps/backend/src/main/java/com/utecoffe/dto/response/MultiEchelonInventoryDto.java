package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MultiEchelonInventoryDto {
    private String algorithm;
    private int activeBranches;
    private int skusOptimized;
    private BigDecimal naiveDecoupledCapitalVnd;
    private BigDecimal gsmOptimalEchelonCapitalVnd;
    private double capitalReductionPercent;
    private List<EchelonSkuPolicy> skuPolicies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EchelonSkuPolicy {
        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private double centralHubBaseStock;
        private double perBranchBaseStock;
        private int optimalHubServiceTimeDays;
        private BigDecimal workingCapitalSavedVnd;
        private String replenishmentPolicy;
    }
}

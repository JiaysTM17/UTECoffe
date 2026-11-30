package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProcurementKnapsackPlanDto {
    private String algorithm;
    private Long storeId;
    private BigDecimal budgetLimitVnd;
    private BigDecimal totalAllocatedSpendVnd;
    private double budgetUtilizationPercent;
    private double totalShortageRiskReductionScore;
    private List<AllocatedPurchaseLine> purchaseLines;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AllocatedPurchaseLine {
        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private int recommendedLotUnits;
        private BigDecimal lotUnitCostVnd;
        private BigDecimal lineSpendVnd;
        private double emergencyUtilityScore;
    }
}

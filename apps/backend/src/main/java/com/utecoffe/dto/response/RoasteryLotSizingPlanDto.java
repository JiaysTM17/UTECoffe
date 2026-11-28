package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoasteryLotSizingPlanDto {
    private String algorithm;
    private int planningHorizonDays;
    private double roastWeightShrinkageRate;
    private double maxDailyDrumCapacityKg;
    private int optimalRoastRunsCount;
    private double totalRoastedDemandKg;
    private double totalGreenBeanInputKg;
    private BigDecimal totalOptimalCostVnd;
    private BigDecimal naiveDailyRoastCostVnd;
    private double costSavingsPercent;
    private boolean zeroInventoryOrderingVerified;
    private List<DailyRoastScheduleItem> schedule;
    private List<StoreBeanAllocationItem> storeAllocations;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyRoastScheduleItem {
        private int dayIndex;
        private String dateLabel;
        private double forecastedChainDemandKg;
        private boolean fireRoaster;
        private int coversUntilDay;
        private double roastedBatchOutputKg;
        private double greenBeanInputKg;
        private double endingVaultInventoryKg;
        private BigDecimal setupAndHoldingCostVnd;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StoreBeanAllocationItem {
        private Long storeId;
        private String storeName;
        private double currentBeanStockKg;
        private double safetyStockKg;
        private double dailyBurnRateKg;
        private double allocatedRoastedKg;
        private double postAllocationDaysOfCover;
        private String kktPriorityStatus;
    }
}

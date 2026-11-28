package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkforceSchedulePlanDto {
    private Long storeId;
    private String storeName;
    private double targetSlaMinutes;
    private double maxWaitProbabilityAllowed;
    private int totalShiftHeadcountSlots;
    private BigDecimal estimatedDailyLaborCostVnd;
    private double overallSlaCompliancePercent;
    private String peakBottleneckWindow;
    private String algorithm;
    private List<ShiftWindowRequirementDto> shiftBlocks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShiftWindowRequirementDto {
        private String shiftCode;
        private String timeWindow;
        private double expectedOrdersPerHour;
        private int espressoBaristas;
        private int pourOverBaristas;
        private int pastryServers;
        private int totalBaristasInShift;
        private double peakUtilizationRho;
        private double erlangCDelayProbability;
        private double slaServiceLevelPercent;
        private BigDecimal shiftLaborCostVnd;
        private String staffingVerdict;
    }
}

package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BalancedShiftCoverDto {
    private String algorithm;
    private Long storeId;
    private int peakTimeSlotsCovered;
    private int candidateShiftsEvaluated;
    private BigDecimal naiveFullOverlapPayrollVnd;
    private BigDecimal exactOptimalShiftPayrollVnd;
    private double payrollSavingsPercent;
    private List<SelectedShiftPattern> optimalShifts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SelectedShiftPattern {
        private String shiftCode;
        private String roleLabel;
        private String windowSummary;
        private BigDecimal shiftPayrollCostVnd;
        private int slotsCoveredCount;
    }
}

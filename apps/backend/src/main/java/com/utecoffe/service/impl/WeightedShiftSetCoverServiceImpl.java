package com.utecoffe.service.impl;

import com.utecoffe.dto.response.BalancedShiftCoverDto;
import com.utecoffe.service.WeightedShiftSetCoverService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Exact Bitmask Dynamic Programming Solver for Weighted Set-Cover Shift Rostering.
 *
 * Selects minimum-payroll subset of candidate barista shift patterns {S_i, mask_i, cost_i}
 * covering every peak 2-hour café rush window in the universe mask U = (1 << numSlots) - 1:
 *   dp[mask | mask_i] = min(dp[mask | mask_i], dp[mask] + cost_i)
 */
@Service
public class WeightedShiftSetCoverServiceImpl implements WeightedShiftSetCoverService {

    public record ShiftCandidate(String code, String roleLabel, String windowSummary, int coverageMask, double payrollCostVnd) {}

    public record SetCoverSolution(List<ShiftCandidate> selectedShifts, double optimalCost, double allNaiveCost) {}

    public static SetCoverSolution solveExactBitmaskSetCover(List<ShiftCandidate> candidates, int numSlots) {
        int fullMask = (1 << Math.max(1, numSlots)) - 1;
        double[] dp = new double[fullMask + 1];
        int[] parentMask = new int[fullMask + 1];
        int[] chosenIdx = new int[fullMask + 1];
        Arrays.fill(dp, Double.POSITIVE_INFINITY);
        Arrays.fill(parentMask, -1);
        Arrays.fill(chosenIdx, -1);
        dp[0] = 0.0;

        double allCost = 0.0;
        for (int idx = 0; idx < candidates.size(); idx++) {
            ShiftCandidate sc = candidates.get(idx);
            allCost += sc.payrollCostVnd();
            int cMask = sc.coverageMask() & fullMask;
            for (int mask = 0; mask <= fullMask; mask++) {
                if (Double.isInfinite(dp[mask])) continue;
                int nextMask = mask | cMask;
                double nextCost = dp[mask] + sc.payrollCostVnd();
                if (nextCost + 1e-6 < dp[nextMask]) {
                    dp[nextMask] = nextCost;
                    parentMask[nextMask] = mask;
                    chosenIdx[nextMask] = idx;
                }
            }
        }

        if (Double.isInfinite(dp[fullMask])) {
            return new SetCoverSolution(List.of(), 0.0, allCost);
        }

        List<ShiftCandidate> picked = new ArrayList<>();
        int cur = fullMask;
        while (cur > 0 && parentMask[cur] >= 0) {
            int cIdx = chosenIdx[cur];
            if (cIdx >= 0) picked.add(candidates.get(cIdx));
            cur = parentMask[cur];
        }
        Collections.reverse(picked);
        return new SetCoverSolution(picked, dp[fullMask], allCost);
    }

    @Override
    public BalancedShiftCoverDto solveOptimalShiftCover(Long storeId) {
        Long resolvedId = storeId != null ? storeId : 1L;
        // 5 rush windows (bits 0..4): 07-09, 10-12, 13-15, 16-18, 19-21
        List<ShiftCandidate> roster = List.of(
                new ShiftCandidate("SHIFT-A1", "Head Barista Morning", "07:00 - 12:00 (2 rush blocks)", 0b00011, 210_000),
                new ShiftCandidate("SHIFT-B1", "Midday Split Barista", "10:00 - 15:00 (2 rush blocks)", 0b00110, 195_000),
                new ShiftCandidate("SHIFT-C1", "Afternoon Anchor", "13:00 - 18:00 (2 rush blocks)", 0b01100, 190_000),
                new ShiftCandidate("SHIFT-D1", "Evening Closer", "16:00 - 21:00 (2 rush blocks)", 0b11000, 205_000),
                new ShiftCandidate("SHIFT-ALL-S", "Split Peak Specialist", "07-09 + 13-18 (3 rush blocks)", 0b01101, 285_000),
                new ShiftCandidate("SHIFT-NIGHT-X", "Twilight Crossover", "10-12 + 19-21 (2 rush blocks)", 0b10010, 180_000)
        );

        SetCoverSolution sol = solveExactBitmaskSetCover(roster, 5);
        double naiveAll = sol.allNaiveCost();
        double optCost = sol.optimalCost();
        double savingsPct = naiveAll > 0 ? Math.max(0.0, (naiveAll - optCost) / naiveAll * 100.0) : 0.0;

        List<BalancedShiftCoverDto.SelectedShiftPattern> dtos = sol.selectedShifts().stream()
                .map(sc -> BalancedShiftCoverDto.SelectedShiftPattern.builder()
                        .shiftCode(sc.code())
                        .roleLabel(sc.roleLabel())
                        .windowSummary(sc.windowSummary())
                        .shiftPayrollCostVnd(BigDecimal.valueOf(Math.round(sc.payrollCostVnd())))
                        .slotsCoveredCount(Integer.bitCount(sc.coverageMask()))
                        .build())
                .toList();

        return BalancedShiftCoverDto.builder()
                .algorithm("Exact Bitmask Dynamic Programming Weighted Set-Cover Shift Rostering")
                .storeId(resolvedId)
                .peakTimeSlotsCovered(5)
                .candidateShiftsEvaluated(roster.size())
                .naiveFullOverlapPayrollVnd(BigDecimal.valueOf(Math.round(naiveAll)))
                .exactOptimalShiftPayrollVnd(BigDecimal.valueOf(Math.round(optCost)))
                .payrollSavingsPercent(Math.round(savingsPct * 10.0) / 10.0)
                .optimalShifts(dtos)
                .build();
    }
}

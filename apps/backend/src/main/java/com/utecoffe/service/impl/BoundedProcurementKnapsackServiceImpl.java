package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ProcurementKnapsackPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.service.BoundedProcurementKnapsackService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Exact Bounded Knapsack Dynamic Programming for Working-Capital-Constrained PO Restocking.
 *
 * Solves over unit-scaled budget capacity W (units of 10,000 VND):
 *   max sum_i v_i * x_i   s.t.  sum_i c_i * x_i <= W,  0 <= x_i <= maxLots_i
 * prioritizing ingredients whose StoreInventory sits below safetyStock.
 */
@Service
public class BoundedProcurementKnapsackServiceImpl implements BoundedProcurementKnapsackService {

    private static final int COST_QUANTUM_VND = 10_000;
    private final StoreInventoryRepository storeInventoryRepository;
    private final IngredientRepository ingredientRepository;

    public BoundedProcurementKnapsackServiceImpl(StoreInventoryRepository storeInventoryRepository,
                                                 IngredientRepository ingredientRepository) {
        this.storeInventoryRepository = storeInventoryRepository;
        this.ingredientRepository = ingredientRepository;
    }

    public record LotCandidate(Long ingredientId, String name, String unit, int costBuckets, double utilityPerLot, int maxLots) {}

    public record KnapsackOutcome(int[] chosenLots, double optimalUtility, int totalCostBuckets) {}

    public static KnapsackOutcome solveBoundedKnapsackDp(List<LotCandidate> items, int budgetBuckets) {
        int n = items != null ? items.size() : 0;
        int W = Math.max(0, budgetBuckets);
        if (n == 0 || W == 0) {
            return new KnapsackOutcome(new int[n], 0.0, 0);
        }

        double[][] dp = new double[n + 1][W + 1];
        int[][] take = new int[n + 1][W + 1];

        for (int i = 1; i <= n; i++) {
            LotCandidate item = items.get(i - 1);
            int c = Math.max(1, item.costBuckets());
            int maxQ = Math.max(0, item.maxLots());
            double u = Math.max(0.0, item.utilityPerLot());
            for (int w = 0; w <= W; w++) {
                double best = dp[i - 1][w];
                int bestK = 0;
                for (int k = 1; k <= maxQ && k * c <= w; k++) {
                    double cand = dp[i - 1][w - k * c] + k * u;
                    if (cand > best + 1e-9) {
                        best = cand;
                        bestK = k;
                    }
                }
                dp[i][w] = best;
                take[i][w] = bestK;
            }
        }

        int bestW = W;
        for (int w = W; w >= 0; w--) {
            if (dp[n][w] + 1e-9 >= dp[n][bestW]) {
                if (w < bestW && Math.abs(dp[n][w] - dp[n][bestW]) <= 1e-9) {
                    bestW = w; // break ties toward lower capital spend
                }
            }
        }

        int[] counts = new int[n];
        int remW = bestW;
        for (int i = n; i >= 1; i--) {
            int k = take[i][remW];
            counts[i - 1] = k;
            remW -= k * Math.max(1, items.get(i - 1).costBuckets());
        }
        return new KnapsackOutcome(counts, dp[n][bestW], bestW);
    }

    @Override
    public ProcurementKnapsackPlanDto optimizeBudgetedRestock(Long storeId, BigDecimal dailyBudgetVnd) {
        Long resolvedStoreId = storeId != null ? storeId : 1L;
        double rawBudget = (dailyBudgetVnd != null && dailyBudgetVnd.doubleValue() >= COST_QUANTUM_VND)
                ? dailyBudgetVnd.doubleValue()
                : 3_500_000.0;
        int budgetBuckets = (int) Math.min(2_500, Math.max(10, Math.floor(rawBudget / COST_QUANTUM_VND)));

        List<LotCandidate> candidates = new ArrayList<>();
        if (storeInventoryRepository != null) {
            List<StoreInventory> invs = storeInventoryRepository.findByStoreId(resolvedStoreId);
            if (invs != null) {
                for (StoreInventory inv : invs) {
                    if (inv == null || inv.getIngredient() == null) continue;
                    Ingredient ing = inv.getIngredient();
                    double cur = inv.getCurrentStock() != null ? inv.getCurrentStock().doubleValue() : 0.0;
                    double safe = inv.getSafetyStock() != null && inv.getSafetyStock().doubleValue() > 0
                            ? inv.getSafetyStock().doubleValue() : 50.0;
                    double lotVnd = ing.getCurrentCostPrice() != null && ing.getCurrentCostPrice().doubleValue() > 0
                            ? ing.getCurrentCostPrice().doubleValue() * 2.0 : 250_000.0;
                    int buckets = Math.max(1, (int) Math.round(lotVnd / COST_QUANTUM_VND));
                    double deficitRatio = Math.max(0.25, (safe * 1.4 - cur) / safe);
                    double utility = Math.round(deficitRatio * 40.0 * 100.0) / 100.0;
                    candidates.add(new LotCandidate(ing.getId(), ing.getName(), ing.getUnit(), buckets, utility, 4));
                }
            }
        }
        if (candidates.isEmpty() && ingredientRepository != null) {
            List<Ingredient> all = ingredientRepository.findAll();
            if (all != null) {
                for (int i = 0; i < Math.min(8, all.size()); i++) {
                    Ingredient ing = all.get(i);
                    double lotVnd = ing.getCurrentCostPrice() != null && ing.getCurrentCostPrice().doubleValue() > 0
                            ? ing.getCurrentCostPrice().doubleValue() * 2.0 : (180_000.0 + i * 40_000.0);
                    int buckets = Math.max(1, (int) Math.round(lotVnd / COST_QUANTUM_VND));
                    candidates.add(new LotCandidate(ing.getId(), ing.getName(), ing.getUnit(), buckets, 28.0 + (i % 3) * 11.0, 4));
                }
            }
        }
        if (candidates.isEmpty()) {
            candidates = List.of(
                    new LotCandidate(1L, "Cà phê Arabica Cầu Đất (Lô 2kg)", "kg", 68, 92.0, 3),
                    new LotCandidate(2L, "Sữa tươi thanh trùng DalatMilk (Thùng)", "lít", 38, 76.0, 4),
                    new LotCandidate(3L, "Bơ lạt Elle & Vire (Khối 2.5kg)", "kg", 54, 65.0, 3),
                    new LotCandidate(4L, "Bột Matcha Uji Nhật (Túi 500g)", "g", 45, 58.0, 3)
            );
        }

        KnapsackOutcome out = solveBoundedKnapsackDp(candidates, budgetBuckets);
        List<ProcurementKnapsackPlanDto.AllocatedPurchaseLine> lines = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            int qty = out.chosenLots()[i];
            if (qty <= 0) continue;
            LotCandidate c = candidates.get(i);
            long unitVnd = (long) c.costBuckets() * COST_QUANTUM_VND;
            long lineVnd = unitVnd * qty;
            lines.add(ProcurementKnapsackPlanDto.AllocatedPurchaseLine.builder()
                    .ingredientId(c.ingredientId())
                    .ingredientName(c.name())
                    .unit(c.unit())
                    .recommendedLotUnits(qty)
                    .lotUnitCostVnd(BigDecimal.valueOf(unitVnd))
                    .lineSpendVnd(BigDecimal.valueOf(lineVnd))
                    .emergencyUtilityScore(Math.round(qty * c.utilityPerLot() * 10.0) / 10.0)
                    .build());
        }

        long totalSpendVnd = (long) out.totalCostBuckets() * COST_QUANTUM_VND;
        long actualBudgetVnd = (long) budgetBuckets * COST_QUANTUM_VND;
        double utilPct = actualBudgetVnd > 0 ? Math.min(100.0, totalSpendVnd * 100.0 / actualBudgetVnd) : 0.0;

        return ProcurementKnapsackPlanDto.builder()
                .algorithm("Exact Bounded Procurement Knapsack Dynamic Programming")
                .storeId(resolvedStoreId)
                .budgetLimitVnd(BigDecimal.valueOf(actualBudgetVnd))
                .totalAllocatedSpendVnd(BigDecimal.valueOf(totalSpendVnd))
                .budgetUtilizationPercent(Math.round(utilPct * 10.0) / 10.0)
                .totalShortageRiskReductionScore(Math.round(out.optimalUtility() * 10.0) / 10.0)
                .purchaseLines(lines)
                .build();
    }
}

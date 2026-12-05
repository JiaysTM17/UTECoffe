package com.utecoffe.service.impl;

import com.utecoffe.dto.response.RoasteryLotSizingPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.RoasteryBatchSchedulingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Central Roastery Dynamic Lot-Sizing & Multi-Store Roasted Bean Allocation.
 *
 * 1. Wagner-Whitin Exact O(T^2) Dynamic Programming under Zero-Inventory Ordering (ZIO) theorem:
 *    F(t) = min_{0 <= j < t} [ F(j) + K_{j+1} + sum_{k=j+1}^{t} ( sum_{u=j+1}^{k-1} h_u ) * d_k ]
 *    with green-to-roasted Maillard moisture & chaff shrinkage eta = 15.5% (G = R / (1 - eta)).
 * 2. Lagrangian / Karush-Kuhn-Tucker (KKT) Water-Filling Allocation across stores:
 *    Equalizes post-allocation days-of-cover target tau* across stores subject to Q_allocated >= 0
 *    and sum_s Q_s = B_1 (first-batch roasted output).
 */
@Service
public class RoasteryBatchSchedulingServiceImpl implements RoasteryBatchSchedulingService {

    private static final double ROAST_SHRINKAGE_RATE = 0.155;      // 15.5% moisture + silverskin loss
    private static final double DRUM_SETUP_COST_VND = 680_000.0;   // Pre-heating Probat gas roaster + QC cupping
    private static final double HOLDING_DEGAS_COST_PER_KG_DAY = 9_500.0; // Nitrogen valve storage + aroma decay cost

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;
    private final IngredientRepository ingredientRepository;

    public RoasteryBatchSchedulingServiceImpl(StoreRepository storeRepository,
                                              StoreInventoryRepository storeInventoryRepository,
                                              IngredientRepository ingredientRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
        this.ingredientRepository = ingredientRepository;
    }

    public record WagnerWhitinResult(
            double[] batchQuantitiesKg,
            int[] coversUntilDay,
            double totalOptimalCostVnd,
            double naiveDailyCostVnd,
            boolean zioVerified
    ) {}

    /**
     * Exact O(T^2) Wagner-Whitin Dynamic Programming solver with per-batch drum capacity bound.
     */
    public static WagnerWhitinResult solveWagnerWhitin(double[] demandsKg, double setupCostVnd,
                                                       double holdingCostPerKgDay, double maxBatchCapacityKg) {
        int T = demandsKg != null ? demandsKg.length : 0;
        if (T == 0) {
            return new WagnerWhitinResult(new double[0], new int[0], 0.0, 0.0, true);
        }
        double safeCap = (Double.isFinite(maxBatchCapacityKg) && maxBatchCapacityKg > 0.0)
                ? Math.max(10.0, maxBatchCapacityKg) : 10.0;
        double safeSetup = (Double.isFinite(setupCostVnd) && setupCostVnd >= 0.0) ? setupCostVnd : 0.0;
        double safeHolding = (Double.isFinite(holdingCostPerKgDay) && holdingCostPerKgDay >= 0.0) ? holdingCostPerKgDay : 0.0;
        double[] dp = new double[T + 1];
        int[] prevSplit = new int[T + 1];
        Arrays.fill(dp, Double.POSITIVE_INFINITY);
        dp[0] = 0.0;

        for (int t = 1; t <= T; t++) {
            for (int j = 0; j < t; j++) {
                double cumDemand = 0.0;
                double holdingCost = 0.0;
                for (int k = j + 1; k <= t; k++) {
                    double rawD = demandsKg[k - 1];
                    double dk = (Double.isFinite(rawD) && rawD > 0.0) ? rawD : 0.0;
                    cumDemand += dk;
                    int daysHeld = k - (j + 1);
                    holdingCost += daysHeld * safeHolding * dk;
                }
                if (cumDemand <= 1e-9) {
                    if (dp[j] < dp[t]) {
                        dp[t] = dp[j];
                        prevSplit[t] = j;
                    }
                    continue;
                }
                // Number of drum cycles needed on day (j+1) if batch exceeds single-drum capacity
                int drumRuns = Math.max(1, (int) Math.ceil(cumDemand / safeCap));
                // Enforce single-day roastery ceiling (at most 2 drum shifts/day for multi-day pooling)
                if (j < t - 1 && cumDemand > safeCap * 2.0) {
                    continue;
                }
                double candidate = dp[j] + (drumRuns * safeSetup) + holdingCost;
                if (candidate < dp[t]) {
                    dp[t] = candidate;
                    prevSplit[t] = j;
                }
            }
        }

        double[] batches = new double[T];
        int[] coversUntil = new int[T];
        int cur = T;
        while (cur > 0) {
            int j = prevSplit[cur];
            double sum = 0.0;
            for (int k = j + 1; k <= cur; k++) {
                double rawD = demandsKg[k - 1];
                sum += (Double.isFinite(rawD) && rawD > 0.0) ? rawD : 0.0;
            }
            batches[j] = sum;
            coversUntil[j] = sum > 0 ? cur : (j + 1);
            cur = j;
        }

        // Verify Zero-Inventory Ordering (ZIO): inventory before every positive production day t is zero
        boolean zioOk = true;
        double inv = 0.0;
        double naiveCost = 0.0;
        for (int t = 0; t < T; t++) {
            double rawD = demandsKg[t];
            double d = (Double.isFinite(rawD) && rawD > 0.0) ? rawD : 0.0;
            if (batches[t] > 1e-6 && inv > 1e-6) {
                zioOk = false;
            }
            inv = inv + batches[t] - d;
            if (d > 1e-6) {
                int runs = Math.max(1, (int) Math.ceil(d / safeCap));
                naiveCost += runs * safeSetup;
            }
        }

        return new WagnerWhitinResult(batches, coversUntil, dp[T], naiveCost, zioOk);
    }

    /**
     * KKT Water-Filling solver: finds shadow cover level tau* such that
     * sum_i max(0, burnRate_i * tau* - currentStock_i) = totalBatchKg.
     */
    public static double[] allocateByKktWaterFilling(double[] currentStockKg, double[] dailyBurnKg, double totalBatchKg) {
        if (currentStockKg == null || dailyBurnKg == null) {
            return new double[0];
        }
        int n = Math.min(currentStockKg.length, dailyBurnKg.length);
        double[] alloc = new double[n];
        if (n == 0 || !Double.isFinite(totalBatchKg) || totalBatchKg <= 0) return alloc;

        double lo = 0.0;
        double hi = 365.0;
        for (int iter = 0; iter < 60; iter++) {
            double mid = 0.5 * (lo + hi);
            double sum = 0.0;
            for (int i = 0; i < n; i++) {
                double rate = (Double.isFinite(dailyBurnKg[i]) && dailyBurnKg[i] > 0.1) ? dailyBurnKg[i] : 0.1;
                double stock = (Double.isFinite(currentStockKg[i]) && currentStockKg[i] > 0.0) ? currentStockKg[i] : 0.0;
                double needed = Math.max(0.0, rate * mid - stock);
                sum += needed;
            }
            if (sum < totalBatchKg) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        double tauStar = 0.5 * (lo + hi);
        for (int i = 0; i < n; i++) {
            double rate = (Double.isFinite(dailyBurnKg[i]) && dailyBurnKg[i] > 0.1) ? dailyBurnKg[i] : 0.1;
            double stock = (Double.isFinite(currentStockKg[i]) && currentStockKg[i] > 0.0) ? currentStockKg[i] : 0.0;
            alloc[i] = Math.max(0.0, rate * tauStar - stock);
        }
        return alloc;
    }

    @Override
    @Transactional(readOnly = true)
    public RoasteryLotSizingPlanDto optimizeRoasteryLotSizing(int horizonDays, double maxDailyDrumKg) {
        int T = Math.max(5, Math.min(21, horizonDays));
        double drumCapKg = (Double.isFinite(maxDailyDrumKg) && maxDailyDrumKg > 0.0)
                ? Math.max(25.0, Math.min(500.0, maxDailyDrumKg))
                : 120.0;

        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        if (stores == null || stores.isEmpty()) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").isActive(true).build(),
                    Store.builder().id(2L).name("UTECoffe Quận 1 Đồng Khởi").isActive(true).build(),
                    Store.builder().id(3L).name("UTECoffe Thảo Điền").isActive(true).build()
            );
        }

        List<Ingredient> beanIngredients = new ArrayList<>();
        if (ingredientRepository != null) {
            List<Ingredient> all = ingredientRepository.findAll();
            if (all != null) {
                for (Ingredient ing : all) {
                    if (ing != null && ing.getName() != null) {
                        String nm = ing.getName().toLowerCase(Locale.ROOT);
                        if (nm.contains("hạt") || nm.contains("arabica") || nm.contains("robusta")
                                || nm.contains("cà phê") || nm.contains("coffee") || nm.contains("bean")) {
                            beanIngredients.add(ing);
                        }
                    }
                }
            }
        }

        int storeCount = stores.size();
        double[] currentBeanKg = new double[storeCount];
        double[] safetyBeanKg = new double[storeCount];
        double[] dailyBurnKg = new double[storeCount];

        Map<Long, List<StoreInventory>> invByStore = new HashMap<>();
        if (storeInventoryRepository != null) {
            List<StoreInventory> allInv = storeInventoryRepository.findAllWithStoreAndIngredient();
            if (allInv != null && !allInv.isEmpty()) {
                for (StoreInventory inv : allInv) {
                    if (inv != null && inv.getStore() != null && inv.getStore().getId() != null) {
                        invByStore.computeIfAbsent(inv.getStore().getId(), k -> new ArrayList<>()).add(inv);
                    }
                }
            }
        }

        for (int s = 0; s < storeCount; s++) {
            Store st = stores.get(s);
            double stockGrams = 0.0;
            double safetyGrams = 0.0;
            if (storeInventoryRepository != null && st.getId() != null) {
                List<StoreInventory> invs = invByStore.containsKey(st.getId())
                        ? invByStore.get(st.getId())
                        : (invByStore.isEmpty() ? storeInventoryRepository.findByStoreId(st.getId()) : Collections.emptyList());
                if (invs != null) {
                    for (StoreInventory inv : invs) {
                        if (inv == null || inv.getIngredient() == null || inv.getIngredient().getName() == null) continue;
                        String nm = inv.getIngredient().getName().toLowerCase(Locale.ROOT);
                        if (nm.contains("hạt") || nm.contains("arabica") || nm.contains("robusta")
                                || nm.contains("cà phê") || nm.contains("bean")) {
                            double factorToGram = "kg".equalsIgnoreCase(inv.getIngredient().getUnit()) ? 1000.0 : 1.0;
                            if (inv.getCurrentStock() != null) stockGrams += inv.getCurrentStock().doubleValue() * factorToGram;
                            if (inv.getSafetyStock() != null) safetyGrams += inv.getSafetyStock().doubleValue() * factorToGram;
                        }
                    }
                }
            }
            currentBeanKg[s] = stockGrams > 0 ? round2(stockGrams / 1000.0) : (6.5 + s * 3.2);
            safetyBeanKg[s] = safetyGrams > 0 ? round2(safetyGrams / 1000.0) : 5.0;
            dailyBurnKg[s] = round2(Math.max(4.5, safetyBeanKg[s] * 0.95 + (s == 0 ? 3.5 : 1.5)));
        }

        double baseChainDailyKg = Arrays.stream(dailyBurnKg).sum();
        double[] demandsKg = new double[T];
        LocalDate today = LocalDate.now();
        for (int t = 0; t < T; t++) {
            int dow = today.plusDays(t).getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
            double dowMultiplier = switch (dow) {
                case 5 -> 1.15; // Fri
                case 6 -> 1.38; // Sat
                case 7 -> 1.32; // Sun
                default -> 0.96 + 0.03 * dow;
            };
            demandsKg[t] = round2(baseChainDailyKg * dowMultiplier);
        }

        WagnerWhitinResult ww = solveWagnerWhitin(demandsKg, DRUM_SETUP_COST_VND, HOLDING_DEGAS_COST_PER_KG_DAY, drumCapKg);

        List<RoasteryLotSizingPlanDto.DailyRoastScheduleItem> schedule = new ArrayList<>();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM (EEE)", Locale.ENGLISH);
        double vaultInv = 0.0;
        int roastRunsCount = 0;
        double totalRoasted = 0.0;
        double totalGreen = 0.0;

        for (int t = 0; t < T; t++) {
            double batch = ww.batchQuantitiesKg()[t];
            boolean fire = batch > 1e-6;
            if (fire) roastRunsCount++;
            double greenKg = fire ? round2(batch / (1.0 - ROAST_SHRINKAGE_RATE)) : 0.0;
            vaultInv = Math.max(0.0, vaultInv + batch - demandsKg[t]);
            int drumCycles = fire ? Math.max(1, (int) Math.ceil(batch / drumCapKg)) : 0;
            double dayCost = (drumCycles * DRUM_SETUP_COST_VND) + (vaultInv * HOLDING_DEGAS_COST_PER_KG_DAY);

            totalRoasted += batch;
            totalGreen += greenKg;

            schedule.add(RoasteryLotSizingPlanDto.DailyRoastScheduleItem.builder()
                    .dayIndex(t + 1)
                    .dateLabel(today.plusDays(t).format(dtf))
                    .forecastedChainDemandKg(demandsKg[t])
                    .fireRoaster(fire)
                    .coversUntilDay(fire ? ww.coversUntilDay()[t] : 0)
                    .roastedBatchOutputKg(round2(batch))
                    .greenBeanInputKg(greenKg)
                    .endingVaultInventoryKg(round2(vaultInv))
                    .setupAndHoldingCostVnd(BigDecimal.valueOf(Math.round(dayCost)))
                    .build());
        }

        double firstBatchKg = ww.batchQuantitiesKg().length > 0 && ww.batchQuantitiesKg()[0] > 0
                ? ww.batchQuantitiesKg()[0]
                : baseChainDailyKg * 2.0;
        double[] storeAllocs = allocateByKktWaterFilling(currentBeanKg, dailyBurnKg, firstBatchKg);

        List<RoasteryLotSizingPlanDto.StoreBeanAllocationItem> allocations = new ArrayList<>();
        for (int s = 0; s < storeCount; s++) {
            Store st = stores.get(s);
            double postDays = (currentBeanKg[s] + storeAllocs[s]) / Math.max(0.1, dailyBurnKg[s]);
            String kktStatus = currentBeanKg[s] < safetyBeanKg[s]
                    ? "PRIORITY_REPLENISH (Dưới ngưỡng an toàn)"
                    : (storeAllocs[s] > 0.05 ? "BALANCED_WATERFILL (Cân bằng biên KKT)" : "SUFFICIENT_COVER (Đủ tồn kho)");
            allocations.add(RoasteryLotSizingPlanDto.StoreBeanAllocationItem.builder()
                    .storeId(st.getId())
                    .storeName(st.getName())
                    .currentBeanStockKg(currentBeanKg[s])
                    .safetyStockKg(safetyBeanKg[s])
                    .dailyBurnRateKg(dailyBurnKg[s])
                    .allocatedRoastedKg(round2(storeAllocs[s]))
                    .postAllocationDaysOfCover(round2(postDays))
                    .kktPriorityStatus(kktStatus)
                    .build());
        }

        double savingsPct = ww.naiveDailyCostVnd() > 0
                ? Math.max(0.0, (ww.naiveDailyCostVnd() - ww.totalOptimalCostVnd()) / ww.naiveDailyCostVnd() * 100.0)
                : 0.0;

        return RoasteryLotSizingPlanDto.builder()
                .algorithm("Wagner-Whitin Exact O(T^2) DP Lot-Sizing + Maillard Shrinkage + KKT Water-Filling Allocation")
                .planningHorizonDays(T)
                .roastWeightShrinkageRate(ROAST_SHRINKAGE_RATE)
                .maxDailyDrumCapacityKg(drumCapKg)
                .optimalRoastRunsCount(roastRunsCount)
                .totalRoastedDemandKg(round2(totalRoasted))
                .totalGreenBeanInputKg(round2(totalGreen))
                .totalOptimalCostVnd(BigDecimal.valueOf(Math.round(ww.totalOptimalCostVnd())))
                .naiveDailyRoastCostVnd(BigDecimal.valueOf(Math.round(ww.naiveDailyCostVnd())))
                .costSavingsPercent(round2(savingsPct))
                .zeroInventoryOrderingVerified(ww.zioVerified())
                .schedule(schedule)
                .storeAllocations(allocations)
                .build();
    }

    private static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}

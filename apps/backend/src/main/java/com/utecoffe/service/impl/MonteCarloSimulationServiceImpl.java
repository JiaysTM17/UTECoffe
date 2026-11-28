package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MonteCarloRushSimulationDto;
import com.utecoffe.dto.response.MonteCarloRushSimulationDto.IngredientStockoutRiskDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.MonteCarloSimulationService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Discrete-Event Monte Carlo Rush-Hour Queueing & BOM Stockout Risk Simulator:
 *  - Simulates R = 250 independent rush-hour trajectories using a deterministic seedable PRNG (SplittableRandom).
 *  - Models Non-Homogeneous Poisson Process (NHPP) arrivals with peak surge Bell curve
 *    and Log-Normal handcrafted brewing times (capturing heavy-tailed V60/Latte Art variance).
 *  - Computes Value-at-Risk (VaR_95), Conditional Tail Expectation (CVaR_95 / Expected Shortfall)
 *    of customer wait times, queue balking rate (when wait > 15 mins), and per-ingredient stockout probabilities.
 */
@Service
public class MonteCarloSimulationServiceImpl implements MonteCarloSimulationService {

    private static final int DEFAULT_REPLICATIONS = 250;
    private static final double BALKING_WAIT_THRESHOLD_MIN = 15.0;

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;

    public MonteCarloSimulationServiceImpl(StoreRepository storeRepository,
                                           StoreInventoryRepository storeInventoryRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
    }

    @Override
    public MonteCarloRushSimulationDto simulatePeakRushRisk(Long storeId, int activeBaristas, int windowMinutes) {
        Store store = storeRepository.findById(storeId != null ? storeId : 1L)
                .orElse(Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").build());

        int servers = Math.max(1, Math.min(activeBaristas, 12));
        int horizonMin = Math.max(30, Math.min(windowMinutes, 240));

        List<StoreInventory> inventories = storeInventoryRepository != null
                ? storeInventoryRepository.findByStoreId(store.getId())
                : Collections.emptyList();

        return runMonteCarloReplications(
                store.getId(),
                store.getName(),
                servers,
                horizonMin,
                DEFAULT_REPLICATIONS,
                0.68, // Peak arrival rate ~40.8 customers/hour baseline
                inventories,
                20261128L + store.getId()
        );
    }

    public static MonteCarloRushSimulationDto runMonteCarloReplications(
            Long storeId,
            String storeName,
            int servers,
            int horizonMinutes,
            int replications,
            double baseLambdaPerMin,
            List<StoreInventory> inventories,
            long seed) {

        int R = Math.max(20, replications);
        SplittableRandom rng = new SplittableRandom(seed);

        List<StoreInventory> trackedInv = inventories != null ? inventories : Collections.emptyList();
        int mIng = trackedInv.size();
        double[][] ingConsumedMatrix = new double[mIng][R];
        int[] ingStockoutHits = new int[mIng];
        int anyStockoutRuns = 0;

        List<Double> allCustomerWaits = new ArrayList<>(R * 40);
        long totalArrivalsAllRuns = 0;
        long totalBalkedAllRuns = 0;

        for (int rep = 0; rep < R; rep++) {
            double[] serverFreeAt = new double[servers];
            double t = 0.0;
            int cupsServedInRun = 0;

            while (t < horizonMinutes) {
                // Non-homogeneous surge factor peaking in the middle of the rush window (1.0 -> 1.35 -> 1.0)
                double progress = t / horizonMinutes;
                double surge = 1.0 + 0.35 * Math.sin(Math.PI * progress);
                double rate = Math.max(0.05, baseLambdaPerMin * surge);

                // Inverse-CDF Exponential inter-arrival time: -ln(U) / rate
                double u = Math.max(1e-9, rng.nextDouble());
                t += -Math.log(u) / rate;
                if (t >= horizonMinutes) break;

                totalArrivalsAllRuns++;

                // Find earliest free barista
                int bestServer = 0;
                for (int s = 1; s < servers; s++) {
                    if (serverFreeAt[s] < serverFreeAt[bestServer]) bestServer = s;
                }

                double projectedWait = Math.max(0.0, serverFreeAt[bestServer] - t);
                if (projectedWait > BALKING_WAIT_THRESHOLD_MIN) {
                    // Customer balks from overly long line with probability increasing in wait
                    if (rng.nextDouble() < 0.65) {
                        totalBalkedAllRuns++;
                        continue;
                    }
                }

                // Log-Normal handcrafted brew service time (mean ~2.45 mins, heavy right tail for V60 Pour-Over)
                double z = sampleStandardNormal(rng);
                double serviceDurationMin = Math.exp(0.80 + 0.38 * z);
                serviceDurationMin = Math.max(0.8, Math.min(9.0, serviceDurationMin));

                double startService = Math.max(t, serverFreeAt[bestServer]);
                serverFreeAt[bestServer] = startService + serviceDurationMin;
                allCustomerWaits.add(projectedWait);
                cupsServedInRun += (rng.nextDouble() < 0.30 ? 2 : 1);
            }

            boolean runHadStockout = false;
            for (int idx = 0; idx < mIng; idx++) {
                StoreInventory si = trackedInv.get(idx);
                Ingredient ing = si.getIngredient();
                double perCupUsage = estimateIngredientUsagePerCup(ing);
                double noise = 0.90 + 0.20 * rng.nextDouble();
                double consumed = cupsServedInRun * perCupUsage * noise;
                ingConsumedMatrix[idx][rep] = consumed;

                double stock = si.getCurrentStock() != null ? si.getCurrentStock().doubleValue() : 0.0;
                if (consumed > stock) {
                    ingStockoutHits[idx]++;
                    runHadStockout = true;
                }
            }
            if (runHadStockout) anyStockoutRuns++;
        }

        if (allCustomerWaits.isEmpty()) {
            allCustomerWaits.add(0.0);
        }
        Collections.sort(allCustomerWaits);
        int wSize = allCustomerWaits.size();

        double meanWait = allCustomerWaits.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double p50 = allCustomerWaits.get(wSize / 2);
        int p95Idx = Math.min(wSize - 1, (int) Math.floor(0.95 * wSize));
        double var95 = allCustomerWaits.get(p95Idx);

        // Conditional Tail Expectation CVaR_95 = E[W | W >= VaR_95]
        double tailSum = 0.0;
        int tailCount = 0;
        for (int k = p95Idx; k < wSize; k++) {
            tailSum += allCustomerWaits.get(k);
            tailCount++;
        }
        double cvar95 = tailCount > 0 ? (tailSum / tailCount) : var95;

        double balkRatePct = totalArrivalsAllRuns > 0
                ? round2((totalBalkedAllRuns * 100.0) / totalArrivalsAllRuns)
                : 0.0;
        double anyStockoutPct = round2((anyStockoutRuns * 100.0) / R);

        List<IngredientStockoutRiskDto> ingRisks = new ArrayList<>();
        for (int idx = 0; idx < mIng; idx++) {
            StoreInventory si = trackedInv.get(idx);
            Ingredient ing = si.getIngredient();
            if (ing == null) continue;
            double[] dist = ingConsumedMatrix[idx];
            Arrays.sort(dist);
            double p95Use = round1(dist[Math.min(R - 1, (int) Math.floor(0.95 * R))]);
            double probPct = round2((ingStockoutHits[idx] * 100.0) / R);
            double cur = si.getCurrentStock() != null ? si.getCurrentStock().doubleValue() : 0.0;

            ingRisks.add(IngredientStockoutRiskDto.builder()
                    .ingredientId(ing.getId())
                    .ingredientName(ing.getName())
                    .unit(ing.getUnit())
                    .currentStock(round1(cur))
                    .p95RushConsumption(p95Use)
                    .stockoutProbabilityPercent(probPct)
                    .riskStatus(probPct >= 25.0 ? "HIGH_STOCKOUT_RISK" : (probPct > 0.0 ? "WATCHLIST" : "SAFE_BUFFER"))
                    .build());
        }
        ingRisks.sort(Comparator.comparingDouble(IngredientStockoutRiskDto::getStockoutProbabilityPercent).reversed());

        String grade = (var95 <= 6.0 && anyStockoutPct < 5.0) ? "AAA_RESILIENT"
                : (var95 <= 10.0 && anyStockoutPct < 20.0 ? "A_STABLE" : "B_NEEDS_REINFORCEMENT");

        return MonteCarloRushSimulationDto.builder()
                .storeId(storeId)
                .storeName(storeName)
                .simulationReplications(R)
                .simulatedWindowMinutes(horizonMinutes)
                .activeBaristasSimulated(servers)
                .expectedArrivalsMean(round1((double) totalArrivalsAllRuns / R))
                .meanCustomerWaitMinutes(round2(meanWait))
                .medianWaitMinutesP50(round2(p50))
                .valueAtRiskWaitMinutesP95(round2(var95))
                .conditionalTailExpectationCvarP95(round2(cvar95))
                .queueBalkingRatePercent(balkRatePct)
                .anyStockoutProbabilityPercent(anyStockoutPct)
                .capacityResilienceGrade(grade)
                .algorithm("Non-Homogeneous Poisson + Log-Normal Discrete-Event Monte Carlo (VaR_95 & CVaR_95 Expected Shortfall)")
                .ingredientStockoutRisks(ingRisks)
                .build();
    }

    private static double sampleStandardNormal(SplittableRandom rng) {
        double u1 = Math.max(1e-12, rng.nextDouble());
        double u2 = rng.nextDouble();
        return Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
    }

    private static double estimateIngredientUsagePerCup(Ingredient ing) {
        if (ing == null || ing.getUnit() == null) return 15.0;
        String unit = ing.getUnit().toLowerCase();
        String name = ing.getName() != null ? ing.getName().toLowerCase() : "";
        if (name.contains("sữa") || name.contains("milk")) return 110.0;
        if (unit.contains("ml")) return 35.0;
        if (unit.contains("gram") || unit.equals("g")) return 18.0;
        return 1.0;
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
}

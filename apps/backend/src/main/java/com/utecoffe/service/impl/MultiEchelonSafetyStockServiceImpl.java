package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MultiEchelonInventoryDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.MultiEchelonSafetyStockService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Clark-Scarf / Graves-Willems Guaranteed Service Model (GSM) Multi-Echelon Inventory Optimizer.
 *
 * Balances Central Roastery Hub (lead time L_0) feeding K downstream cafés (lead time L_b)
 * by choosing hub outbound guaranteed service time s in [0, L_0]:
 *   SS_hub(s)    = z * sqrt(K) * sigma_b * sqrt(L_0 - s)
 *   SS_branch(s) = z * sigma_b * sqrt(s + L_b)
 * Minimizing chain-wide safety capital h_0*SS_hub + K*h_b*SS_branch relative to fully decoupled baseline.
 */
@Service
public class MultiEchelonSafetyStockServiceImpl implements MultiEchelonSafetyStockService {

    private final StoreRepository storeRepository;
    private final IngredientRepository ingredientRepository;
    private final StoreInventoryRepository storeInventoryRepository;

    public MultiEchelonSafetyStockServiceImpl(StoreRepository storeRepository,
                                               IngredientRepository ingredientRepository,
                                               StoreInventoryRepository storeInventoryRepository) {
        this.storeRepository = storeRepository;
        this.ingredientRepository = ingredientRepository;
        this.storeInventoryRepository = storeInventoryRepository;
    }

    public record GsmOptimizationResult(
            int optimalHubServiceDays,
            double hubSafetyStock,
            double perBranchSafetyStock,
            double naiveDecoupledCost,
            double gsmOptimalCost
    ) {}

    public static GsmOptimizationResult evaluateOptimalEchelonCut(
            int branchesK,
            int hubLeadDays,
            int branchLeadDays,
            double dailyBranchSigma,
            double unitCost,
            double serviceZ) {
        int K = Math.max(2, branchesK);
        int l0 = Math.max(1, hubLeadDays);
        int lb = Math.max(1, branchLeadDays);
        double hubHoldingRatio = 0.72; // Central warehouse cheaper per unit holding than downtown café backroom
        double h0 = unitCost * hubHoldingRatio;
        double hb = unitCost;

        // Naive decoupled: each echelon holds its full local lead time independently (hub holds L0, branch holds L0+Lb)
        double naiveHub = serviceZ * Math.sqrt(K) * dailyBranchSigma * Math.sqrt(l0);
        double naiveBranch = serviceZ * dailyBranchSigma * Math.sqrt(l0 + lb);
        double naiveCost = h0 * naiveHub + K * hb * naiveBranch;

        int bestS = 0;
        double bestHubSs = naiveHub;
        double bestBranchSs = serviceZ * dailyBranchSigma * Math.sqrt(lb);
        double bestCost = Double.POSITIVE_INFINITY;

        for (int s = 0; s <= l0; s++) {
            double ssHub = serviceZ * Math.sqrt(K) * dailyBranchSigma * Math.sqrt(Math.max(0, l0 - s));
            double ssBranch = serviceZ * dailyBranchSigma * Math.sqrt(s + lb);
            double totalCost = h0 * ssHub + K * hb * ssBranch;
            if (totalCost < bestCost) {
                bestCost = totalCost;
                bestS = s;
                bestHubSs = ssHub;
                bestBranchSs = ssBranch;
            }
        }
        return new GsmOptimizationResult(bestS, bestHubSs, bestBranchSs, naiveCost, bestCost);
    }

    @Override
    public MultiEchelonInventoryDto optimizeClarkScarfEchelon(double targetServiceZ) {
        double safeZ = Math.max(1.28, Math.min(2.58, targetServiceZ > 0 ? targetServiceZ : 1.96));
        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        int K = Math.max(2, stores != null && !stores.isEmpty() ? stores.size() : 3);

        List<Ingredient> ingredients = ingredientRepository != null ? ingredientRepository.findAll() : List.of();
        if (ingredients == null || ingredients.isEmpty()) {
            ingredients = List.of(
                    Ingredient.builder().id(1L).name("Cà phê hạt Arabica Cầu Đất").unit("kg").currentCostPrice(BigDecimal.valueOf(340_000)).build(),
                    Ingredient.builder().id(2L).name("Sữa tươi thanh trùng DalatMilk").unit("lít").currentCostPrice(BigDecimal.valueOf(38_000)).build(),
                    Ingredient.builder().id(3L).name("Siro Caramel Pháp").unit("chai").currentCostPrice(BigDecimal.valueOf(185_000)).build()
            );
        }

        Map<Long, Double> avgBranchStock = new HashMap<>();
        if (storeInventoryRepository != null && stores != null) {
            for (Store st : stores) {
                List<StoreInventory> list = storeInventoryRepository.findByStoreId(st.getId());
                if (list != null) {
                    for (StoreInventory inv : list) {
                        if (inv == null || inv.getIngredient() == null || inv.getIngredient().getId() == null) continue;
                        double ss = inv.getSafetyStock() != null ? inv.getSafetyStock().doubleValue() : 10.0;
                        avgBranchStock.merge(inv.getIngredient().getId(), ss / K, Double::sum);
                    }
                }
            }
        }

        List<MultiEchelonInventoryDto.EchelonSkuPolicy> policies = new ArrayList<>();
        double totalNaive = 0.0;
        double totalGsm = 0.0;

        for (Ingredient ing : ingredients) {
            double cost = ing.getCurrentCostPrice() != null && ing.getCurrentCostPrice().doubleValue() > 0
                    ? ing.getCurrentCostPrice().doubleValue() : 120_000.0;
            double sigma = Math.max(2.0, avgBranchStock.getOrDefault(ing.getId(), 8.0) * 0.45);
            GsmOptimizationResult res = evaluateOptimalEchelonCut(K, 5, 2, sigma, cost, safeZ);

            totalNaive += res.naiveDecoupledCost();
            totalGsm += res.gsmOptimalCost();
            double saved = Math.max(0.0, res.naiveDecoupledCost() - res.gsmOptimalCost());

            String action = res.optimalHubServiceDays() == 0
                    ? "POOL_AT_CENTRAL_HUB (Trữ đệm tập trung tại Hub trung tâm, chia hàng hàng ngày)"
                    : "HYBRID_BUFFERS (Giữ thời gian cam kết s=" + res.optimalHubServiceDays() + " ngày tại Hub)";

            policies.add(MultiEchelonInventoryDto.EchelonSkuPolicy.builder()
                    .ingredientId(ing.getId())
                    .ingredientName(ing.getName())
                    .unit(ing.getUnit())
                    .centralHubBaseStock(Math.round(res.hubSafetyStock() * 10.0) / 10.0)
                    .perBranchBaseStock(Math.round(res.perBranchSafetyStock() * 10.0) / 10.0)
                    .optimalHubServiceTimeDays(res.optimalHubServiceDays())
                    .workingCapitalSavedVnd(BigDecimal.valueOf(Math.round(saved)))
                    .replenishmentPolicy(action)
                    .build());
        }

        double pctSaved = totalNaive > 1e-6 ? Math.max(0.0, (totalNaive - totalGsm) / totalNaive * 100.0) : 0.0;
        return MultiEchelonInventoryDto.builder()
                .algorithm("Clark-Scarf / Guaranteed Service Model (GSM) Multi-Echelon Base-Stock")
                .activeBranches(K)
                .skusOptimized(policies.size())
                .naiveDecoupledCapitalVnd(BigDecimal.valueOf(Math.round(totalNaive)))
                .gsmOptimalEchelonCapitalVnd(BigDecimal.valueOf(Math.round(totalGsm)))
                .capitalReductionPercent(Math.round(pctSaved * 10.0) / 10.0)
                .skuPolicies(policies)
                .build();
    }
}

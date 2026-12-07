package com.utecoffe.service.impl;

import com.utecoffe.dto.response.LagrangianInventoryDualDto;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.LagrangianInventoryBalancerService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Lagrangian Dual Subgradient Relaxation Solver for Global Commissary Inventory Allocation.
 *
 * Maximizes concave log-fill-rate welfare across N store branches:
 *   max_{x_i >= 0}  sum_i ( v_i * ln(1 + x_i) - c_i * x_i )   s.t.  sum_i x_i <= B
 * via closed-form KKT primal response x_i(lambda) = clamp(v_i / (c_i + lambda) - 1, 0, cap_i)
 * and dual subgradient ascent lambda^{(t+1)} = max(0, lambda^{(t)} + alpha_t * (sum x_i - B)).
 */
@Service
public class LagrangianInventoryBalancerServiceImpl implements LagrangianInventoryBalancerService {

    private static final int SUBGRADIENT_STEPS = 220;

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;

    public LagrangianInventoryBalancerServiceImpl(StoreRepository storeRepository,
                                                  StoreInventoryRepository storeInventoryRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
    }

    public record BranchDemandSpec(Long storeId, String storeName, double currentStock,
                                   double safetyStock, double priorityWeight, double transferCost, double maxCap) {}

    public record DualRelaxationOutcome(double[] allocations, double optimalLambda, double primalUtility,
                                        double dualUpperBound, double dualityGap, int iterations) {}

    public static DualRelaxationOutcome solveLagrangianDual(List<BranchDemandSpec> branches, double globalBudget) {
        int n = branches != null ? branches.size() : 0;
        double cap = Math.max(0.0, globalBudget);
        if (n == 0 || cap <= 0.0) {
            return new DualRelaxationOutcome(new double[n], 0.0, 0.0, 0.0, 0.0, 0);
        }

        double totalPriority = branches.stream().mapToDouble(BranchDemandSpec::priorityWeight).sum();
        double lambda = Math.max(0.1, totalPriority / Math.max(1.0, 2.0 * (cap + n)));
        double bestDual = Double.POSITIVE_INFINITY;
        double bestLambda = lambda;

        for (int t = 1; t <= SUBGRADIENT_STEPS; t++) {
            double[] x = kktPrimalResponse(branches, lambda);
            double sumX = 0.0;
            double lagrangianVal = lambda * cap;
            for (int i = 0; i < n; i++) {
                BranchDemandSpec b = branches.get(i);
                sumX += x[i];
                lagrangianVal += b.priorityWeight() * Math.log(1.0 + x[i]) - (b.transferCost() + lambda) * x[i];
            }
            if (lagrangianVal < bestDual) {
                bestDual = lagrangianVal;
                bestLambda = lambda;
            }
            double violation = sumX - cap;
            double normalizedGrad = Math.max(-2.0, Math.min(2.0, violation / Math.max(1.0, cap)));
            double stepSize = 1.5 / Math.sqrt(t);
            lambda = Math.max(0.0, lambda + stepSize * normalizedGrad);
        }

        // Recover feasible primal projection respecting exact cap <= globalBudget
        double[] rawPrimal = kktPrimalResponse(branches, bestLambda);
        double totalRaw = Arrays.stream(rawPrimal).sum();
        double[] feasibleX = new double[n];
        if (totalRaw > cap && totalRaw > 1e-9) {
            double scale = cap / totalRaw;
            for (int i = 0; i < n; i++) {
                feasibleX[i] = round2(rawPrimal[i] * scale);
            }
        } else {
            for (int i = 0; i < n; i++) {
                feasibleX[i] = round2(rawPrimal[i]);
            }
        }

        double primalVal = 0.0;
        for (int i = 0; i < n; i++) {
            BranchDemandSpec b = branches.get(i);
            primalVal += b.priorityWeight() * Math.log(1.0 + feasibleX[i]) - b.transferCost() * feasibleX[i];
        }
        double dualBound = Math.max(primalVal, bestDual);
        double gap = Math.max(0.0, dualBound - primalVal);

        return new DualRelaxationOutcome(feasibleX, round4(bestLambda), round3(primalVal),
                round3(dualBound), round3(gap), SUBGRADIENT_STEPS);
    }

    private static double[] kktPrimalResponse(List<BranchDemandSpec> branches, double lambda) {
        int n = branches.size();
        double[] x = new double[n];
        for (int i = 0; i < n; i++) {
            BranchDemandSpec b = branches.get(i);
            double denom = Math.max(0.05, b.transferCost() + lambda);
            double star = (b.priorityWeight() / denom) - 1.0;
            x[i] = Math.max(0.0, Math.min(b.maxCap(), star));
        }
        return x;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    @Override
    public LagrangianInventoryDualDto balanceStoreInventoryDual(String sku, double commissaryCap) {
        double cap = commissaryCap > 0 ? commissaryCap : 180.0;
        List<Store> stores = storeRepository.findByIsActiveTrue();
        List<BranchDemandSpec> branches = new ArrayList<>();

        String resolvedName = "Arabica Cầu Đất Rang Mộc";
        String resolvedSku = (sku != null && !sku.isBlank()) ? sku.trim() : "BEAN-ARABICA-CD";
        String resolvedUnit = "kg";

        if (stores != null && !stores.isEmpty()) {
            for (Store s : stores) {
                List<StoreInventory> invList = storeInventoryRepository.findByStoreId(s.getId());
                StoreInventory target = null;
                if (invList != null) {
                    for (StoreInventory si : invList) {
                        if (si.getIngredient() != null && (sku == null || sku.isBlank()
                                || resolvedSku.equalsIgnoreCase(si.getIngredient().getSku()))) {
                            target = si;
                            break;
                        }
                    }
                }
                if (target != null && target.getIngredient() != null) {
                    resolvedName = target.getIngredient().getName();
                    resolvedSku = target.getIngredient().getSku();
                    if (target.getIngredient().getUnit() != null) {
                        resolvedUnit = target.getIngredient().getUnit();
                    }
                    double cur = target.getCurrentStock() != null ? target.getCurrentStock().doubleValue() : 10.0;
                    double safe = target.getSafetyStock() != null ? Math.max(10.0, target.getSafetyStock().doubleValue()) : 40.0;
                    double deficitRatio = Math.max(0.1, (safe - cur) / safe + 1.0);
                    double weight = 25.0 + 45.0 * deficitRatio;
                    branches.add(new BranchDemandSpec(s.getId(), s.getName(), cur, safe, weight, 0.12, Math.max(20.0, safe * 2.5)));
                }
            }
        }

        if (branches.isEmpty()) {
            branches = List.of(
                    new BranchDemandSpec(1L, "UTECoffe Thủ Đức Flagship", 12.0, 50.0, 96.0, 0.10, 120.0),
                    new BranchDemandSpec(2L, "UTECoffe Quận 1 Signature", 28.0, 55.0, 72.0, 0.16, 110.0),
                    new BranchDemandSpec(3L, "UTECoffe Bình Thạnh Campus", 8.0, 45.0, 108.0, 0.14, 100.0)
            );
        }

        DualRelaxationOutcome sol = solveLagrangianDual(branches, cap);
        List<LagrangianInventoryDualDto.StoreDualAllocation> allocDtos = new ArrayList<>();
        double totalAlloc = 0.0;
        for (int i = 0; i < branches.size(); i++) {
            BranchDemandSpec b = branches.get(i);
            double qty = sol.allocations()[i];
            totalAlloc += qty;
            double coverage = b.safetyStock() > 0 ? round2((b.currentStock() + qty) / b.safetyStock()) : 1.0;
            allocDtos.add(LagrangianInventoryDualDto.StoreDualAllocation.builder()
                    .storeId(b.storeId())
                    .storeName(b.storeName())
                    .currentStock(b.currentStock())
                    .safetyStock(b.safetyStock())
                    .urgentPriorityWeight(round2(b.priorityWeight()))
                    .allocatedTransferQty(qty)
                    .postTransferCoverageRatio(coverage)
                    .build());
        }

        return LagrangianInventoryDualDto.builder()
                .ingredientName(resolvedName)
                .sku(resolvedSku)
                .unit(resolvedUnit)
                .algorithm("Lagrangian Dual Subgradient Relaxation (KKT Closed-Form Supply Allocation)")
                .commissaryCapQuantity(cap)
                .optimalShadowPriceLambda(sol.optimalLambda())
                .primalUtilityObjective(sol.primalUtility())
                .dualUpperBoundObjective(sol.dualUpperBound())
                .dualityGap(sol.dualityGap())
                .subgradientIterations(sol.iterations())
                .totalAllocatedQuantity(round2(totalAlloc))
                .allocations(allocDtos)
                .build();
    }
}

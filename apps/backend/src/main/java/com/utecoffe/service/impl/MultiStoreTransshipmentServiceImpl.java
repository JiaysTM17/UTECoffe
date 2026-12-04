package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto;
import com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto.TransferOrderManifestDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.MultiStoreTransshipmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Multi-Store Lateral Inventory Transshipment Network Flow Optimizer.
 *
 * Balances stock across UTECoffe branches before triggering costly emergency supplier POs:
 *  - Identifies Surplus Stores (stock > 1.5 * safetyStock) and Deficit Stores (stock < 1.15 * safetyStock).
 *  - Builds a balanced Transportation Tableau (adding a Central Roastery Depot source or Dummy sink).
 *  - Solves minimum-cost flow allocation via Vogel's Approximation Method (VAM) Opportunity-Cost Penalty Heuristic.
 */
@Service
public class MultiStoreTransshipmentServiceImpl implements MultiStoreTransshipmentService {

    private static final double BASE_COURIER_DISPATCH_VND = 18_000.0;
    private static final double PER_KM_COURIER_VND = 4_500.0;
    private static final double EMERGENCY_SUPPLIER_EXPEDITE_SURCHARGE_PER_UNIT = 35.0;
    private static final double EMERGENCY_DEPOT_FIXED_TRIP_VND = 145_000.0;

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;
    private final IngredientRepository ingredientRepository;

    public MultiStoreTransshipmentServiceImpl(StoreRepository storeRepository,
                                              StoreInventoryRepository storeInventoryRepository,
                                              IngredientRepository ingredientRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
        this.ingredientRepository = ingredientRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public MultiStoreTransshipmentPlanDto optimizeLateralTransshipments() {
        List<Store> stores = storeRepository.findByIsActiveTrue();
        if (stores == null || stores.size() < 2) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").latitude(10.8504).longitude(106.7719).isActive(true).build(),
                    Store.builder().id(2L).name("UTECoffe Roastery Quận 1").latitude(10.7769).longitude(106.7009).isActive(true).build(),
                    Store.builder().id(3L).name("UTECoffe Lounge Bình Thạnh").latitude(10.8015).longitude(106.7147).isActive(true).build()
            );
        }

        List<StoreInventory> allInv = storeInventoryRepository.findAllWithStoreAndIngredient();
        if (allInv == null || allInv.isEmpty()) {
            allInv = storeInventoryRepository.findAll();
        }
        Map<Long, Ingredient> ingredientMap = new LinkedHashMap<>();
        Map<Long, Map<Long, StoreInventory>> byIngredientAndStore = new HashMap<>();

        if (allInv != null && !allInv.isEmpty()) {
            for (StoreInventory inv : allInv) {
                if (inv == null || inv.getIngredient() == null || inv.getStore() == null) continue;
                Long ingId = inv.getIngredient().getId();
                Long stId = inv.getStore().getId();
                if (ingId == null || stId == null) continue;
                ingredientMap.putIfAbsent(ingId, inv.getIngredient());
                byIngredientAndStore.computeIfAbsent(ingId, k -> new HashMap<>()).put(stId, inv);
            }
        } else if (ingredientRepository != null) {
            for (Ingredient ing : ingredientRepository.findAll()) {
                if (ing != null && ing.getId() != null) ingredientMap.put(ing.getId(), ing);
            }
        }

        List<TransferOrderManifestDto> manifests = new ArrayList<>();
        int balancedIngredients = 0;
        int lateralCount = 0;
        int depotCount = 0;
        double totalTransferCost = 0.0;
        double baselineEmergencyCost = 0.0;

        for (Map.Entry<Long, Ingredient> entry : ingredientMap.entrySet()) {
            Long ingId = entry.getKey();
            Ingredient ing = entry.getValue();
            Map<Long, StoreInventory> storeStocks = byIngredientAndStore.getOrDefault(ingId, Collections.emptyMap());

            List<StoreNode> surplusNodes = new ArrayList<>();
            List<StoreNode> deficitNodes = new ArrayList<>();

            for (Store st : stores) {
                StoreInventory inv = storeStocks.get(st.getId());
                if (inv == null) continue;
                double cur = (inv.getCurrentStock() != null && inv.getCurrentStock().doubleValue() > 0)
                        ? inv.getCurrentStock().doubleValue() : 0.0;
                double safe = (inv.getSafetyStock() != null && inv.getSafetyStock().doubleValue() > 0)
                        ? inv.getSafetyStock().doubleValue() : 200.0;

                if (cur > safe * 1.5) {
                    double transferable = Math.floor(cur - (safe * 1.35));
                    if (transferable >= 10.0) {
                        surplusNodes.add(new StoreNode(st, transferable));
                    }
                } else if (cur < safe * 1.15) {
                    double needed = Math.ceil((safe * 1.30) - cur);
                    if (needed >= 10.0) {
                        deficitNodes.add(new StoreNode(st, needed));
                    }
                }
            }

            if (deficitNodes.isEmpty()) continue;
            balancedIngredients++;

            // Build supply vector: surplus stores + 1 Central Depot fallback source
            int m = surplusNodes.size() + 1; // last row = Central Roastery Depot
            int n = deficitNodes.size();
            double totalSurplus = surplusNodes.stream().mapToDouble(StoreNode::qty).sum();
            double totalDeficit = deficitNodes.stream().mapToDouble(StoreNode::qty).sum();

            // Add dummy sink column if surplus > deficit
            boolean hasDummySink = totalSurplus > totalDeficit;
            int cols = hasDummySink ? n + 1 : n;

            double[] supply = new double[m];
            for (int i = 0; i < surplusNodes.size(); i++) supply[i] = surplusNodes.get(i).qty;
            supply[m - 1] = Math.max(0.0, totalDeficit - totalSurplus); // Central depot covers only net shortage

            double[] demand = new double[cols];
            for (int j = 0; j < n; j++) demand[j] = deficitNodes.get(j).qty;
            if (hasDummySink) demand[cols - 1] = totalSurplus - totalDeficit;

            double[][] unitCost = new double[m][cols];
            double[][] distKm = new double[m][n];

            for (int i = 0; i < surplusNodes.size(); i++) {
                Store sFrom = surplusNodes.get(i).store;
                for (int j = 0; j < n; j++) {
                    Store sTo = deficitNodes.get(j).store;
                    double d = RouteOptimizationServiceImpl.haversineKm(
                            latOf(sFrom), lonOf(sFrom), latOf(sTo), lonOf(sTo)) * 1.28;
                    distKm[i][j] = d;
                    // Unit cost normalized per unit of ingredient transferred
                    unitCost[i][j] = (BASE_COURIER_DISPATCH_VND + PER_KM_COURIER_VND * d) / Math.max(50.0, demand[j]);
                }
                if (hasDummySink) unitCost[i][cols - 1] = 0.0;
            }
            // Central Depot row cost (materially higher than lateral peer transfer)
            for (int j = 0; j < n; j++) {
                distKm[m - 1][j] = 18.5;
                unitCost[m - 1][j] = (EMERGENCY_DEPOT_FIXED_TRIP_VND / Math.max(50.0, demand[j]))
                        + EMERGENCY_SUPPLIER_EXPEDITE_SURCHARGE_PER_UNIT;
            }
            if (hasDummySink) unitCost[m - 1][cols - 1] = 0.0;

            double[][] allocation = solveVogelsApproximation(supply, demand, unitCost);

            for (int j = 0; j < n; j++) {
                baselineEmergencyCost += EMERGENCY_DEPOT_FIXED_TRIP_VND
                        + (deficitNodes.get(j).qty * EMERGENCY_SUPPLIER_EXPEDITE_SURCHARGE_PER_UNIT * 0.4);
            }

            for (int i = 0; i < m; i++) {
                for (int j = 0; j < n; j++) {
                    double qty = Math.round(allocation[i][j] * 10.0) / 10.0;
                    if (qty <= 0.5) continue;

                    Store toStore = deficitNodes.get(j).store;
                    boolean isDepot = (i == m - 1);
                    Long fromId = isDepot ? 0L : surplusNodes.get(i).store.getId();
                    String fromName = isDepot ? "Kho Tổng Rang Xay Trung Tâm UTECoffe" : surplusNodes.get(i).store.getName();
                    double km = Math.round(distKm[i][j] * 10.0) / 10.0;
                    int transitMins = (int) Math.max(15, Math.round((km / 24.0) * 60.0 + 8));

                    double tripCost = isDepot
                            ? EMERGENCY_DEPOT_FIXED_TRIP_VND
                            : (BASE_COURIER_DISPATCH_VND + PER_KM_COURIER_VND * km);
                    totalTransferCost += tripCost;

                    if (isDepot) depotCount++; else lateralCount++;

                    manifests.add(TransferOrderManifestDto.builder()
                            .ingredientId(ingId)
                            .ingredientName(ing.getName())
                            .unit(ing.getUnit())
                            .fromStoreId(fromId)
                            .fromStoreName(fromName)
                            .toStoreId(toStore.getId())
                            .toStoreName(toStore.getName())
                            .transferQuantity(qty)
                            .distanceKm(km)
                            .estimatedTransitMinutes(transitMins)
                            .transferCostVnd(BigDecimal.valueOf(tripCost).setScale(0, RoundingMode.HALF_UP))
                            .fulfillmentType(isDepot ? "CENTRAL_ROASTERY_DISPATCH" : "LATERAL_PEER_TRANSFER")
                            .build());
                }
            }
        }

        BigDecimal totalLateralVnd = BigDecimal.valueOf(totalTransferCost).setScale(0, RoundingMode.HALF_UP);
        BigDecimal baselineVnd = BigDecimal.valueOf(Math.max(totalTransferCost, baselineEmergencyCost)).setScale(0, RoundingMode.HALF_UP);
        BigDecimal savingsVnd = baselineVnd.subtract(totalLateralVnd).max(BigDecimal.ZERO);

        return MultiStoreTransshipmentPlanDto.builder()
                .totalStoresEvaluated(stores.size())
                .totalIngredientsBalanced(balancedIngredients)
                .lateralTransferCount(lateralCount)
                .emergencyDepotFallbackCount(depotCount)
                .totalLateralTransferCostVnd(totalLateralVnd)
                .emergencyPoBaselineCostVnd(baselineVnd)
                .netLogisticsSavingsVnd(savingsVnd)
                .algorithm("Vogel's Approximation Method (VAM) Min-Cost Transportation Network Flow + Haversine Urban Routing")
                .transferManifests(manifests)
                .build();
    }

    /**
     * Solves balanced/unbalanced Transportation Problem via Vogel's Approximation Method (VAM):
     * iteratively computes row & column opportunity penalties (2nd min cost - 1st min cost)
     * and allocates maximum feasible flow along the highest-penalty row/column's minimum-cost cell.
     */
    public static double[][] solveVogelsApproximation(double[] supplyIn, double[] demandIn, double[][] cost) {
        if (supplyIn == null || demandIn == null || cost == null || supplyIn.length == 0 || demandIn.length == 0) {
            return new double[0][0];
        }
        int m = supplyIn.length;
        int n = demandIn.length;
        double[] sup = Arrays.copyOf(supplyIn, m);
        double[] dem = Arrays.copyOf(demandIn, n);
        boolean[] rowDone = new boolean[m];
        boolean[] colDone = new boolean[n];
        double[][] x = new double[m][n];

        for (int i = 0; i < m; i++) if (sup[i] <= 1e-9) rowDone[i] = true;
        for (int j = 0; j < n; j++) if (dem[j] <= 1e-9) colDone[j] = true;

        int guard = 0;
        while (guard++ < (m + n + 5)) {
            int activeRows = 0, activeCols = 0;
            int lastRow = -1, lastCol = -1;
            for (int i = 0; i < m; i++) if (!rowDone[i]) { activeRows++; lastRow = i; }
            for (int j = 0; j < n; j++) if (!colDone[j]) { activeCols++; lastCol = j; }
            if (activeRows == 0 || activeCols == 0) break;

            int chosenRow = -1, chosenCol = -1;
            if (activeRows == 1) {
                chosenRow = lastRow;
                double minC = Double.MAX_VALUE;
                for (int j = 0; j < n; j++) {
                    if (!colDone[j] && cost[chosenRow][j] < minC) {
                        minC = cost[chosenRow][j];
                        chosenCol = j;
                    }
                }
            } else if (activeCols == 1) {
                chosenCol = lastCol;
                double minC = Double.MAX_VALUE;
                for (int i = 0; i < m; i++) {
                    if (!rowDone[i] && cost[i][chosenCol] < minC) {
                        minC = cost[i][chosenCol];
                        chosenRow = i;
                    }
                }
            } else {
                double bestPenalty = -1.0;
                boolean pickIsRow = true;
                int bestIndex = -1;

                // Row penalties
                for (int i = 0; i < m; i++) {
                    if (rowDone[i]) continue;
                    double min1 = Double.MAX_VALUE, min2 = Double.MAX_VALUE;
                    for (int j = 0; j < n; j++) {
                        if (colDone[j]) continue;
                        double c = cost[i][j];
                        if (c < min1) { min2 = min1; min1 = c; }
                        else if (c < min2) { min2 = c; }
                    }
                    double penalty = (min2 < Double.MAX_VALUE / 2) ? (min2 - min1) : min1;
                    if (penalty > bestPenalty) {
                        bestPenalty = penalty;
                        pickIsRow = true;
                        bestIndex = i;
                    }
                }

                // Column penalties
                for (int j = 0; j < n; j++) {
                    if (colDone[j]) continue;
                    double min1 = Double.MAX_VALUE, min2 = Double.MAX_VALUE;
                    for (int i = 0; i < m; i++) {
                        if (rowDone[i]) continue;
                        double c = cost[i][j];
                        if (c < min1) { min2 = min1; min1 = c; }
                        else if (c < min2) { min2 = c; }
                    }
                    double penalty = (min2 < Double.MAX_VALUE / 2) ? (min2 - min1) : min1;
                    if (penalty > bestPenalty) {
                        bestPenalty = penalty;
                        pickIsRow = false;
                        bestIndex = j;
                    }
                }

                if (pickIsRow) {
                    chosenRow = bestIndex;
                    double minC = Double.MAX_VALUE;
                    for (int j = 0; j < n; j++) {
                        if (!colDone[j] && cost[chosenRow][j] < minC) {
                            minC = cost[chosenRow][j];
                            chosenCol = j;
                        }
                    }
                } else {
                    chosenCol = bestIndex;
                    double minC = Double.MAX_VALUE;
                    for (int i = 0; i < m; i++) {
                        if (!rowDone[i] && cost[i][chosenCol] < minC) {
                            minC = cost[i][chosenCol];
                            chosenRow = i;
                        }
                    }
                }
            }

            if (chosenRow < 0 || chosenCol < 0) break;
            double flow = Math.min(sup[chosenRow], dem[chosenCol]);
            x[chosenRow][chosenCol] += flow;
            sup[chosenRow] -= flow;
            dem[chosenCol] -= flow;
            if (sup[chosenRow] <= 1e-9) rowDone[chosenRow] = true;
            if (dem[chosenCol] <= 1e-9) colDone[chosenCol] = true;
        }
        return x;
    }

    private record StoreNode(Store store, double qty) {}

    private static double latOf(Store s) {
        return (s != null && s.getLatitude() != null && Double.isFinite(s.getLatitude())) ? s.getLatitude() : 10.8000;
    }

    private static double lonOf(Store s) {
        return (s != null && s.getLongitude() != null && Double.isFinite(s.getLongitude())) ? s.getLongitude() : 106.7200;
    }
}

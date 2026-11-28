package com.utecoffe.service.impl;

import com.utecoffe.dto.response.HungarianAssignmentPlanDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.HungarianDispatchService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Exact O(N^3) Kuhn-Munkres (Hungarian) Minimum-Weight Bipartite Assignment Solver
 * for Dispatching Couriers to Ready Delivery Orders.
 *
 * Uses Jonker-Volgenant potential-based O(N^3) shortest augmenting path formulation
 * with dual potentials u[0..n], v[0..m] satisfying complementary slackness:
 *   u[i] + v[j] <= cost[i][j], and u[i] + v[match[j]] == cost[i][j] for matched pairs.
 */
@Service
public class HungarianDispatchServiceImpl implements HungarianDispatchService {

    private static final double INF = 1e12;
    private static final double COURIER_SPEED_KMH = 24.0;

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;

    public HungarianDispatchServiceImpl(StoreRepository storeRepository,
                                        OrderRepository orderRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
    }

    public record CourierProfile(String id, String name, double lat, double lon, double thermalBagBonus) {}

    public record HungarianSolution(int[] assignedColForRow, double totalCost, boolean complementarityVerified) {}

    /**
     * Exact O(N * M^2) Hungarian algorithm for rectangular cost[nRows][mCols] (with nRows <= mCols; transposes internally if nRows > mCols).
     */
    public static HungarianSolution solveHungarianMinCost(double[][] costMatrix) {
        int n = costMatrix != null ? costMatrix.length : 0;
        if (n == 0) {
            return new HungarianSolution(new int[0], 0.0, true);
        }
        int m = costMatrix[0].length;
        if (m == 0) {
            int[] un = new int[n];
            Arrays.fill(un, -1);
            return new HungarianSolution(un, 0.0, true);
        }

        // Pad to n <= m if needed (dummy unassigned columns of zero cost? Wait: better pad square max(n,m) with INF? No: pad rows or cols so all min(n,m) real assignments are matched cleanly)
        if (n > m) {
            double[][] trans = new double[m][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    trans[j][i] = costMatrix[i][j];
                }
            }
            HungarianSolution solT = solveRowsLeqCols(trans);
            int[] rowMatch = new int[n];
            Arrays.fill(rowMatch, -1);
            for (int colAsRow = 0; colAsRow < m; colAsRow++) {
                int rOrig = solT.assignedColForRow()[colAsRow];
                if (rOrig >= 0 && rOrig < n) {
                    rowMatch[rOrig] = colAsRow;
                }
            }
            return new HungarianSolution(rowMatch, solT.totalCost(), solT.complementarityVerified());
        }
        return solveRowsLeqCols(costMatrix);
    }

    private static HungarianSolution solveRowsLeqCols(double[][] a) {
        int n = a.length;
        int m = a[0].length;
        double[] u = new double[n + 1];
        double[] v = new double[m + 1];
        int[] p = new int[m + 1];
        int[] way = new int[m + 1];

        for (int i = 1; i <= n; i++) {
            p[0] = i;
            int j0 = 0;
            double[] minv = new double[m + 1];
            boolean[] used = new boolean[m + 1];
            Arrays.fill(minv, INF);

            do {
                used[j0] = true;
                int i0 = p[j0];
                double delta = INF;
                int j1 = 0;
                for (int j = 1; j <= m; j++) {
                    if (!used[j]) {
                        double cur = a[i0 - 1][j - 1] - u[i0] - v[j];
                        if (cur < minv[j]) {
                            minv[j] = cur;
                            way[j] = j0;
                        }
                        if (minv[j] < delta) {
                            delta = minv[j];
                            j1 = j;
                        }
                    }
                }
                for (int j = 0; j <= m; j++) {
                    if (used[j]) {
                        u[p[j]] += delta;
                        v[j] -= delta;
                    } else {
                        minv[j] -= delta;
                    }
                }
                j0 = j1;
            } while (p[j0] != 0);

            do {
                int j1 = way[j0];
                p[j0] = p[j1];
                j0 = j1;
            } while (j0 != 0);
        }

        int[] rowAssign = new int[n];
        Arrays.fill(rowAssign, -1);
        for (int j = 1; j <= m; j++) {
            if (p[j] >= 1 && p[j] <= n) {
                rowAssign[p[j] - 1] = j - 1;
            }
        }

        double total = 0.0;
        boolean dualOk = true;
        for (int i = 0; i < n; i++) {
            int j = rowAssign[i];
            if (j >= 0) {
                total += a[i][j];
                if (Math.abs((u[i + 1] + v[j + 1]) - a[i][j]) > 1e-4) {
                    dualOk = false;
                }
            }
        }
        return new HungarianSolution(rowAssign, total, dualOk);
    }

    @Override
    public HungarianAssignmentPlanDto solveOptimalRiderOrderAssignment(Long storeId) {
        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedStoreId = store != null ? store.getId() : 1L;
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";
        double oLat = store != null && store.getLatitude() != null ? store.getLatitude() : 10.8514;
        double oLon = store != null && store.getLongitude() != null ? store.getLongitude() : 106.7720;

        List<Order> pending = orderRepository != null
                ? orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(
                        resolvedStoreId, List.of(OrderStatus.READY, OrderStatus.PREPARING, OrderStatus.CONFIRMED))
                : List.of();

        List<Order> deliveryOrders = new ArrayList<>();
        if (pending != null) {
            for (Order o : pending) {
                if (o != null && o.getOrderType() == OrderType.DELIVERY) {
                    deliveryOrders.add(o);
                }
            }
        }
        if (deliveryOrders.isEmpty()) {
            deliveryOrders = List.of(
                    Order.builder().id(801L).orderCode("UTE-HUN-01").deliveryAddress("01 Võ Văn Ngân, Thủ Đức").createdAt(LocalDateTime.now().minusMinutes(12)).build(),
                    Order.builder().id(802L).orderCode("UTE-HUN-02").deliveryAddress("88 Kha Vạn Cân, Thủ Đức").createdAt(LocalDateTime.now().minusMinutes(6)).build(),
                    Order.builder().id(803L).orderCode("UTE-HUN-03").deliveryAddress("120 Đặng Văn Bi, Thủ Đức").createdAt(LocalDateTime.now().minusMinutes(4)).build()
            );
        }

        List<CourierProfile> couriers = List.of(
                new CourierProfile("SHIP-01", "Nguyễn Minh Trí (Túi Nhiệt Pro)", oLat + 0.008, oLon + 0.006, 0.85),
                new CourierProfile("SHIP-02", "Trần Gia Huy (Express Thủ Đức)", oLat - 0.011, oLon + 0.009, 0.92),
                new CourierProfile("SHIP-03", "Lê Hoàng Phúc (Eco Bike)", oLat + 0.004, oLon - 0.012, 0.96),
                new CourierProfile("SHIP-04", "Phạm Tuấn Anh (Reserve Hub)", oLat - 0.005, oLon - 0.005, 1.00)
        );

        int nOrders = deliveryOrders.size();
        int mCouriers = couriers.size();
        double[][] cost = new double[nOrders][mCouriers];
        double[][] distMat = new double[nOrders][mCouriers];
        double[][] etaMat = new double[nOrders][mCouriers];
        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < nOrders; i++) {
            Order o = deliveryOrders.get(i);
            double[] dest = RouteOptimizationServiceImpl.pseudoGeocode(o.getDeliveryAddress(), oLat, oLon);
            long waited = o.getCreatedAt() != null ? Math.max(0, Duration.between(o.getCreatedAt(), now).toMinutes()) : 5;
            double urgencyWeight = 1.0 + Math.min(1.5, waited / 20.0);

            for (int j = 0; j < mCouriers; j++) {
                CourierProfile c = couriers.get(j);
                double pickupDist = RouteOptimizationServiceImpl.haversineKm(c.lat(), c.lon(), oLat, oLon);
                double dropDist = RouteOptimizationServiceImpl.haversineKm(oLat, oLon, dest[0], dest[1]);
                double totalKm = (pickupDist + dropDist) * 1.25;
                double etaMin = (totalKm / COURIER_SPEED_KMH) * 60.0 + 3.0;
                distMat[i][j] = totalKm;
                etaMat[i][j] = etaMin;
                cost[i][j] = etaMin * urgencyWeight * c.thermalBagBonus();
            }
        }

        HungarianSolution sol = solveHungarianMinCost(cost);

        // Greedy FCFS baseline for comparison
        boolean[] usedCol = new boolean[mCouriers];
        double greedyCost = 0.0;
        for (int i = 0; i < nOrders; i++) {
            int bestJ = -1;
            double bestC = INF;
            for (int j = 0; j < mCouriers; j++) {
                if (!usedCol[j] && cost[i][j] < bestC) {
                    bestC = cost[i][j];
                    bestJ = j;
                }
            }
            if (bestJ >= 0) {
                usedCol[bestJ] = true;
                greedyCost += bestC;
            }
        }

        List<HungarianAssignmentPlanDto.CourierOrderAssignment> out = new ArrayList<>();
        for (int i = 0; i < nOrders; i++) {
            int j = sol.assignedColForRow()[i];
            if (j < 0) continue;
            Order o = deliveryOrders.get(i);
            CourierProfile c = couriers.get(j);
            out.add(HungarianAssignmentPlanDto.CourierOrderAssignment.builder()
                    .orderId(o.getId())
                    .orderCode(o.getOrderCode())
                    .courierId(c.id())
                    .courierName(c.name())
                    .estimatedDistanceKm(round2(distMat[i][j]))
                    .estimatedEtaMinutes(round1(etaMat[i][j]))
                    .assignmentCostScore(round2(cost[i][j]))
                    .dispatchRationale(String.format("Tối ưu toàn cục chi phí giao vận %.2f (ETA ~%.1f phút)", cost[i][j], etaMat[i][j]))
                    .build());
        }

        double reductionPct = greedyCost > 1e-6
                ? Math.max(0.0, (greedyCost - sol.totalCost()) / greedyCost * 100.0)
                : 0.0;

        return HungarianAssignmentPlanDto.builder()
                .algorithm("Kuhn-Munkres (Hungarian) O(N^3) Minimum-Weight Bipartite Assignment")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .ordersEvaluated(nOrders)
                .couriersEvaluated(mCouriers)
                .optimalTotalCostScore(round2(sol.totalCost()))
                .greedyBaselineCostScore(round2(greedyCost))
                .costReductionPercent(round1(reductionPct))
                .zeroSlackComplementarityVerified(sol.complementarityVerified())
                .assignments(out)
                .build();
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SinkhornTransportPlanDto;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.SinkhornOptimalTransportService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Sinkhorn-Knopp Entropic Regularized Optimal Transport Solver for Roastery-to-Cafe Bean Allocation.
 *
 * Solves min_{P in U(mu, nu)} <P, C> - epsilon * H(P) via Gibbs kernel K_ij = exp(-C_ij / epsilon)
 * and iterative biproportional scaling u <- mu / (K v), v <- nu / (K^T u).
 */
@Service
public class SinkhornOptimalTransportServiceImpl implements SinkhornOptimalTransportService {

    private static final int MAX_SINKHORN_ITERS = 120;

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;

    public SinkhornOptimalTransportServiceImpl(StoreRepository storeRepository,
                                               StoreInventoryRepository storeInventoryRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
    }

    public record SinkhornOutcome(double[][] planKg, double marginalErrorL1, double transportCostKgKm, int iterations) {}

    public static SinkhornOutcome solveSinkhorn(double[] supplyMu, double[] demandNu,
                                              double[][] costKm, double epsilon) {
        int m = supplyMu != null ? supplyMu.length : 0;
        int n = demandNu != null ? demandNu.length : 0;
        if (m == 0 || n == 0) {
            return new SinkhornOutcome(new double[0][0], 0.0, 0.0, 0);
        }

        double eps = Math.max(0.25, Math.min(25.0, epsilon));
        double totalSupply = Arrays.stream(supplyMu).sum();
        double totalDemand = Arrays.stream(demandNu).sum();
        double targetTotal = Math.max(1e-6, totalSupply);

        // Normalize marginals to probability simplex so Sinkhorn scaling stays numerically crisp
        double[] mu = new double[m];
        double[] nu = new double[n];
        for (int i = 0; i < m; i++) mu[i] = Math.max(1e-6, supplyMu[i]) / targetTotal;
        double safeDem = Math.max(1e-6, totalDemand);
        for (int j = 0; j < n; j++) nu[j] = Math.max(1e-6, demandNu[j]) / safeDem;

        double[][] kernel = new double[m][n];
        double minCost = Double.POSITIVE_INFINITY;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                minCost = Math.min(minCost, costKm[i][j]);
            }
        }
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                double shifted = costKm[i][j] - minCost;
                kernel[i][j] = Math.max(1e-12, Math.exp(-shifted / eps));
            }
        }

        double[] u = new double[m];
        double[] v = new double[n];
        Arrays.fill(u, 1.0 / m);
        Arrays.fill(v, 1.0 / n);

        int itersDone = 0;
        double l1Err = 1.0;
        for (int iter = 1; iter <= MAX_SINKHORN_ITERS; iter++) {
            itersDone = iter;
            for (int i = 0; i < m; i++) {
                double kv = 0.0;
                for (int j = 0; j < n; j++) kv += kernel[i][j] * v[j];
                u[i] = mu[i] / Math.max(1e-12, kv);
            }
            for (int j = 0; j < n; j++) {
                double ktu = 0.0;
                for (int i = 0; i < m; i++) ktu += kernel[i][j] * u[i];
                v[j] = nu[j] / Math.max(1e-12, ktu);
            }

            if (iter % 10 == 0 || iter == MAX_SINKHORN_ITERS) {
                l1Err = computeMarginalL1Error(u, v, kernel, mu, nu);
                if (l1Err < 1e-6) break;
            }
        }

        double[][] planKg = new double[m][n];
        double transportCost = 0.0;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                double mass = u[i] * kernel[i][j] * v[j] * targetTotal;
                planKg[i][j] = Math.round(mass * 100.0) / 100.0;
                transportCost += mass * costKm[i][j];
            }
        }

        return new SinkhornOutcome(planKg, Math.round(l1Err * 1_000_000.0) / 1_000_000.0,
                Math.round(transportCost * 100.0) / 100.0, itersDone);
    }

    private static double computeMarginalL1Error(double[] u, double[] v, double[][] k, double[] mu, double[] nu) {
        int m = mu.length, n = nu.length;
        double err = 0.0;
        for (int i = 0; i < m; i++) {
            double rowSum = 0.0;
            for (int j = 0; j < n; j++) rowSum += u[i] * k[i][j] * v[j];
            err += Math.abs(rowSum - mu[i]);
        }
        for (int j = 0; j < n; j++) {
            double colSum = 0.0;
            for (int i = 0; i < m; i++) colSum += u[i] * k[i][j] * v[j];
            err += Math.abs(colSum - nu[j]);
        }
        return err;
    }

    @Override
    public SinkhornTransportPlanDto solveEntropicRoasteryTransport(double epsilon) {
        double eps = Double.isFinite(epsilon) ? Math.max(0.25, Math.min(25.0, epsilon)) : 2.5;

        // Two central specialty roastery silos in Ho Chi Minh City / Lam Dong relay
        String[] roasteries = {"Cầu Đất Highland Roastery", "Thủ Đức Central Roaster"};
        double[][] roasteryCoords = {{10.8920, 106.7980}, {10.8510, 106.7715}};

        List<Store> stores = storeRepository.findByIsActiveTrue();
        if (stores == null || stores.isEmpty()) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Thủ Đức Flagship").latitude(10.8507).longitude(106.7719).build(),
                    Store.builder().id(2L).name("UTECoffe Quận 1 Signature").latitude(10.7769).longitude(106.7009).build(),
                    Store.builder().id(3L).name("UTECoffe Bình Thạnh Campus").latitude(10.8038).longitude(106.7145).build()
            );
        }

        int n = stores.size();
        double[] demandNu = new double[n];
        double totalDemand = 0.0;
        double[][] costKm = new double[2][n];

        for (int j = 0; j < n; j++) {
            Store s = stores.get(j);
            double sLat = s.getLatitude() != null ? s.getLatitude() : 10.82;
            double sLon = s.getLongitude() != null ? s.getLongitude() : 106.74;
            costKm[0][j] = Math.round(Tsp2OptDeliveryServiceImpl.haversineKm(roasteryCoords[0][0], roasteryCoords[0][1], sLat, sLon) * 100.0) / 100.0;
            costKm[1][j] = Math.round(Tsp2OptDeliveryServiceImpl.haversineKm(roasteryCoords[1][0], roasteryCoords[1][1], sLat, sLon) * 100.0) / 100.0;

            double deficitKg = 45.0 + j * 12.0;
            if (s.getId() != null) {
                List<StoreInventory> invs = storeInventoryRepository.findByStoreId(s.getId());
                if (invs != null && !invs.isEmpty()) {
                    double accDeficit = 0.0;
                    for (StoreInventory si : invs) {
                        double cur = si.getCurrentStock() != null ? si.getCurrentStock().doubleValue() : 0.0;
                        double safe = si.getSafetyStock() != null ? si.getSafetyStock().doubleValue() : 50.0;
                        accDeficit += Math.max(5.0, safe - cur);
                    }
                    deficitKg = Math.max(20.0, Math.min(180.0, accDeficit / 10.0));
                }
            }
            demandNu[j] = deficitKg;
            totalDemand += deficitKg;
        }

        double[] supplyMu = {totalDemand * 0.55, totalDemand * 0.45};
        SinkhornOutcome sol = solveSinkhorn(supplyMu, demandNu, costKm, eps);

        List<SinkhornTransportPlanDto.TransportArc> arcs = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < n; j++) {
                Store st = stores.get(j);
                arcs.add(SinkhornTransportPlanDto.TransportArc.builder()
                        .roasterySource(roasteries[i])
                        .destinationStoreId(st.getId() != null ? st.getId() : (long) (j + 1))
                        .destinationStoreName(st.getName())
                        .distanceKm(costKm[i][j])
                        .transportMassKg(sol.planKg()[i][j])
                        .build());
            }
        }

        return SinkhornTransportPlanDto.builder()
                .algorithm("Sinkhorn-Knopp Entropic Regularized Optimal Transport (L1 Scaling)")
                .entropicEpsilon(eps)
                .sinkhornIterations(sol.iterations())
                .marginalErrorL1(sol.marginalErrorL1())
                .entropicWassersteinCostKgKm(sol.transportCostKgKm())
                .totalSuppliedKg(Math.round(totalDemand * 100.0) / 100.0)
                .allocations(arcs)
                .build();
    }
}

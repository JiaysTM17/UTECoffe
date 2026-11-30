package com.utecoffe.service.impl;

import com.utecoffe.dto.response.BranchTransferRelayDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.BellmanFordTransferRelayService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Bellman-Ford Shortest-Path Multi-Hop Refrigerated Transfer & Spoilage-Adjusted Relay Solver.
 *
 * Evaluates whether sending fresh pastries/cold-brew across branches directly or via an
 * intermediate consolidated shuttle relay branch lowers total freight + cold-chain spoilage cost.
 */
@Service
public class BellmanFordTransferRelayServiceImpl implements BellmanFordTransferRelayService {

    private final StoreRepository storeRepository;

    public BellmanFordTransferRelayServiceImpl(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public record DirectedEdge(int from, int to, double costVnd) {}

    public record BellmanFordOutcome(double[] minDist, int[] predecessor) {}

    public static BellmanFordOutcome solveBellmanFordShortestPaths(int nVertices, List<DirectedEdge> edges, int sourceIdx) {
        double[] dist = new double[nVertices];
        int[] prev = new int[nVertices];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        if (sourceIdx >= 0 && sourceIdx < nVertices) {
            dist[sourceIdx] = 0.0;
        }

        for (int iter = 0; iter < nVertices - 1; iter++) {
            boolean relaxed = false;
            for (DirectedEdge e : edges) {
                if (Double.isInfinite(dist[e.from()])) continue;
                double cand = dist[e.from()] + e.costVnd();
                if (cand + 1e-6 < dist[e.to()]) {
                    dist[e.to()] = cand;
                    prev[e.to()] = e.from();
                    relaxed = true;
                }
            }
            if (!relaxed) break;
        }
        return new BellmanFordOutcome(dist, prev);
    }

    @Override
    public BranchTransferRelayDto computeMinCostTransferRelays(Long sourceStoreId) {
        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        if (stores == null || stores.size() < 3) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").latitude(10.8506).longitude(106.7719).build(),
                    Store.builder().id(2L).name("UTECoffe Garden Bình Thạnh").latitude(10.8020).longitude(106.7145).build(),
                    Store.builder().id(3L).name("UTECoffe Roastery Quận 1").latitude(10.7769).longitude(106.7009).build(),
                    Store.builder().id(4L).name("UTECoffe Phú Mỹ Hưng Quận 7").latitude(10.7295).longitude(106.7091).build()
            );
        }

        int n = stores.size();
        int srcIdx = 0;
        if (sourceStoreId != null) {
            for (int i = 0; i < n; i++) {
                if (sourceStoreId.equals(stores.get(i).getId())) {
                    srcIdx = i;
                    break;
                }
            }
        }

        List<DirectedEdge> edges = new ArrayList<>();
        double[][] directCost = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                Store a = stores.get(i);
                Store b = stores.get(j);
                double km = MinimumSpanningStoreNetworkServiceImpl.haversineKm(
                        a.getLatitude() != null ? a.getLatitude() : 10.78,
                        a.getLongitude() != null ? a.getLongitude() : 106.70,
                        b.getLatitude() != null ? b.getLatitude() : 10.82,
                        b.getLongitude() != null ? b.getLongitude() : 106.75);
                // Direct solo courier has fixed dispatch overhead + non-linear cold-pack penalty for long hops (> 9km)
                double longHaulSurcharge = km > 9.0 ? Math.pow(km - 9.0, 1.55) * 9_500.0 : 0.0;
                double c = Math.round((25_000.0 + km * 11_000.0 + longHaulSurcharge) / 100.0) * 100.0;
                directCost[i][j] = c;
                edges.add(new DirectedEdge(i, j, c));
            }
        }

        BellmanFordOutcome res = solveBellmanFordShortestPaths(n, edges, srcIdx);
        List<BranchTransferRelayDto.RelayRoutePlan> routes = new ArrayList<>();
        double sumSavings = 0.0;
        int destCount = 0;

        for (int dest = 0; dest < n; dest++) {
            if (dest == srcIdx) continue;
            List<String> pathNames = new ArrayList<>();
            int cur = dest;
            int guard = 0;
            while (cur != -1 && guard++ <= n) {
                pathNames.add(stores.get(cur).getName());
                if (cur == srcIdx) break;
                cur = res.predecessor()[cur];
            }
            Collections.reverse(pathNames);

            double direct = directCost[srcIdx][dest];
            double optimal = Double.isFinite(res.minDist()[dest]) ? res.minDist()[dest] : direct;
            double saved = Math.max(0.0, direct - optimal);
            sumSavings += saved;
            destCount++;

            routes.add(BranchTransferRelayDto.RelayRoutePlan.builder()
                    .destinationStoreId(stores.get(dest).getId())
                    .destinationStoreName(stores.get(dest).getName())
                    .optimalHopPath(pathNames)
                    .optimalLandedCostVnd(BigDecimal.valueOf(Math.round(optimal)))
                    .directDispatchCostVnd(BigDecimal.valueOf(Math.round(direct)))
                    .savingsVnd(BigDecimal.valueOf(Math.round(saved)))
                    .build());
        }

        return BranchTransferRelayDto.builder()
                .algorithm("Bellman-Ford Multi-Hop Refrigerated Transfer & Thermal Relay Optimizer")
                .sourceStoreId(stores.get(srcIdx).getId())
                .sourceStoreName(stores.get(srcIdx).getName())
                .branchesEvaluated(n)
                .averageRelayCostSavingsVnd(destCount > 0 ? BigDecimal.valueOf(Math.round(sumSavings / destCount)) : BigDecimal.ZERO)
                .routes(routes)
                .build();
    }
}

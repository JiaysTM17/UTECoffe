package com.utecoffe.service.impl;

import com.utecoffe.dto.response.FloydWarshallNetworkDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.FloydWarshallStoreNetworkService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Floyd-Warshall O(V^3) All-Pairs Shortest Cold-Chain Transit Solver & Graph Center Analyzer.
 *
 * Computes all-pairs minimum travel durations D[i][j] and path reconstruction table nextHop[i][j],
 * identifying each branch's eccentricity, network radius, diameter, and optimal central hub.
 */
@Service
public class FloydWarshallStoreNetworkServiceImpl implements FloydWarshallStoreNetworkService {

    private static final double INF = 1e9;
    private static final double URBAN_SPEED_KM_PER_MIN = 0.42; // ~25.2 km/h urban courier speed

    private final StoreRepository storeRepository;

    public FloydWarshallStoreNetworkServiceImpl(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public record FloydOutcome(double[][] dist, int[][] nextHop, double[] eccentricities,
                               double radius, double diameter, int centerIndex) {}

    public static FloydOutcome solveFloydWarshall(double[][] adjMinutes) {
        int n = adjMinutes != null ? adjMinutes.length : 0;
        if (n == 0) {
            return new FloydOutcome(new double[0][0], new int[0][0], new double[0], 0.0, 0.0, 0);
        }

        double[][] d = new double[n][n];
        int[][] next = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                d[i][j] = (i == j) ? 0.0 : adjMinutes[i][j];
                next[i][j] = (adjMinutes[i][j] < INF / 2 && i != j) ? j : -1;
            }
        }

        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                if (d[i][k] >= INF / 2) continue;
                for (int j = 0; j < n; j++) {
                    if (d[k][j] >= INF / 2) continue;
                    double throughK = d[i][k] + d[k][j];
                    if (throughK + 1e-6 < d[i][j]) {
                        d[i][j] = throughK;
                        next[i][j] = next[i][k];
                    }
                }
            }
        }

        double[] ecc = new double[n];
        double radius = INF;
        double diameter = 0.0;
        int centerIdx = 0;

        for (int i = 0; i < n; i++) {
            double maxRow = 0.0;
            for (int j = 0; j < n; j++) {
                if (i != j && d[i][j] < INF / 2) {
                    maxRow = Math.max(maxRow, d[i][j]);
                }
            }
            ecc[i] = round2(maxRow);
            if (maxRow < radius) {
                radius = maxRow;
                centerIdx = i;
            }
            diameter = Math.max(diameter, maxRow);
        }

        return new FloydOutcome(d, next, ecc, round2(radius == INF ? 0.0 : radius), round2(diameter), centerIdx);
    }

    public static List<Integer> reconstructPath(int[][] next, int u, int v) {
        if (next.length == 0 || u != v && next[u][v] == -1) {
            return List.of();
        }
        List<Integer> path = new ArrayList<>();
        path.add(u);
        int curr = u;
        int guard = next.length + 2;
        while (curr != v && guard-- > 0) {
            curr = next[curr][v];
            if (curr < 0) break;
            path.add(curr);
        }
        return path;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @Override
    public FloydWarshallNetworkDto analyzeAllPairsStoreCentrality() {
        List<Store> stores = storeRepository.findByIsActiveTrue();
        if (stores == null || stores.size() < 2) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Thủ Đức Flagship").latitude(10.8507).longitude(106.7719).build(),
                    Store.builder().id(2L).name("UTECoffe Quận 1 Signature").latitude(10.7769).longitude(106.7009).build(),
                    Store.builder().id(3L).name("UTECoffe Bình Thạnh Campus").latitude(10.8038).longitude(106.7145).build()
            );
        }

        int n = Math.min(12, stores.size());
        List<Store> nodes = stores.subList(0, n);
        double[][] adj = new double[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    adj[i][j] = 0.0;
                    continue;
                }
                Store a = nodes.get(i), b = nodes.get(j);
                double km = Tsp2OptDeliveryServiceImpl.haversineKm(
                        a.getLatitude() != null ? a.getLatitude() : 10.82,
                        a.getLongitude() != null ? a.getLongitude() : 106.74,
                        b.getLatitude() != null ? b.getLatitude() : 10.82,
                        b.getLongitude() != null ? b.getLongitude() : 106.74);
                adj[i][j] = round2(2.0 + (km * 1.25) / URBAN_SPEED_KM_PER_MIN);
            }
        }

        FloydOutcome fw = solveFloydWarshall(adj);
        List<FloydWarshallNetworkDto.StoreCentralityNode> centralities = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double avg = 0.0;
            int cnt = 0;
            for (int j = 0; j < n; j++) {
                if (i != j && fw.dist()[i][j] < INF / 2) {
                    avg += fw.dist()[i][j];
                    cnt++;
                }
            }
            Store s = nodes.get(i);
            centralities.add(FloydWarshallNetworkDto.StoreCentralityNode.builder()
                    .storeId(s.getId() != null ? s.getId() : (long) (i + 1))
                    .storeName(s.getName())
                    .eccentricityMinutes(fw.eccentricities()[i])
                    .averageTransferMinutes(cnt > 0 ? round2(avg / cnt) : 0.0)
                    .graphCenter(i == fw.centerIndex())
                    .build());
        }

        List<FloydWarshallNetworkDto.ShortestRelayPair> critical = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                List<Integer> hops = reconstructPath(fw.nextHop(), i, j);
                List<String> hopNames = hops.stream().map(idx -> nodes.get(idx).getName()).toList();
                critical.add(FloydWarshallNetworkDto.ShortestRelayPair.builder()
                        .fromStore(nodes.get(i).getName())
                        .toStore(nodes.get(j).getName())
                        .minTransitMinutes(round2(fw.dist()[i][j]))
                        .hopPath(hopNames)
                        .build());
            }
        }
        critical.sort((a, b) -> Double.compare(b.getMinTransitMinutes(), a.getMinTransitMinutes()));
        if (critical.size() > 5) {
            critical = critical.subList(0, 5);
        }

        Store center = nodes.get(fw.centerIndex());
        return FloydWarshallNetworkDto.builder()
                .algorithm("Floyd-Warshall O(V^3) All-Pairs Shortest Cold-Chain Transit & Graph Center")
                .storeNodesCount(n)
                .optimalGraphCenterStoreId(center.getId() != null ? center.getId() : 1L)
                .optimalGraphCenterStoreName(center.getName())
                .networkRadiusMinutes(fw.radius())
                .networkDiameterMinutes(fw.diameter())
                .centralities(centralities)
                .longestCriticalRelays(critical)
                .build();
    }
}

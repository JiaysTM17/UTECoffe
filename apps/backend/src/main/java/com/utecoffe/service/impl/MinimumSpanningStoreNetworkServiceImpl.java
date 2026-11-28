package com.utecoffe.service.impl;

import com.utecoffe.dto.response.StoreSupplyBackboneDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.MinimumSpanningStoreNetworkService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Kruskal Minimum Spanning Tree (Disjoint-Set Union-Find with Path Compression & Union by Rank)
 * for Multi-Branch Refrigerated Commissary Cold-Chain Supply Backbone Optimization.
 */
@Service
public class MinimumSpanningStoreNetworkServiceImpl implements MinimumSpanningStoreNetworkService {

    private final StoreRepository storeRepository;

    public MinimumSpanningStoreNetworkServiceImpl(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public record Edge(int u, int v, double weightKm) {}

    public record MstSolution(List<Edge> mstEdges, double totalMstKm, double naiveStarKm) {}

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        return r * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
    }

    public static MstSolution solveKruskalMst(int nNodes, List<Edge> edges) {
        if (nNodes <= 1 || edges == null || edges.isEmpty()) {
            return new MstSolution(List.of(), 0.0, 0.0);
        }
        int[] parent = new int[nNodes];
        int[] rank = new int[nNodes];
        for (int i = 0; i < nNodes; i++) parent[i] = i;

        double starSum = 0.0;
        for (Edge e : edges) {
            if (e.u() == 0 || e.v() == 0) {
                starSum += e.weightKm();
            }
        }

        List<Edge> sorted = new ArrayList<>(edges);
        sorted.sort(Comparator.comparingDouble(Edge::weightKm));

        List<Edge> mst = new ArrayList<>();
        double total = 0.0;
        for (Edge e : sorted) {
            int ru = find(parent, e.u());
            int rv = find(parent, e.v());
            if (ru != rv) {
                union(parent, rank, ru, rv);
                mst.add(e);
                total += e.weightKm();
                if (mst.size() == nNodes - 1) break;
            }
        }
        return new MstSolution(mst, total, starSum > 0 ? starSum : total);
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static void union(int[] parent, int[] rank, int ru, int rv) {
        if (rank[ru] < rank[rv]) {
            parent[ru] = rv;
        } else if (rank[ru] > rank[rv]) {
            parent[rv] = ru;
        } else {
            parent[rv] = ru;
            rank[ru]++;
        }
    }

    @Override
    public StoreSupplyBackboneDto computeColdChainMstBackbone() {
        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        if (stores == null || stores.size() < 2) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").latitude(10.8506).longitude(106.7719).build(),
                    Store.builder().id(2L).name("UTECoffe Roastery Quận 1").latitude(10.7769).longitude(106.7009).build(),
                    Store.builder().id(3L).name("UTECoffe Garden Bình Thạnh").latitude(10.8020).longitude(106.7145).build(),
                    Store.builder().id(4L).name("UTECoffe Phú Mỹ Hưng Quận 7").latitude(10.7295).longitude(106.7091).build()
            );
        }

        int n = stores.size();
        List<Edge> allEdges = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                Store a = stores.get(i);
                Store b = stores.get(j);
                double d = haversineKm(
                        a.getLatitude() != null ? a.getLatitude() : 10.78,
                        a.getLongitude() != null ? a.getLongitude() : 106.70,
                        b.getLatitude() != null ? b.getLatitude() : 10.82,
                        b.getLongitude() != null ? b.getLongitude() : 106.75);
                allEdges.add(new Edge(i, j, d));
            }
        }

        MstSolution sol = solveKruskalMst(n, allEdges);
        List<StoreSupplyBackboneDto.BackboneLink> links = new ArrayList<>();
        for (Edge e : sol.mstEdges()) {
            Store u = stores.get(e.u());
            Store v = stores.get(e.v());
            String role = (e.u() == 0 || e.v() == 0)
                    ? "PRIMARY_TRUNK (Tuyến trục tiếp tế từ Tổng kho Roastery)"
                    : "INTER_BRANCH_HOP (Tuyến nối trung chuyển liên chi nhánh tiết kiệm km)";
            links.add(StoreSupplyBackboneDto.BackboneLink.builder()
                    .fromStoreId(u.getId())
                    .fromStoreName(u.getName())
                    .toStoreId(v.getId())
                    .toStoreName(v.getName())
                    .haversineKm(Math.round(e.weightKm() * 100.0) / 100.0)
                    .linkRole(role)
                    .build());
        }

        double savingsPct = sol.naiveStarKm() > 1e-6
                ? Math.max(0.0, (sol.naiveStarKm() - sol.totalMstKm()) / sol.naiveStarKm() * 100.0)
                : 0.0;

        return StoreSupplyBackboneDto.builder()
                .algorithm("Kruskal Minimum Spanning Tree (Disjoint-Set Union-Find Cold-Chain Backbone)")
                .storesConnected(n)
                .mstEdgesCount(links.size())
                .mstTotalBackboneKm(Math.round(sol.totalMstKm() * 100.0) / 100.0)
                .naiveHubStarTotalKm(Math.round(sol.naiveStarKm() * 100.0) / 100.0)
                .routeDistanceSavingsPercent(Math.round(savingsPct * 10.0) / 10.0)
                .mstLinks(links)
                .build();
    }
}

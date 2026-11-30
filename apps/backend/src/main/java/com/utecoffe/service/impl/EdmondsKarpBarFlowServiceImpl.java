package com.utecoffe.service.impl;

import com.utecoffe.dto.response.StoreFlowBottleneckDto;
import com.utecoffe.entity.Order;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreTableRepository;
import com.utecoffe.service.EdmondsKarpBarFlowService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Exact Edmonds-Karp O(V E^2) Maximum-Flow & Min-Cut Residual Bottleneck Analyzer.
 *
 * Models a café's fulfillment stations (Source -> Bean Grinders / Tea Infuser / Cold Tap ->
 * Espresso Extraction / Milk Steaming -> Cup Pass & Delivery Shelf -> Sink) and locates the exact
 * minimum-cut saturated arcs limiting peak hourly cup throughput.
 */
@Service
public class EdmondsKarpBarFlowServiceImpl implements EdmondsKarpBarFlowService {

    private final StoreTableRepository storeTableRepository;
    private final OrderRepository orderRepository;

    public EdmondsKarpBarFlowServiceImpl(StoreTableRepository storeTableRepository, OrderRepository orderRepository) {
        this.storeTableRepository = storeTableRepository;
        this.orderRepository = orderRepository;
    }

    public record CutEdge(int u, int v, int capacity) {}

    public record MaxFlowResult(int maxFlow, List<CutEdge> minCutForwardEdges) {}

    public static MaxFlowResult solveEdmondsKarpMaxFlowMinCut(int[][] capMatrix, int source, int sink) {
        int n = capMatrix.length;
        int[][] res = new int[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(capMatrix[i], 0, res[i], 0, n);
        }

        int totalFlow = 0;
        int[] parent = new int[n];
        while (true) {
            Arrays.fill(parent, -1);
            parent[source] = source;
            Queue<Integer> q = new ArrayDeque<>();
            q.add(source);
            while (!q.isEmpty() && parent[sink] == -1) {
                int u = q.poll();
                for (int v = 0; v < n; v++) {
                    if (parent[v] == -1 && res[u][v] > 0) {
                        parent[v] = u;
                        q.add(v);
                    }
                }
            }
            if (parent[sink] == -1) break;

            int push = Integer.MAX_VALUE;
            for (int v = sink; v != source; v = parent[v]) {
                push = Math.min(push, res[parent[v]][v]);
            }
            for (int v = sink; v != source; v = parent[v]) {
                int u = parent[v];
                res[u][v] -= push;
                res[v][u] += push;
            }
            totalFlow += push;
        }

        // BFS from source in final residual graph to identify S vs T for the Min-Cut
        boolean[] reachableS = new boolean[n];
        Queue<Integer> bfs = new ArrayDeque<>();
        reachableS[source] = true;
        bfs.add(source);
        while (!bfs.isEmpty()) {
            int u = bfs.poll();
            for (int v = 0; v < n; v++) {
                if (!reachableS[v] && res[u][v] > 0) {
                    reachableS[v] = true;
                    bfs.add(v);
                }
            }
        }

        List<CutEdge> cutEdges = new ArrayList<>();
        for (int u = 0; u < n; u++) {
            if (!reachableS[u]) continue;
            for (int v = 0; v < n; v++) {
                if (!reachableS[v] && capMatrix[u][v] > 0) {
                    cutEdges.add(new CutEdge(u, v, capMatrix[u][v]));
                }
            }
        }
        return new MaxFlowResult(totalFlow, cutEdges);
    }

    @Override
    public StoreFlowBottleneckDto analyzeBarMaxFlowMinCut(Long storeId) {
        Long resolvedId = storeId != null ? storeId : 1L;
        String[] stationNames = {
                "ORDER_INGEST (POS & App)",       // 0 Source
                "GRINDER_STATION (2 Hoppers)",    // 1
                "COLD_BREW_TAP_LINE",             // 2
                "ESPRESSO_GROUPHEAD_BOILER",      // 3
                "FINISH_GARNISH_PASS",            // 4
                "COUNTER_DELIVERY_SINK"           // 5 Sink
        };

        int tableBonus = 0;
        if (storeTableRepository != null) {
            var tables = storeTableRepository.findByStoreIdAndIsActiveTrue(resolvedId);
            if (tables != null) tableBonus = Math.min(18, tables.size() * 2);
        }
        double obsDemand = 48.0;
        if (orderRepository != null) {
            List<Order> all = orderRepository.findAll();
            if (all != null && !all.isEmpty()) {
                long cnt = all.stream().filter(o -> o != null && o.getStatus() != OrderStatus.CANCELLED).count();
                obsDemand = Math.max(36.0, Math.min(80.0, 38.0 + cnt * 0.9));
            }
        }

        int n = stationNames.length;
        int[][] cap = new int[n][n];
        cap[0][1] = 65 + tableBonus; // Order -> Grinders
        cap[0][2] = 45;              // Order -> Cold Tap
        cap[1][3] = 54;              // Grinders -> Espresso Boiler (tight bottleneck edge)
        cap[2][4] = 40;              // Cold Tap -> Pass
        cap[3][4] = 60;              // Boiler -> Pass
        cap[4][5] = 88 + tableBonus; // Finish Pass -> Customer Pickup

        MaxFlowResult res = solveEdmondsKarpMaxFlowMinCut(cap, 0, 5);
        List<StoreFlowBottleneckDto.MinCutBottleneckEdge> minCutDtos = new ArrayList<>();
        for (CutEdge ce : res.minCutForwardEdges()) {
            cap[ce.u()][ce.v()] += 15;
            int expandedFlow = solveEdmondsKarpMaxFlowMinCut(cap, 0, 5).maxFlow();
            cap[ce.u()][ce.v()] -= 15;
            minCutDtos.add(StoreFlowBottleneckDto.MinCutBottleneckEdge.builder()
                    .fromStation(stationNames[ce.u()])
                    .toStation(stationNames[ce.v()])
                    .saturatedCapacityCupsPerHour(ce.capacity())
                    .marginalThroughputGainOnExpand(Math.max(0, expandedFlow - res.maxFlow()))
                    .build());
        }

        double headroomPct = obsDemand > 0 ? ((res.maxFlow() - obsDemand) / obsDemand) * 100.0 : 0.0;
        String advice = !minCutDtos.isEmpty()
                ? "Nút thắt Min-Cut tại '" + minCutDtos.get(0).getFromStation() + " -> " + minCutDtos.get(0).getToStation()
                + "': nâng công suất thêm +15 ly/giờ sẽ mở rộng trần toàn quầy lên +" + minCutDtos.get(0).getMarginalThroughputGainOnExpand() + " ly/giờ"
                : "Mạng pha chế cân bằng toàn tuyến";

        return StoreFlowBottleneckDto.builder()
                .algorithm("Edmonds-Karp Maximum Flow / Min-Cut Residual Bottleneck Solver")
                .storeId(resolvedId)
                .networkNodes(n)
                .maxHourlyCupsCapacity(res.maxFlow())
                .observedHourlyDemandCups(Math.round(obsDemand * 10.0) / 10.0)
                .headroomPercent(Math.round(headroomPct * 10.0) / 10.0)
                .bottleneckUpgradeRecommendation(advice)
                .minCutBottleneckEdges(minCutDtos)
                .build();
    }
}

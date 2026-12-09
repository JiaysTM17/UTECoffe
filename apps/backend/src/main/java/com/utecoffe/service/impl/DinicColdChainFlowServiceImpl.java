package com.utecoffe.service.impl;

import com.utecoffe.dto.response.DinicDistributionFlowDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.DinicColdChainFlowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Dinic's Blocking-Flow Level-Graph Max-Flow Engine O(V^2 E) for Refrigerated Dairy,
 * Cold-Brew Concentrate & Fresh Syrup Hub Distribution.
 */
@Service
public class DinicColdChainFlowServiceImpl implements DinicColdChainFlowService {

    @Autowired(required = false)
    private StoreRepository storeRepository;

    public static class FlowEdge {
        public final int to;
        public final int rev;
        public final double cap;
        public double flow;
        public final boolean forward;

        public FlowEdge(int to, int rev, double cap, boolean forward) {
            this.to = to;
            this.rev = rev;
            this.cap = cap;
            this.flow = 0.0;
            this.forward = forward;
        }
    }

    public static class DinicNetwork {
        private final int n;
        private final List<List<FlowEdge>> adj;
        private final int[] level;
        private final int[] ptr;
        private static final double EPS = 1e-9;

        public DinicNetwork(int n) {
            this.n = n;
            this.adj = new ArrayList<>(n);
            for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
            this.level = new int[n];
            this.ptr = new int[n];
        }

        public void addEdge(int u, int v, double cap) {
            double safeCap = Math.max(0.0, cap);
            FlowEdge fwd = new FlowEdge(v, adj.get(v).size(), safeCap, true);
            FlowEdge rev = new FlowEdge(u, adj.get(u).size(), 0.0, false);
            adj.get(u).add(fwd);
            adj.get(v).add(rev);
        }

        private boolean bfs(int s, int t) {
            Arrays.fill(level, -1);
            Queue<Integer> q = new ArrayDeque<>();
            level[s] = 0;
            q.offer(s);
            while (!q.isEmpty()) {
                int u = q.poll();
                for (FlowEdge e : adj.get(u)) {
                    if (level[e.to] < 0 && (e.cap - e.flow) > EPS) {
                        level[e.to] = level[u] + 1;
                        q.offer(e.to);
                    }
                }
            }
            return level[t] >= 0;
        }

        private double dfs(int u, int t, double pushed) {
            if (pushed <= EPS || u == t) return pushed;
            for (; ptr[u] < adj.get(u).size(); ptr[u]++) {
                FlowEdge e = adj.get(u).get(ptr[u]);
                if (level[e.to] != level[u] + 1 || (e.cap - e.flow) <= EPS) continue;
                double tr = dfs(e.to, t, Math.min(pushed, e.cap - e.flow));
                if (tr > EPS) {
                    e.flow += tr;
                    adj.get(e.to).get(e.rev).flow -= tr;
                    return tr;
                }
            }
            return 0.0;
        }

        public DinicResult solveMaxFlow(int source, int sink) {
            double totalFlow = 0.0;
            int phases = 0;
            while (bfs(source, sink)) {
                phases++;
                Arrays.fill(ptr, 0);
                while (true) {
                    double pushed = dfs(source, sink, Double.POSITIVE_INFINITY);
                    if (pushed <= EPS) break;
                    totalFlow += pushed;
                }
            }
            return new DinicResult(totalFlow, phases, adj);
        }
    }

    public record DinicResult(double maxFlow, int phases, List<List<FlowEdge>> adjacency) {}

    @Override
    public DinicDistributionFlowDto optimizeColdChainMaxFlow(Long regionHubId) {
        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        int storeCount = (stores != null && !stores.isEmpty()) ? Math.min(stores.size(), 5) : 3;

        // Nodes: 0=Source, 1=ThuDucDairyDepot, 2=CentralRoastery, 3=CrossDockEast, 4=CrossDockSouth,
        //        5..(4+storeCount)=Stores, sink = 5+storeCount
        int sink = 5 + storeCount;
        DinicNetwork net = new DinicNetwork(sink + 1);
        String[] names = new String[sink + 1];
        names[0] = "Super-Source";
        names[1] = "Dalat-Dairy-ColdDepot";
        names[2] = "ThuDuc-ColdBrew-Vat";
        names[3] = "CrossDock-Hub-East";
        names[4] = "CrossDock-Hub-South";
        names[sink] = "Store-Demand-Sink";

        net.addEdge(0, 1, 780.0);
        net.addEdge(0, 2, 620.0);
        net.addEdge(1, 3, 460.0);
        net.addEdge(1, 4, 340.0);
        net.addEdge(2, 3, 310.0);
        net.addEdge(2, 4, 320.0);

        double totalRequested = 0.0;
        int arcCount = 6;
        for (int i = 0; i < storeCount; i++) {
            int sNode = 5 + i;
            String storeName = (stores != null && i < stores.size() && stores.get(i).getName() != null)
                    ? stores.get(i).getName()
                    : "UTECoffe-Flagship-" + (i + 1);
            names[sNode] = storeName;

            double eastCap = 240.0 + i * 25.0;
            double southCap = 210.0 + i * 20.0;
            double demand = 380.0 + i * 30.0;
            net.addEdge(3, sNode, eastCap);
            net.addEdge(4, sNode, southCap);
            net.addEdge(sNode, sink, demand);
            totalRequested += demand;
            arcCount += 3;
        }

        DinicResult res = net.solveMaxFlow(0, sink);
        List<DinicDistributionFlowDto.HubArcFlow> bottlenecks = new ArrayList<>();
        for (int u = 0; u <= sink; u++) {
            for (FlowEdge e : res.adjacency().get(u)) {
                if (e.forward && e.cap > 0 && (e.cap - e.flow) <= 1e-6) {
                    bottlenecks.add(DinicDistributionFlowDto.HubArcFlow.builder()
                            .fromNode(names[u])
                            .toNode(names[e.to])
                            .flowLiters(round2(e.flow))
                            .capacityLiters(round2(e.cap))
                            .build());
                }
            }
        }

        double maxFlow = round2(res.maxFlow());
        double req = round2(totalRequested);
        double pct = req > 0 ? round2((maxFlow / req) * 100.0) : 100.0;

        return DinicDistributionFlowDto.builder()
                .networkScope(regionHubId != null ? "Region Hub #" + regionHubId : "Ho Chi Minh City Cold-Chain Network")
                .algorithm("Dinic Blocking-Flow Level-Graph Max-Flow O(V^2 E)")
                .nodeCount(sink + 1)
                .directedArcCount(arcCount)
                .levelGraphPhases(res.phases())
                .maxDailyLitersThroughput(maxFlow)
                .totalRequestedDemandLiters(req)
                .serviceFulfillmentRatioPct(pct)
                .saturatedBottlenecks(bottlenecks)
                .build();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

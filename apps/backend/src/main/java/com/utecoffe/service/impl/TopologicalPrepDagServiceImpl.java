package com.utecoffe.service.impl;

import com.utecoffe.dto.response.PrepDagCriticalPathDto;
import com.utecoffe.service.TopologicalPrepDagService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Kahn's O(V+E) Topological Sort & Critical Path Method (CPM Forward/Backward Slack Pass)
 * for Parallel Artisanal Beverage Assembly DAGs.
 */
@Service
public class TopologicalPrepDagServiceImpl implements TopologicalPrepDagService {

    public record PrepNode(String id, String name, int durationSec, List<String> prerequisites) {}

    public record CpmOutcome(
            List<PrepDagCriticalPathDto.DagTaskSchedule> schedules,
            List<String> criticalPath,
            int makespanSec,
            int serialSumSec
    ) {}

    public static CpmOutcome solveCpmTopologicalDag(List<PrepNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return new CpmOutcome(List.of(), List.of(), 0, 0);
        }

        Map<String, Integer> idToIdx = new LinkedHashMap<>();
        int n = nodes.size();
        for (int i = 0; i < n; i++) idToIdx.put(nodes.get(i).id(), i);

        List<List<Integer>> adj = new ArrayList<>();
        List<List<Integer>> preds = new ArrayList<>();
        int[] inDegree = new int[n];
        for (int i = 0; i < n; i++) {
            adj.add(new ArrayList<>());
            preds.add(new ArrayList<>());
        }

        for (int i = 0; i < n; i++) {
            for (String preId : nodes.get(i).prerequisites()) {
                Integer pIdx = idToIdx.get(preId);
                if (pIdx != null && pIdx != i) {
                    adj.get(pIdx).add(i);
                    preds.get(i).add(pIdx);
                    inDegree[i]++;
                }
            }
        }

        // Kahn's topological ordering
        Queue<Integer> q = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (inDegree[i] == 0) q.add(i);
        }
        List<Integer> topo = new ArrayList<>(n);
        while (!q.isEmpty()) {
            int u = q.poll();
            topo.add(u);
            for (int v : adj.get(u)) {
                if (--inDegree[v] == 0) q.add(v);
            }
        }
        if (topo.size() != n) {
            throw new IllegalArgumentException("Recipe prep dependency graph contains a cycle");
        }

        int[] es = new int[n];
        int[] ef = new int[n];
        int makespan = 0;
        int serialSum = 0;
        for (int u : topo) {
            int maxPredEf = 0;
            for (int p : preds.get(u)) maxPredEf = Math.max(maxPredEf, ef[p]);
            es[u] = maxPredEf;
            int dur = Math.max(0, nodes.get(u).durationSec());
            ef[u] = es[u] + dur;
            serialSum += dur;
            makespan = Math.max(makespan, ef[u]);
        }

        int[] ls = new int[n];
        int[] lf = new int[n];
        Arrays.fill(lf, makespan);
        for (int idx = topo.size() - 1; idx >= 0; idx--) {
            int u = topo.get(idx);
            if (!adj.get(u).isEmpty()) {
                int minSuccLs = Integer.MAX_VALUE;
                for (int v : adj.get(u)) minSuccLs = Math.min(minSuccLs, ls[v]);
                lf[u] = minSuccLs;
            }
            ls[u] = lf[u] - Math.max(0, nodes.get(u).durationSec());
        }

        List<PrepDagCriticalPathDto.DagTaskSchedule> schedules = new ArrayList<>();
        List<String> critical = new ArrayList<>();
        for (int u : topo) {
            int slack = ls[u] - es[u];
            boolean isCrit = (slack == 0);
            if (isCrit) critical.add(nodes.get(u).name());
            schedules.add(PrepDagCriticalPathDto.DagTaskSchedule.builder()
                    .taskId(nodes.get(u).id())
                    .taskName(nodes.get(u).name())
                    .durationSeconds(nodes.get(u).durationSec())
                    .earlyStartSec(es[u])
                    .earlyFinishSec(ef[u])
                    .lateStartSec(ls[u])
                    .totalSlackSec(slack)
                    .criticalPathTask(isCrit)
                    .build());
        }
        return new CpmOutcome(schedules, critical, makespan, serialSum);
    }

    @Override
    public PrepDagCriticalPathDto computeRecipeCriticalPath(String drinkName) {
        String resolvedDrink = (drinkName != null && !drinkName.isBlank()) ? drinkName.trim() : "Cà Phê Muối Caramel Signature";
        List<PrepNode> dag = List.of(
                new PrepNode("T1", "Cân & xay 18.5g hạt Bourbon (Grind & Tamp)", 14, List.of()),
                new PrepNode("T2", "Chiết xuất Double Ristretto Espresso (9 bar)", 28, List.of("T1")),
                new PrepNode("T3", "Đánh kem muối biển lạnh (Salt Cream Whisk - Song song)", 22, List.of()),
                new PrepNode("T4", "Đong đá bi & rót sữa đặc nền vào ly", 10, List.of()),
                new PrepNode("T5", "Hòa quyện Espresso nóng + sữa + đá làm lạnh", 12, List.of("T2", "T4")),
                new PrepNode("T6", "Rót lớp kem muối & rắc caramel khò (Finish)", 11, List.of("T3", "T5"))
        );

        CpmOutcome cpm = solveCpmTopologicalDag(dag);
        double speedup = cpm.serialSumSec() > 0
                ? Math.max(0.0, (cpm.serialSumSec() - cpm.makespanSec()) * 100.0 / cpm.serialSumSec())
                : 0.0;

        return PrepDagCriticalPathDto.builder()
                .algorithm("Kahn Topological Sort + CPM Forward/Backward Slack Solver (Recipe Assembly DAG)")
                .signatureDrinkName(resolvedDrink)
                .totalPrepNodes(dag.size())
                .makespanSeconds(cpm.makespanSec())
                .naiveSerialSeconds(cpm.serialSumSec())
                .parallelismSpeedupPercent(Math.round(speedup * 10.0) / 10.0)
                .criticalPathSequence(cpm.criticalPath())
                .taskSchedules(cpm.schedules())
                .build();
    }
}

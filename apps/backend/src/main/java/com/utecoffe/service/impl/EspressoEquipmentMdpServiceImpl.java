package com.utecoffe.service.impl;

import com.utecoffe.dto.response.EquipmentHealthMdpDto;
import com.utecoffe.service.EspressoEquipmentMdpService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Infinite-Horizon Discounted Markov Decision Process (MDP) Value Iteration
 * for Preventive Maintenance of Espresso Groupheads, Boilers, and Grinder Burrs.
 *
 * States S = {0=Mint Calibration, 1=Mild Mineral Scale, 2=Moderate Burr Wear, 3=Critical Failure}
 * Actions A = {0=Continue Run, 1=Descaling Flush, 2=Full Burr/Seal Overhaul}
 * Solves exact Bellman optimality equation V*(s) = min_a [ C(s,a) + gamma * sum P(s'|s,a) V*(s') ].
 */
@Service
public class EspressoEquipmentMdpServiceImpl implements EspressoEquipmentMdpService {

    public record MdpSolution(double[] values, int[] optimalActions, int iterations, double residual) {}

    public static MdpSolution solveMaintenanceValueIteration(double gamma) {
        int S = 4;
        int A = 3;
        double g = Math.max(0.5, Math.min(0.98, gamma));

        // Immediate expected cost C(s, a) in thousands VND per operational week
        double[][] cost = {
                {  40.0,  220.0, 1200.0}, // S=0 Mint
                { 180.0,  220.0, 1200.0}, // S=1 Mild Scale
                { 620.0,  340.0, 1200.0}, // S=2 Burr Drift (scrape & remake waste shoots up if continued)
                {2400.0, 1900.0, 1250.0}  // S=3 Critical Fault (emergency downtime + lost revenue)
        };

        // Transition probabilities P[a][s][sNext]
        double[][][] P = {
                // Action 0: Continue Run (stochastically degrades downward)
                {
                        {0.70, 0.25, 0.05, 0.00},
                        {0.00, 0.55, 0.35, 0.10},
                        {0.00, 0.00, 0.45, 0.55},
                        {0.00, 0.00, 0.00, 1.00}
                },
                // Action 1: Descaling Flush (restores Scale->Mint, partially helps Wear, useless on Critical failure)
                {
                        {0.92, 0.08, 0.00, 0.00},
                        {0.80, 0.20, 0.00, 0.00},
                        {0.15, 0.50, 0.35, 0.00},
                        {0.00, 0.00, 0.25, 0.75}
                },
                // Action 2: Full Overhaul (resets cleanly to S=0 Mint with 95%+ certainty)
                {
                        {0.98, 0.02, 0.00, 0.00},
                        {0.96, 0.04, 0.00, 0.00},
                        {0.94, 0.06, 0.00, 0.00},
                        {0.92, 0.08, 0.00, 0.00}
                }
        };

        double[] V = new double[S];
        int[] policy = new int[S];
        int iter = 0;
        double residual = 0.0;

        while (iter < 500) {
            iter++;
            double[] nextV = new double[S];
            residual = 0.0;
            for (int s = 0; s < S; s++) {
                double bestQ = Double.POSITIVE_INFINITY;
                int bestA = 0;
                for (int a = 0; a < A; a++) {
                    double q = cost[s][a];
                    for (int sn = 0; sn < S; sn++) {
                        q += g * P[a][s][sn] * V[sn];
                    }
                    if (q < bestQ) {
                        bestQ = q;
                        bestA = a;
                    }
                }
                nextV[s] = bestQ;
                policy[s] = bestA;
                residual = Math.max(residual, Math.abs(nextV[s] - V[s]));
            }
            V = nextV;
            if (residual < 1e-6) break;
        }
        return new MdpSolution(V, policy, iter, residual);
    }

    @Override
    public EquipmentHealthMdpDto solveMaintenanceMdp(Long storeId, double discountGamma) {
        double g = (discountGamma > 0.5 && discountGamma < 0.99) ? discountGamma : 0.92;
        MdpSolution sol = solveMaintenanceValueIteration(g);

        String[] stateLabels = {
                "STATE_0: Mint Calibration (Áp suất 9 bar & PID ổn định)",
                "STATE_1: Mild Mineral Scale (Đóng cặn vôi nhẹ đầu grouphead)",
                "STATE_2: Moderate Burr Drift (Đĩa nghiền mòn — shot lệch vị)",
                "STATE_3: Critical Boiler/Burr Fault (Nguy cơ ngừng quầy khẩn cấp)"
        };
        String[] actionLabels = {
                "CONTINUE_OPERATION (Vận hành bình thường & backflush cuối ca)",
                "PREVENTIVE_DESCALE (Tẩy cặn & hiệu chỉnh áp suất tức thời)",
                "FULL_BURR_OVERHAUL (Thay bộ đĩa nghiền & phớt cao su tổng thể)"
        };

        List<EquipmentHealthMdpDto.MdpStatePolicy> policies = new ArrayList<>();
        for (int s = 0; s < 4; s++) {
            int act = sol.optimalActions()[s];
            String guide = act == 0 ? "Không cần can thiệp phần cứng trong chu kỳ hiện tại"
                    : (act == 1 ? "Lên lịch bảo trì nhẹ sau 22:00 để ngăn trượt sang trạng thái Critical"
                    : "Bắt buộc bảo trì đại tu ngay tránh thiệt hại downtime giờ cao điểm");
            policies.add(EquipmentHealthMdpDto.MdpStatePolicy.builder()
                    .degradationStateIndex(s)
                    .machineStateLabel(stateLabels[s])
                    .optimalMaintenanceAction(actionLabels[act])
                    .discountedValueFunctionVnd(BigDecimal.valueOf(Math.round(sol.values()[s] * 1000.0)))
                    .maintenanceTimingGuidance(guide)
                    .build());
        }

        double longRunCycle = sol.values()[0] * (1.0 - g) * 1000.0;
        return EquipmentHealthMdpDto.builder()
                .algorithm("Infinite-Horizon Discounted MDP Value Iteration (Preventive Barista Equipment Policy)")
                .storeId(storeId != null ? storeId : 1L)
                .discountFactorGamma(g)
                .valueIterationsConverged(sol.iterations())
                .bellmanResidual(Math.round(sol.residual() * 1e6) / 1e6)
                .expectedLongRunMaintenanceCostPerCycleVnd(BigDecimal.valueOf(Math.round(longRunCycle)))
                .statePolicies(policies)
                .build();
    }
}

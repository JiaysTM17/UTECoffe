package com.utecoffe.service.impl;

import com.utecoffe.dto.response.HmmCustomerStateReportDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.HmmCustomerStateService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 3-Hidden-State Discrete-Time Hidden Markov Model (HMM) + Exact Log-Space Viterbi Decoding
 * for Detecting Silent Customer Habit Drift Before Visible Churn.
 *
 * Hidden States S = {0: HABITUAL_VIP, 1: DRIFTING_OCCASIONAL, 2: AT_RISK_DORMANT}.
 * Weekly Purchase Count Emissions O = {0: 0 orders/wk, 1: 1 order/wk, 2: 2+ orders/wk}.
 * Runs O(T * |S|^2) dynamic programming in log-probability space to avoid underflow:
 *   delta_t(j) = max_{i} [ delta_{t-1}(i) + log A_{ij} ] + log B_j(o_t).
 */
@Service
public class HmmCustomerStateServiceImpl implements HmmCustomerStateService {

    private static final String[] STATE_NAMES = {"HABITUAL_VIP", "DRIFTING_OCCASIONAL", "AT_RISK_DORMANT"};
    private static final double[] INITIAL_PI = {0.35, 0.45, 0.20};

    // Row-stochastic Transition Matrix A[from][to]
    private static final double[][] TRANSITION_A = {
            {0.82, 0.15, 0.03}, // From HABITUAL_VIP
            {0.18, 0.64, 0.18}, // From DRIFTING_OCCASIONAL
            {0.05, 0.20, 0.75}  // From AT_RISK_DORMANT
    };

    // Emission Matrix B[state][weeklyObsBin] where obsBin in {0, 1, 2(>=2)}
    private static final double[][] EMISSION_B = {
            {0.10, 0.42, 0.48}, // HABITUAL_VIP frequently orders 1-2+ times/week
            {0.48, 0.42, 0.10}, // DRIFTING_OCCASIONAL hits zero weeks ~50%
            {0.86, 0.12, 0.02}  // AT_RISK_DORMANT mostly 0 weekly orders
    };

    private static final int WEEKS_WINDOW = 6;

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public HmmCustomerStateServiceImpl(UserRepository userRepository,
                                       OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    public record ViterbiDecodedPath(int[] stateIndices, double logLikelihood) {}

    /**
     * Exact log-space Viterbi dynamic programming decoder for observation sequence obs[].
     */
    public static ViterbiDecodedPath decodeViterbi(int[] observations) {
        if (observations == null || observations.length == 0) {
            return new ViterbiDecodedPath(new int[]{1}, Math.log(INITIAL_PI[1]));
        }
        int T = observations.length;
        int S = STATE_NAMES.length;
        double[][] delta = new double[T][S];
        int[][] psi = new int[T][S];

        int o0 = Math.max(0, Math.min(2, observations[0]));
        for (int s = 0; s < S; s++) {
            delta[0][s] = safeLog(INITIAL_PI[s]) + safeLog(EMISSION_B[s][o0]);
            psi[0][s] = 0;
        }

        for (int t = 1; t < T; t++) {
            int ot = Math.max(0, Math.min(2, observations[t]));
            for (int j = 0; j < S; j++) {
                double bestVal = Double.NEGATIVE_INFINITY;
                int bestPrev = 0;
                for (int i = 0; i < S; i++) {
                    double cand = delta[t - 1][i] + safeLog(TRANSITION_A[i][j]);
                    if (cand > bestVal) {
                        bestVal = cand;
                        bestPrev = i;
                    }
                }
                delta[t][j] = bestVal + safeLog(EMISSION_B[j][ot]);
                psi[t][j] = bestPrev;
            }
        }

        int bestLast = 0;
        double bestLogProb = Double.NEGATIVE_INFINITY;
        for (int s = 0; s < S; s++) {
            if (delta[T - 1][s] > bestLogProb) {
                bestLogProb = delta[T - 1][s];
                bestLast = s;
            }
        }

        int[] path = new int[T];
        path[T - 1] = bestLast;
        for (int t = T - 2; t >= 0; t--) {
            path[t] = psi[t + 1][path[t + 1]];
        }
        return new ViterbiDecodedPath(path, bestLogProb);
    }

    @Override
    public HmmCustomerStateReportDto decodeCustomerCadenceStates(int limit) {
        int safeLimit = Math.max(3, Math.min(50, limit));
        List<User> users = userRepository != null ? userRepository.findAll() : List.of();
        List<Order> orders = orderRepository != null ? orderRepository.findAll() : List.of();

        Map<Long, List<Order>> ordersByUser = new HashMap<>();
        if (orders != null) {
            for (Order o : orders) {
                if (o == null || o.getUser() == null || o.getUser().getId() == null || o.getStatus() == OrderStatus.CANCELLED) {
                    continue;
                }
                ordersByUser.computeIfAbsent(o.getUser().getId(), k -> new ArrayList<>()).add(o);
            }
        }

        List<HmmCustomerStateReportDto.CustomerViterbiProfile> profiles = new ArrayList<>();
        LocalDate today = LocalDate.now();
        int champCount = 0;
        int driftCount = 0;
        int dormantCount = 0;

        if (users != null) {
            for (User u : users) {
                if (u == null || u.getId() == null) continue;
                List<Order> uOrders = ordersByUser.getOrDefault(u.getId(), List.of());
                if (uOrders.isEmpty() && u.getEmail() != null && (u.getEmail().contains("admin") || u.getEmail().contains("barista"))) {
                    continue;
                }

                int[] weeklyBins = new int[WEEKS_WINDOW]; // index 0 = 5 weeks ago .. index 5 = current week
                for (Order o : uOrders) {
                    LocalDate od = o.getCreatedAt() != null ? o.getCreatedAt().toLocalDate() : today;
                    long weeksAgo = Math.max(0, ChronoUnit.DAYS.between(od, today) / 7);
                    int idx = WEEKS_WINDOW - 1 - (int) weeksAgo;
                    if (idx >= 0 && idx < WEEKS_WINDOW) {
                        weeklyBins[idx] = Math.min(2, weeklyBins[idx] + 1);
                    }
                }

                ViterbiDecodedPath viterbi = decodeViterbi(weeklyBins);
                int[] path = viterbi.stateIndices();
                int curState = path[path.length - 1];
                int prevState = path.length >= 2 ? path[path.length - 2] : curState;
                boolean silentDrift = curState > prevState;

                if (curState == 0) champCount++;
                else if (curState == 1) driftCount++;
                else dormantCount++;

                // One-step Chapman-Kolmogorov forecast: P(order next week >= 1 | curState)
                double nextOrderProb = 0.0;
                for (int nextS = 0; nextS < STATE_NAMES.length; nextS++) {
                    double pNonZero = 1.0 - EMISSION_B[nextS][0];
                    nextOrderProb += TRANSITION_A[curState][nextS] * pNonZero;
                }

                List<String> traj = new ArrayList<>();
                for (int sIdx : path) traj.add(STATE_NAMES[sIdx]);

                String playbook = switch (curState) {
                    case 0 -> "Duy trì trải nghiệm VIP Priority KDS & mời Cupping đặc sản cuối tuần";
                    case 1 -> silentDrift
                            ? "CANH BAO CHUYEN TRANG THAI: Tặng mã TOPPINGFREE trước khi rơi vào ngủ đông"
                            : "Kích hoạt gợi ý đồ uống theo nhịp sinh học buổi sáng (+UCB1)";
                    default -> "Chiến dịch Reactivation: Gửi mã ưu đãi cá nhân hóa kèm Combo tiết kiệm";
                };

                profiles.add(HmmCustomerStateReportDto.CustomerViterbiProfile.builder()
                        .userId(u.getId())
                        .customerEmail(u.getEmail())
                        .weeksObserved(WEEKS_WINDOW)
                        .viterbiPathLogLikelihood(Math.round(viterbi.logLikelihood() * 1000.0) / 1000.0)
                        .currentDecodedHiddenState(STATE_NAMES[curState])
                        .previousDecodedHiddenState(STATE_NAMES[prevState])
                        .silentDecayAlert(silentDrift)
                        .predictedNextWeekOrderProb(Math.round(nextOrderProb * 1000.0) / 1000.0)
                        .viterbiStateTrajectory(traj)
                        .retentionPlaybook(playbook)
                        .build());
            }
        }

        profiles.sort(Comparator.comparing(HmmCustomerStateReportDto.CustomerViterbiProfile::isSilentDecayAlert).reversed()
                .thenComparingDouble(HmmCustomerStateReportDto.CustomerViterbiProfile::getPredictedNextWeekOrderProb));
        if (profiles.size() > safeLimit) {
            profiles = new ArrayList<>(profiles.subList(0, safeLimit));
        }

        return HmmCustomerStateReportDto.builder()
                .algorithm("3-State Hidden Markov Model (HMM) + Log-Space Viterbi Dynamic Programming")
                .customersEvaluated(profiles.size())
                .championStateCount(champCount)
                .driftingStateCount(driftCount)
                .dormantRiskCount(dormantCount)
                .profiles(profiles)
                .build();
    }

    private static double safeLog(double p) {
        return Math.log(Math.max(1e-12, p));
    }
}

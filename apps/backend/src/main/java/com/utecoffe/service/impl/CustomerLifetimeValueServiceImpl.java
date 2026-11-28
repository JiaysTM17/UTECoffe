package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MarkovClvSummaryDto;
import com.utecoffe.dto.response.MarkovClvSummaryDto.CustomerMarkovClvDto;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.CustomerLifetimeValueService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * First-Order Discrete-Time Markov Chain (DTMC) Customer Lifecycle & Discounted CLV Engine:
 *
 * States S = { 0: NEW_MEMBER, 1: ACTIVE_REGULAR, 2: VIP_CHAMPION, 3: AT_RISK_DORMANT, 4: CHURNED }.
 *  1. Estimates row-stochastic transition matrix P (sum_j P_{i,j} = 1) using Dirichlet prior counts
 *     updated with empirical sequential customer order window transitions.
 *  2. Computes H-month state distribution pi^{(t)} = pi^{(0)} P^t and Discounted Markov Reward CLV:
 *        V_H = sum_{t=0}^{H-1} gamma^t * P^t * r,   where gamma = 1 / (1 + d_monthly)
 *     and r_s is expected monthly gross contribution margin in state s.
 */
@Service
public class CustomerLifetimeValueServiceImpl implements CustomerLifetimeValueService {

    public static final String[] STATE_NAMES = {
            "NEW_MEMBER",
            "ACTIVE_REGULAR",
            "VIP_CHAMPION",
            "AT_RISK_DORMANT",
            "CHURNED"
    };

    private static final double MONTHLY_DISCOUNT_RATE = 0.012; // ~15.4% annual WACC discount rate
    private static final double GROSS_MARGIN_RATIO = 0.68;     // F&B specialty beverage gross margin ~68%

    // Dirichlet prior transition counts reflecting empirical specialty coffee chain cohort dynamics
    private static final double[][] DIRICHLET_PRIOR_COUNTS = {
            // To:  NEW,  REG,  VIP, RISK, CHURN
            { 2.0,  4.5,  0.5,  2.0,  1.0 }, // From 0: NEW_MEMBER
            { 0.0,  6.0,  1.5,  2.0,  0.5 }, // From 1: ACTIVE_REGULAR
            { 0.0,  1.2,  7.8,  0.8,  0.2 }, // From 2: VIP_CHAMPION
            { 0.0,  2.2,  0.3,  4.0,  3.5 }, // From 3: AT_RISK_DORMANT
            { 0.0,  0.6,  0.0,  0.9,  8.5 }  // From 4: CHURNED (quasi-absorbing with 6% win-back)
    };

    // Baseline monthly gross contribution margin vector r_s (VND/month)
    private static final double[] PRIOR_MONTHLY_REWARD_VND = {
            95_000.0,   // NEW_MEMBER
            240_000.0,  // ACTIVE_REGULAR
            560_000.0,  // VIP_CHAMPION
            45_000.0,   // AT_RISK_DORMANT
            0.0         // CHURNED
    };

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final LoyaltyCardRepository loyaltyCardRepository;

    public CustomerLifetimeValueServiceImpl(UserRepository userRepository,
                                            OrderRepository orderRepository,
                                            LoyaltyCardRepository loyaltyCardRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.loyaltyCardRepository = loyaltyCardRepository;
    }

    @Override
    public MarkovClvSummaryDto evaluatePortfolioMarkovClv(int horizonMonths) {
        int H = Math.max(1, Math.min(horizonMonths, 36));
        List<User> users = userRepository.findAll();
        if (users == null) users = Collections.emptyList();

        double[][] counts = new double[5][5];
        for (int i = 0; i < 5; i++) {
            System.arraycopy(DIRICHLET_PRIOR_COUNTS[i], 0, counts[i], 0, 5);
        }

        LocalDateTime now = LocalDateTime.now();
        Map<Long, List<Order>> completedByUser = new HashMap<>();

        for (User u : users) {
            if (u == null || u.getId() == null) continue;
            List<Order> raw = orderRepository.findByUserIdOrderByCreatedAtDesc(u.getId());
            List<Order> comp = raw == null ? Collections.emptyList() : raw.stream()
                    .filter(o -> o != null && o.getStatus() == OrderStatus.COMPLETED && o.getCreatedAt() != null)
                    .sorted(Comparator.comparing(Order::getCreatedAt))
                    .toList();
            completedByUser.put(u.getId(), comp);

            // Observe empirical transitions between consecutive orders (gap <= 21d -> stays/upgrades, gap > 35d -> dormant -> winback)
            for (int k = 1; k < comp.size(); k++) {
                long gapDays = Math.max(0, Duration.between(comp.get(k - 1).getCreatedAt(), comp.get(k).getCreatedAt()).toDays());
                int prevState = (k == 1) ? 0 : (k >= 5 ? 2 : 1);
                int nextState = gapDays > 45 ? 3 : (k >= 4 ? 2 : 1);
                counts[prevState][nextState] += 1.0;
            }
        }

        double[][] P = normalizeTransitionMatrix(counts);
        double gamma = 1.0 / (1.0 + MONTHLY_DISCOUNT_RATE);

        // Compute baseline H-month CLV vector v = sum_{t=0}^{H-1} (gamma * P)^t * r
        double[] stateBaselineClv = computeDiscountedClvVector(P, PRIOR_MONTHLY_REWARD_VND, gamma, H);
        double[][] pHorizon = matrixPower(P, H);

        Map<String, Map<String, Double>> readableMatrix = new LinkedHashMap<>();
        Map<String, BigDecimal> stateClvMap = new LinkedHashMap<>();
        for (int i = 0; i < 5; i++) {
            Map<String, Double> row = new LinkedHashMap<>();
            for (int j = 0; j < 5; j++) {
                row.put(STATE_NAMES[j], round3(P[i][j]));
            }
            readableMatrix.put(STATE_NAMES[i], row);
            stateClvMap.put(STATE_NAMES[i], BigDecimal.valueOf(stateBaselineClv[i]).setScale(0, RoundingMode.HALF_UP));
        }

        List<CustomerMarkovClvDto> forecasts = new ArrayList<>();
        BigDecimal portfolioTotal = BigDecimal.ZERO;

        for (User u : users) {
            if (u == null || u.getId() == null) continue;
            List<Order> comp = completedByUser.getOrDefault(u.getId(), Collections.emptyList());
            int stateIdx = classifyCurrentMarkovState(u, comp, now);

            // Scale customer's individual CLV by their personal AOV multiplier relative to chain baseline (85,000 VND)
            double avgTicket = comp.stream()
                    .map(Order::getFinalAmount)
                    .filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue)
                    .average()
                    .orElse(85_000.0);
            double personalScale = Math.max(0.65, Math.min(2.5, (avgTicket * GROSS_MARGIN_RATIO) / (85_000.0 * GROSS_MARGIN_RATIO)));

            BigDecimal personalClv = BigDecimal.valueOf(stateBaselineClv[stateIdx] * personalScale)
                    .setScale(0, RoundingMode.HALF_UP);
            portfolioTotal = portfolioTotal.add(personalClv);

            // 12-month survival / VIP / churn probabilities from P^H row[stateIdx]
            double churnProb = round3(pHorizon[stateIdx][4]);
            double vipProb = round3(pHorizon[stateIdx][2]);
            double activeRetentionProb = round3(1.0 - churnProb);

            // Rational retention budget: at most 18% of incremental CLV saved vs CHURNED state
            double incrementalValueOverChurn = Math.max(0.0, (stateBaselineClv[stateIdx] - stateBaselineClv[4]) * personalScale);
            BigDecimal maxSubsidy = BigDecimal.valueOf(incrementalValueOverChurn * 0.18).setScale(0, RoundingMode.HALF_UP);

            String tier = loyaltyCardRepository != null
                    ? loyaltyCardRepository.findByUserId(u.getId())
                            .map(LoyaltyCard::getTier)
                            .map(Enum::name)
                            .orElse("BRONZE")
                    : "BRONZE";

            forecasts.add(CustomerMarkovClvDto.builder()
                    .userId(u.getId())
                    .customerName(u.getFullName() != null ? u.getFullName() : "Thành Viên UTE")
                    .currentMarkovState(STATE_NAMES[stateIdx])
                    .loyaltyTier(tier)
                    .activeRetentionProb12M(activeRetentionProb)
                    .vipUpgradeProb12M(vipProb)
                    .churnAbsorptionProb12M(churnProb)
                    .expected12MonthClvVnd(personalClv)
                    .maxRetentionSubsidyVnd(maxSubsidy)
                    .nextBestOfferStrategy(recommendMarkovStrategy(stateIdx, maxSubsidy))
                    .build());
        }

        forecasts.sort(Comparator.comparing(CustomerMarkovClvDto::getExpected12MonthClvVnd).reversed());
        BigDecimal avgClv = forecasts.isEmpty()
                ? BigDecimal.ZERO
                : portfolioTotal.divide(BigDecimal.valueOf(forecasts.size()), 0, RoundingMode.HALF_UP);

        return MarkovClvSummaryDto.builder()
                .horizonMonths(H)
                .monthlyDiscountRate(MONTHLY_DISCOUNT_RATE)
                .totalEvaluatedMembers(forecasts.size())
                .totalPortfolio12MonthClvVnd(portfolioTotal)
                .averageCustomerClvVnd(avgClv)
                .transitionProbabilityMatrix(readableMatrix)
                .stateBaselineClvVnd(stateClvMap)
                .algorithm("5-State First-Order Discrete-Time Markov Chain (DTMC) + Dirichlet-Smoothed Matrix-Geometric Discounted CLV")
                .customerForecasts(forecasts)
                .build();
    }

    public static double[][] normalizeTransitionMatrix(double[][] counts) {
        int n = counts.length;
        double[][] p = new double[n][n];
        for (int i = 0; i < n; i++) {
            double rowSum = 0.0;
            for (int j = 0; j < n; j++) rowSum += Math.max(0.0, counts[i][j]);
            if (rowSum <= 1e-12) {
                p[i][i] = 1.0;
            } else {
                for (int j = 0; j < n; j++) p[i][j] = Math.max(0.0, counts[i][j]) / rowSum;
            }
        }
        return p;
    }

    public static double[] computeDiscountedClvVector(double[][] P, double[] reward, double gamma, int horizon) {
        int n = P.length;
        double[] clv = new double[n];
        double[] currentTerm = Arrays.copyOf(reward, n); // t = 0: P^0 * r = r

        for (int t = 0; t < horizon; t++) {
            double discountFactor = Math.pow(gamma, t);
            for (int i = 0; i < n; i++) {
                clv[i] += discountFactor * currentTerm[i];
            }
            // Next term = P * currentTerm
            double[] next = new double[n];
            for (int i = 0; i < n; i++) {
                double s = 0.0;
                for (int j = 0; j < n; j++) s += P[i][j] * currentTerm[j];
                next[i] = s;
            }
            currentTerm = next;
        }
        return clv;
    }

    public static double[][] matrixPower(double[][] M, int exp) {
        int n = M.length;
        double[][] res = new double[n][n];
        for (int i = 0; i < n; i++) res[i][i] = 1.0;
        double[][] base = new double[n][n];
        for (int i = 0; i < n; i++) System.arraycopy(M[i], 0, base[i], 0, n);

        int e = exp;
        while (e > 0) {
            if ((e & 1) == 1) res = multiply(res, base);
            base = multiply(base, base);
            e >>= 1;
        }
        return res;
    }

    private static double[][] multiply(double[][] A, double[][] B) {
        int n = A.length;
        double[][] C = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < n; k++) {
                double aik = A[i][k];
                if (aik == 0.0) continue;
                for (int j = 0; j < n; j++) {
                    C[i][j] += aik * B[k][j];
                }
            }
        }
        return C;
    }

    private static int classifyCurrentMarkovState(User u, List<Order> completed, LocalDateTime now) {
        if (completed.isEmpty()) {
            long accountAgeDays = u.getCreatedAt() != null
                    ? Math.max(0, Duration.between(u.getCreatedAt(), now).toDays())
                    : 10;
            return accountAgeDays <= 30 ? 0 : 4;
        }
        LocalDateTime lastOrder = completed.get(completed.size() - 1).getCreatedAt();
        long recencyDays = lastOrder != null ? Math.max(0, Duration.between(lastOrder, now).toDays()) : 30;
        int freq = completed.size();

        if (recencyDays > 65) return 4; // CHURNED
        if (recencyDays > 28) return 3; // AT_RISK_DORMANT
        if (freq >= 6) return 2;        // VIP_CHAMPION
        if (freq >= 2) return 1;        // ACTIVE_REGULAR
        return 0;                       // NEW_MEMBER
    }

    private static String recommendMarkovStrategy(int stateIdx, BigDecimal maxSubsidy) {
        return switch (stateIdx) {
            case 2 -> "Duy trì VIP Champion: Mời nếm thử Micro-lot Geisha mới & giữ nguyên đặc quyền tích điểm x2 (không cần giảm giá sâu).";
            case 1 -> "Thúc đẩy lên VIP: Kích hoạt thử thách 3 ly trong 14 ngày tặng 1 Bánh Nướng (ngân sách tối đa " + maxSubsidy + "₫).";
            case 0 -> "Chuyển đổi đơn thứ 2 (Onboarding): Nhắc hạn ưu đãi thành viên mới trong 7 ngày đầu để vượt rào cản rời bỏ sớm.";
            case 3 -> "Can thiệp chống trôi sang Churned: Gửi Voucher cá nhân hóa món yêu thích tối đa " + maxSubsidy + "₫.";
            default -> "Chiến dịch Win-back có kiểm soát chi phí: Chỉ gửi ưu đãi khi ra mắt bộ sưu tập theo mùa.";
        };
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

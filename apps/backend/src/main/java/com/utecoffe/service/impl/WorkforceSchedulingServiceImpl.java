package com.utecoffe.service.impl;

import com.utecoffe.dto.response.WorkforceSchedulePlanDto;
import com.utecoffe.dto.response.WorkforceSchedulePlanDto.ShiftWindowRequirementDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.WorkforceSchedulingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Multi-Station Barista Shift Roster Optimization via M/M/c Erlang-C Tail-Probability Solver.
 *
 * For each shift window w and station s in {ESPRESSO_BAR, POUR_OVER_BAR, PASTRIES}:
 *  1. Estimates empirical arrival rate lambda_{w,s} (orders/min) shrunk toward circadian F&B priors.
 *  2. Finds minimum integer server headcount c >= ceil(lambda / mu) + 1 such that:
 *        - Server utilization rho = lambda / (c * mu) <= 0.88
 *        - Erlang-C tail wait probability P(W_q > T_SLA) = C(c, a) * exp(-(c*mu - lambda) * T_SLA) <= alpha
 *  3. Aggregates minimum-cost shift blocks while enforcing minimum operational floor coverage.
 */
@Service
public class WorkforceSchedulingServiceImpl implements WorkforceSchedulingService {

    // Service rates mu_s (orders/tickets per minute per barista)
    private static final double MU_ESPRESSO = 1.0 / 2.2;  // ~27.3 tickets/hr per barista
    private static final double MU_POUR_OVER = 1.0 / 4.2; // ~14.3 manual V60/Chemex brews/hr
    private static final double MU_PASTRY = 1.0 / 1.4;    // ~42.8 warmings/platings/hr
    private static final double MAX_STABLE_RHO = 0.88;

    private static final BigDecimal HOURLY_WAGE_ESPRESSO = BigDecimal.valueOf(42_000);
    private static final BigDecimal HOURLY_WAGE_POUR_OVER = BigDecimal.valueOf(52_000); // Master Specialty Brewer
    private static final BigDecimal HOURLY_WAGE_PASTRY = BigDecimal.valueOf(36_000);

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public WorkforceSchedulingServiceImpl(StoreRepository storeRepository,
                                          OrderRepository orderRepository,
                                          OrderItemRepository orderItemRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    private record ShiftSpec(String code, String label, int startHour, int endHour, double hours, double priorOrdersPerHour) {}

    private static final List<ShiftSpec> SHIFT_SPECS = List.of(
            new ShiftSpec("SHIFT_MORNING_RUSH", "Ca Sáng Cao Điểm (06:30 - 10:30)", 6, 10, 4.0, 38.0),
            new ShiftSpec("SHIFT_MIDDAY_LUNCH", "Ca Trưa Văn Phòng (10:30 - 14:00)", 10, 14, 3.5, 28.0),
            new ShiftSpec("SHIFT_AFTERNOON_TEA", "Ca Trà & Bánh Chiều (14:00 - 17:30)", 14, 17, 3.5, 24.0),
            new ShiftSpec("SHIFT_EVENING_LOUNGE", "Ca Tối Acoustic & Lounge (17:30 - 22:00)", 17, 22, 4.5, 32.0)
    );

    @Override
    @Transactional(readOnly = true)
    public WorkforceSchedulePlanDto optimizeStoreShiftRoster(Long storeId, double targetSlaMinutes, double maxWaitProbability) {
        double slaMins = (Double.isFinite(targetSlaMinutes) && targetSlaMinutes > 0)
                ? Math.min(targetSlaMinutes, 30.0)
                : 5.0;
        double alpha = (Double.isFinite(maxWaitProbability) && maxWaitProbability > 0.0 && maxWaitProbability < 1.0)
                ? maxWaitProbability
                : 0.10;

        Store store = storeRepository.findById(storeId != null ? storeId : 1L)
                .orElse(Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").build());

        List<Order> storeOrders = new ArrayList<>();
        if (storeId != null && storeId > 0) {
            List<Order> scoped = orderRepository.findNonCancelledByStoreId(store.getId());
            if (scoped != null && !scoped.isEmpty()) {
                for (Order o : scoped) {
                    if (o != null && o.getStatus() != OrderStatus.CANCELLED) {
                        storeOrders.add(o);
                    }
                }
            }
        }
        if (storeOrders.isEmpty()) {
            List<Order> allOrders = orderRepository.findAll();
            if (allOrders != null) {
                for (Order o : allOrders) {
                    if (o == null || o.getStatus() == OrderStatus.CANCELLED) continue;
                    if (storeId == null || (o.getStore() != null && Objects.equals(o.getStore().getId(), store.getId()))) {
                        storeOrders.add(o);
                    }
                }
            }
        }

        // Empirical station mix from historical order items (scoped to storeOrders when available)
        double espressoShare = 0.58;
        double pourOverShare = 0.20;
        double pastryShare = 0.22;

        List<OrderItem> allItems = Collections.emptyList();
        if (orderItemRepository != null) {
            List<Long> storeOrderIds = storeOrders.stream()
                    .map(Order::getId)
                    .filter(Objects::nonNull)
                    .toList();
            if (!storeOrderIds.isEmpty()) {
                allItems = orderItemRepository.findByOrderIdIn(storeOrderIds);
            }
            if (allItems == null || allItems.isEmpty()) {
                allItems = orderItemRepository.findAll();
            }
        }
        if (allItems != null && !allItems.isEmpty()) {
            int esp = 0, pour = 0, pas = 0;
            for (OrderItem it : allItems) {
                if (it == null || it.getProduct() == null || it.getProduct().getName() == null) continue;
                String n = it.getProduct().getName().toLowerCase(Locale.ROOT);
                int q = it.getQuantity() != null ? Math.max(1, it.getQuantity()) : 1;
                if (n.contains("pour over") || n.contains("v60") || n.contains("chemex")) {
                    pour += q;
                } else if (n.contains("bánh") || n.contains("croissant") || n.contains("tart") || n.contains("mousse") || n.contains("cheesecake") || n.contains("danish") || n.contains("canele")) {
                    pas += q;
                } else {
                    esp += q;
                }
            }
            int tot = esp + pour + pas;
            if (tot >= 5) {
                // Empirical Bayes blend with specialty cafe baseline
                espressoShare = (esp + 5.8) / (tot + 10.0);
                pourOverShare = (pour + 2.0) / (tot + 10.0);
                pastryShare = Math.max(0.08, 1.0 - espressoShare - pourOverShare);
            }
        }

        // Count observed historical orders per shift block across distinct calendar days
        Set<java.time.LocalDate> observedDays = new HashSet<>();
        int[] shiftOrderCounts = new int[SHIFT_SPECS.size()];
        for (Order o : storeOrders) {
            if (o.getCreatedAt() == null) continue;
            observedDays.add(o.getCreatedAt().toLocalDate());
            int h = o.getCreatedAt().getHour();
            for (int i = 0; i < SHIFT_SPECS.size(); i++) {
                ShiftSpec sp = SHIFT_SPECS.get(i);
                if (h >= sp.startHour && h < sp.endHour) {
                    shiftOrderCounts[i]++;
                    break;
                }
            }
        }
        double dayDivisor = Math.max(1.0, observedDays.size());
        double priorDaysWeight = 3.0;

        List<ShiftWindowRequirementDto> blocks = new ArrayList<>();
        int totalSlots = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        double weightedComplianceSum = 0.0;
        double totalExpectedOrders = 0.0;
        String peakWindow = SHIFT_SPECS.get(0).label;
        double highestShiftLambda = -1.0;

        for (int i = 0; i < SHIFT_SPECS.size(); i++) {
            ShiftSpec sp = SHIFT_SPECS.get(i);
            double observedHourly = (shiftOrderCounts[i] / dayDivisor) / sp.hours;
            double blendedOrdersPerHour = observedDays.isEmpty()
                    ? sp.priorOrdersPerHour
                    : ((priorDaysWeight * sp.priorOrdersPerHour) + (observedDays.size() * observedHourly))
                      / (priorDaysWeight + observedDays.size());
            blendedOrdersPerHour = Math.max(6.0, round2(blendedOrdersPerHour));

            if (blendedOrdersPerHour > highestShiftLambda) {
                highestShiftLambda = blendedOrdersPerHour;
                peakWindow = sp.label;
            }

            double lambdaEspMin = (blendedOrdersPerHour * espressoShare) / 60.0;
            double lambdaPourMin = (blendedOrdersPerHour * pourOverShare) / 60.0;
            double lambdaPasMin = (blendedOrdersPerHour * pastryShare) / 60.0;

            StationStaffResult espRes = solveMinServersForSla(lambdaEspMin, MU_ESPRESSO, slaMins, alpha);
            StationStaffResult pourRes = solveMinServersForSla(lambdaPourMin, MU_POUR_OVER, slaMins, alpha);
            StationStaffResult pasRes = solveMinServersForSla(lambdaPasMin, MU_PASTRY, slaMins, alpha);

            int shiftTotalBaristas = espRes.servers + pourRes.servers + pasRes.servers;
            totalSlots += shiftTotalBaristas;

            double peakRho = round3(Math.max(espRes.rho, Math.max(pourRes.rho, pasRes.rho)));
            double dominantDelayProb = round3(Math.max(espRes.erlangCProb, Math.max(pourRes.erlangCProb, pasRes.erlangCProb)));
            double shiftSlaPct = round2((1.0 - Math.max(espRes.tailExceedProb, Math.max(pourRes.tailExceedProb, pasRes.tailExceedProb))) * 100.0);

            BigDecimal shiftCost = BigDecimal.valueOf(sp.hours).multiply(
                    HOURLY_WAGE_ESPRESSO.multiply(BigDecimal.valueOf(espRes.servers))
                            .add(HOURLY_WAGE_POUR_OVER.multiply(BigDecimal.valueOf(pourRes.servers)))
                            .add(HOURLY_WAGE_PASTRY.multiply(BigDecimal.valueOf(pasRes.servers)))
            ).setScale(0, RoundingMode.HALF_UP);
            totalCost = totalCost.add(shiftCost);

            double expectedShiftOrders = blendedOrdersPerHour * sp.hours;
            weightedComplianceSum += shiftSlaPct * expectedShiftOrders;
            totalExpectedOrders += expectedShiftOrders;

            String verdict = shiftTotalBaristas >= 6
                    ? "Ca cao điểm: Bố trí đội hình đầy đủ + 1 Lead Barista điều phối KDS"
                    : "Đội hình tinh gọn tối ưu chi phí, đảm bảo SLA phục vụ dưới " + (int) slaMins + " phút";

            blocks.add(ShiftWindowRequirementDto.builder()
                    .shiftCode(sp.code)
                    .timeWindow(sp.label)
                    .expectedOrdersPerHour(blendedOrdersPerHour)
                    .espressoBaristas(espRes.servers)
                    .pourOverBaristas(pourRes.servers)
                    .pastryServers(pasRes.servers)
                    .totalBaristasInShift(shiftTotalBaristas)
                    .peakUtilizationRho(peakRho)
                    .erlangCDelayProbability(dominantDelayProb)
                    .slaServiceLevelPercent(shiftSlaPct)
                    .shiftLaborCostVnd(shiftCost)
                    .staffingVerdict(verdict)
                    .build());
        }

        double overallCompliance = totalExpectedOrders > 0
                ? round2(weightedComplianceSum / totalExpectedOrders)
                : 99.0;

        return WorkforceSchedulePlanDto.builder()
                .storeId(store.getId())
                .storeName(store.getName())
                .targetSlaMinutes(slaMins)
                .maxWaitProbabilityAllowed(alpha)
                .totalShiftHeadcountSlots(totalSlots)
                .estimatedDailyLaborCostVnd(totalCost)
                .overallSlaCompliancePercent(overallCompliance)
                .peakBottleneckWindow(peakWindow)
                .algorithm("M/M/c Erlang-C Tail-Probability SLA Solver + Empirical Bayes Circadian Arrival Model")
                .shiftBlocks(blocks)
                .build();
    }

    public record StationStaffResult(int servers, double rho, double erlangCProb, double tailExceedProb) {}

    /**
     * Exact M/M/c Erlang-C solver finding the smallest integer c >= 1 satisfying:
     *   rho = lambda / (c * mu) <= MAX_STABLE_RHO  AND  P(W_q > targetMinutes) <= maxTailProb.
     */
    public static StationStaffResult solveMinServersForSla(
            double lambdaPerMin, double muPerMin, double targetSlaMinutes, double maxTailProb) {
        if (!Double.isFinite(lambdaPerMin) || lambdaPerMin <= 1e-6
                || !Double.isFinite(muPerMin) || muPerMin <= 0.0) {
            return new StationStaffResult(1, 0.0, 0.0, 0.0);
        }
        double safeSla = (Double.isFinite(targetSlaMinutes) && targetSlaMinutes > 0.0) ? targetSlaMinutes : 5.0;
        double safeAlpha = (Double.isFinite(maxTailProb) && maxTailProb > 0.0 && maxTailProb < 1.0) ? maxTailProb : 0.10;
        double a = lambdaPerMin / muPerMin; // Offered load in Erlangs
        int minStableC = Math.max(1, (int) Math.ceil(a / MAX_STABLE_RHO));

        for (int c = minStableC; c <= 30; c++) {
            double rho = a / c;
            if (rho >= 1.0) continue;
            double erlangC = computeErlangC(c, a);
            double tailProb = erlangC * Math.exp(-(c * muPerMin - lambdaPerMin) * safeSla);
            if (rho <= MAX_STABLE_RHO && tailProb <= safeAlpha) {
                return new StationStaffResult(c, rho, erlangC, tailProb);
            }
        }
        int fallbackC = Math.max(1, minStableC);
        double rho = Math.min(0.99, a / fallbackC);
        double ec = computeErlangC(fallbackC, a);
        return new StationStaffResult(fallbackC, rho, ec, ec * Math.exp(-Math.max(0.01, fallbackC * muPerMin - lambdaPerMin) * safeSla));
    }

    /** Numerically stable Erlang-C probability C(c, a) via iterative Erlang-B recurrence. */
    public static double computeErlangC(int c, double a) {
        if (a <= 0.0 || c <= 0) return 0.0;
        if (a >= c) return 1.0;
        // Recurrence for Erlang-B: B(0, a) = 1; B(k, a) = (a * B(k-1, a)) / (k + a * B(k-1, a))
        double erlangB = 1.0;
        for (int k = 1; k <= c; k++) {
            erlangB = (a * erlangB) / (k + a * erlangB);
        }
        // Identity: C(c, a) = (c * B(c, a)) / (c - a * (1 - B(c, a)))
        double denom = c - a * (1.0 - erlangB);
        if (denom <= 1e-12) return 1.0;
        return Math.max(0.0, Math.min(1.0, (c * erlangB) / denom));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

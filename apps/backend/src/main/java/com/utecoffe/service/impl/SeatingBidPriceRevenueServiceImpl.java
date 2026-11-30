package com.utecoffe.service.impl;

import com.utecoffe.dto.response.TableBidPriceControlDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreTable;
import com.utecoffe.entity.TableReservation;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.ReservationStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.StoreTableRepository;
import com.utecoffe.repository.TableReservationRepository;
import com.utecoffe.service.SeatingBidPriceRevenueService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Network Revenue Management Dynamic Programming (EMSR-b / Bid-Price Displacement Control)
 * + Classic 1/e Optimal Stopping Threshold for F&B Table Inventory.
 *
 * Models remaining seat capacity c over the next booking horizon [1..H]:
 *   V(c, t) = sum_k p_k * max( R_k + V(c - a_k, t - 1), V(c, t - 1) ) + (1 - sum_k p_k) * V(c, t - 1)
 * Marginal seat shadow bid-price:
 *   pi(c, t) = V(c, t) - V(c - 1, t)
 * A party of size a_k is accepted iff R_k >= V(c, t - 1) - V(c - a_k, t - 1).
 * Uses classic Secretary 1/e explore phase threshold n_explore = round(N / e) to calibrate live walk-in ticket benchmarks.
 */
@Service
public class SeatingBidPriceRevenueServiceImpl implements SeatingBidPriceRevenueService {

    private static final double DEFAULT_TICKET_PER_GUEST_VND = 88_000.0;

    private final StoreRepository storeRepository;
    private final StoreTableRepository storeTableRepository;
    private final TableReservationRepository reservationRepository;
    private final OrderRepository orderRepository;

    public SeatingBidPriceRevenueServiceImpl(StoreRepository storeRepository,
                                             StoreTableRepository storeTableRepository,
                                             TableReservationRepository reservationRepository,
                                             OrderRepository orderRepository) {
        this.storeRepository = storeRepository;
        this.storeTableRepository = storeTableRepository;
        this.reservationRepository = reservationRepository;
        this.orderRepository = orderRepository;
    }

    public record BidPriceDpSolution(
            double[][] valueMatrix,
            double expectedRevenue,
            double fcfsExpectedRevenue,
            double marginalSingleSeatBidPrice
    ) {}

    /**
     * Exact finite-horizon Network Capacity DP for party classes {sizes[k], values[k], arrivalProbs[k]}.
     */
    public static BidPriceDpSolution solveSeatBidPriceDp(int remainingSeats, int horizonSteps,
                                                         int[] partySizes, double[] partyValues,
                                                         double[] arrivalProbs) {
        int C = Math.max(0, Math.min(120, remainingSeats));
        int T = Math.max(1, Math.min(80, horizonSteps));
        double[][] V = new double[C + 1][T + 1];
        double[][] fcfs = new double[C + 1][T + 1];

        double noArrivalProb = 1.0;
        for (double p : arrivalProbs) noArrivalProb -= p;
        noArrivalProb = Math.max(0.0, noArrivalProb);

        for (int t = 1; t <= T; t++) {
            for (int c = 1; c <= C; c++) {
                double val = noArrivalProb * V[c][t - 1];
                double valFcfs = noArrivalProb * fcfs[c][t - 1];
                for (int k = 0; k < partySizes.length; k++) {
                    int ak = partySizes[k];
                    double rk = partyValues[k];
                    double pk = arrivalProbs[k];
                    if (c >= ak) {
                        double acceptVal = rk + V[c - ak][t - 1];
                        double rejectVal = V[c][t - 1];
                        val += pk * Math.max(acceptVal, rejectVal);
                        valFcfs += pk * (rk + fcfs[c - ak][t - 1]);
                    } else {
                        val += pk * V[c][t - 1];
                        valFcfs += pk * fcfs[c][t - 1];
                    }
                }
                V[c][t] = val;
                fcfs[c][t] = valFcfs;
            }
        }
        double marginal = C >= 1 ? (V[C][T] - V[Math.max(0, C - 1)][T]) : 0.0;
        return new BidPriceDpSolution(V, V[C][T], fcfs[C][T], marginal);
    }

    @Override
    public TableBidPriceControlDto computeBidPriceGating(Long storeId) {
        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedStoreId = store != null ? store.getId() : 1L;
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";

        List<StoreTable> tables = storeTableRepository != null
                ? storeTableRepository.findByStoreIdAndIsActiveTrue(resolvedStoreId)
                : List.of();
        int totalSeats = 0;
        int occupiedSeats = 0;
        if (tables != null && !tables.isEmpty()) {
            for (StoreTable st : tables) {
                int cap = st.getCapacity() != null ? st.getCapacity() : 2;
                totalSeats += cap;
                if (Boolean.TRUE.equals(st.getIsOccupied())) {
                    occupiedSeats += cap;
                }
            }
        } else {
            totalSeats = 36;
            occupiedSeats = 14;
        }
        int freeSeats = Math.max(2, totalSeats - occupiedSeats);

        List<Order> storeOrders = orderRepository != null
                ? orderRepository.findAll().stream()
                        .filter(o -> o != null && o.getStatus() != OrderStatus.CANCELLED && o.getFinalAmount() != null)
                        .toList()
                : List.of();
        double avgTicketPerOrder = storeOrders.stream()
                .mapToDouble(o -> o.getFinalAmount().doubleValue())
                .average()
                .orElse(DEFAULT_TICKET_PER_GUEST_VND * 1.6);

        // Secretary 1/e optimal stopping explore sample: N / e
        int nCandidates = Math.max(8, Math.min(40, tables != null && !tables.isEmpty() ? tables.size() * 3 : 18));
        int exploreCount = Math.max(2, (int) Math.round(nCandidates / Math.E));
        double exploreBenchmark = storeOrders.stream()
                .limit(exploreCount)
                .mapToDouble(o -> o.getFinalAmount().doubleValue())
                .max()
                .orElse(avgTicketPerOrder * 1.35);

        // 4 party tiers: Solo/1-top, Duo/2-top, Quad/4-top Lounge, Group/6-top Workshop
        int[] partySizes = {1, 2, 4, 6};
        String[] labels = {"Solo Work / Bar Counter (1 khách)", "Couple / Quick Chat (2 khách)", "VIP Lounge Team (4 khách)", "Workstation / Group Tasting (6 khách)"};
        double ticketUnit = Math.max(65_000.0, avgTicketPerOrder / 1.8);
        double[] partyValues = {
                ticketUnit * 0.90,
                ticketUnit * 1.95,
                ticketUnit * 4.45,  // Higher per-seat pairing & pastry attach rate
                ticketUnit * 6.90
        };
        double[] arrivalProbs = {0.22, 0.34, 0.20, 0.08};

        int activeRes = reservationRepository != null
                ? (int) reservationRepository.findByStoreId(resolvedStoreId).stream()
                        .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.SEATED)
                        .count()
                : 3;
        int horizonSteps = Math.max(12, Math.min(32, 16 + activeRes * 2));

        BidPriceDpSolution dp = solveSeatBidPriceDp(freeSeats, horizonSteps, partySizes, partyValues, arrivalProbs);
        double[][] V = dp.valueMatrix();

        List<TableBidPriceControlDto.PartyTierGateDecision> decisions = new ArrayList<>();
        for (int k = 0; k < partySizes.length; k++) {
            int ak = partySizes[k];
            double displacementCost = freeSeats >= ak
                    ? Math.max(0.0, V[freeSeats][horizonSteps - 1] - V[freeSeats - ak][horizonSteps - 1])
                    : Double.POSITIVE_INFINITY;
            double net = partyValues[k] - displacementCost;
            String gate = net >= 0.0 ? "ACCEPT_IMMEDIATE (Đạt ngưỡng giá bóng)" : "HOLD_FOR_HIGH_YIELD (Giữ chỗ đón đoàn chi tiêu cao)";
            decisions.add(TableBidPriceControlDto.PartyTierGateDecision.builder()
                    .partySize(ak)
                    .segmentLabel(labels[k])
                    .expectedSpendingVnd(BigDecimal.valueOf(Math.round(partyValues[k])))
                    .opportunityDisplacementCostVnd(BigDecimal.valueOf(Double.isInfinite(displacementCost) ? 9_999_000L : Math.round(displacementCost)))
                    .netContributionValueVnd(BigDecimal.valueOf(Double.isInfinite(displacementCost) ? -9_999_000L : Math.round(net)))
                    .gatingDecision(gate)
                    .build());
        }

        double yieldGain = dp.fcfsExpectedRevenue() > 0
                ? Math.max(0.0, (dp.expectedRevenue() - dp.fcfsExpectedRevenue()) / dp.fcfsExpectedRevenue() * 100.0)
                : 0.0;

        return TableBidPriceControlDto.builder()
                .algorithm("Network Capacity Bid-Price Displacement DP (EMSR-b) + Secretary 1/e Optimal Stopping")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .totalSeatCapacity(totalSeats)
                .currentlyOccupiedSeats(occupiedSeats)
                .marginalBidPricePerSeatVnd(Math.round(dp.marginalSingleSeatBidPrice() * 10.0) / 10.0)
                .optimalStoppingExploreSampleSize(exploreCount)
                .bestObservedWalkInBenchmarkVnd(BigDecimal.valueOf(Math.round(exploreBenchmark)))
                .expectedControlledSessionRevenueVnd(BigDecimal.valueOf(Math.round(dp.expectedRevenue())))
                .yieldGainOverFcfsPercent(Math.round(yieldGain * 100.0) / 100.0)
                .partyTierDecisions(decisions)
                .build();
    }
}

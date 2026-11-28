package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ReservationYieldPlanDto;
import com.utecoffe.dto.response.ReservationYieldPlanDto.RecommendedTimeSlotDto;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreTable;
import com.utecoffe.entity.TableReservation;
import com.utecoffe.enums.ReservationStatus;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.StoreTableRepository;
import com.utecoffe.repository.TableReservationRepository;
import com.utecoffe.service.ReservationYieldService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Dynamic Table Yield & Slot Optimization Engine:
 *  1. Sweep-Line Interval Graph Coloring (O(N log N)) over 90-minute dining intervals [t_i, t_i + 89m]
 *     computing exact peak chromatic number chi(G) (minimum concurrent physical tables needed).
 *  2. Beta-Binomial Empirical Bayes + Logistic No-Show Probability Estimator
 *     combining customer's past no-show/cancellation record with lead-time and group-size covariates.
 *  3. Binomial Tail-Bound Safe Overbooking Buffer & +/-120m Alternative Slot Recommender.
 */
@Service
public class ReservationYieldServiceImpl implements ReservationYieldService {

    private static final int DINING_BLOCK_MINUTES = 89;
    private static final double BETA_PRIOR_ALPHA = 1.2; // ~15% baseline F&B no-show rate prior
    private static final double BETA_PRIOR_BETA = 6.8;

    private final StoreRepository storeRepository;
    private final StoreTableRepository tableRepository;
    private final TableReservationRepository reservationRepository;

    public ReservationYieldServiceImpl(StoreRepository storeRepository,
                                       StoreTableRepository tableRepository,
                                       TableReservationRepository reservationRepository) {
        this.storeRepository = storeRepository;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    public ReservationYieldPlanDto optimizeReservationSlots(
            Long storeId, int guestCount, LocalDateTime desiredTime, Long userId) {

        Store store = storeRepository.findById(storeId != null ? storeId : 1L)
                .orElse(Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").build());

        int guests = Math.max(1, Math.min(guestCount, 30));
        LocalDateTime targetTime = desiredTime != null ? desiredTime : LocalDateTime.now().plusHours(2).withSecond(0).withNano(0);
        LocalDate targetDate = targetTime.toLocalDate();

        List<StoreTable> compatibleTables = tableRepository.findByStoreIdAndIsActiveTrue(store.getId()).stream()
                .filter(t -> t.getCapacity() != null && t.getCapacity() >= guests)
                .sorted(Comparator.comparingInt(StoreTable::getCapacity))
                .toList();

        List<TableReservation> allStoreRes = reservationRepository.findByStoreId(store.getId());
        List<TableReservation> activeDayReservations = (allStoreRes != null ? allStoreRes : Collections.<TableReservation>emptyList())
                .stream()
                .filter(r -> r != null && r.getReservationTime() != null)
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED && r.getStatus() != ReservationStatus.COMPLETED)
                .filter(r -> r.getReservationTime().toLocalDate().equals(targetDate))
                .toList();

        // 1. Exact Interval Graph Chromatic Number chi(G) via Sweep-Line Min-Heap Coloring
        List<long[]> intervalsEpochMins = new ArrayList<>();
        for (TableReservation r : activeDayReservations) {
            long startMin = r.getReservationTime().atZone(java.time.ZoneId.systemDefault()).toEpochSecond() / 60L;
            intervalsEpochMins.add(new long[]{startMin, startMin + DINING_BLOCK_MINUTES});
        }
        int peakChromatic = computeIntervalChromaticNumber(intervalsEpochMins);

        // 2. Beta-Binomial + Covariate No-Show Probability
        List<TableReservation> userHistory = userId != null
                ? reservationRepository.findByUserIdOrderByReservationTimeDesc(userId)
                : Collections.emptyList();
        double leadHours = Math.max(0.0, Duration.between(LocalDateTime.now(), targetTime).toMinutes() / 60.0);
        double noShowProb = estimateNoShowProbability(userHistory, leadHours, guests);

        // 3. Safe Overbooking Buffer via Binomial Expected No-Shows at 85% confidence
        int totalCompatible = compatibleTables.size();
        int safeOverbooking = computeSafeOverbookingBuffer(totalCompatible, noShowProb, 0.15);

        // 4. Evaluate candidate slots in [-90, -60, -30, 0, +30, +60, +90, +120] minutes within operating hours (07:00..21:30)
        int[] offsets = {0, -30, 30, -60, 60, -90, 90, 120};
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy");
        List<RecommendedTimeSlotDto> slotDtos = new ArrayList<>();
        boolean desiredOpen = false;

        for (int offset : offsets) {
            LocalDateTime cand = targetTime.plusMinutes(offset);
            int hr = cand.getHour();
            if (hr < 7 || (hr == 21 && cand.getMinute() > 30) || hr >= 22) continue;
            if (cand.isBefore(LocalDateTime.now().minusMinutes(10))) continue;

            LocalDateTime wStart = cand.minusMinutes(DINING_BLOCK_MINUTES);
            LocalDateTime wEnd = cand.plusMinutes(DINING_BLOCK_MINUTES);

            Set<Long> busyIds = new HashSet<>();
            int concurrentCount = 0;
            for (TableReservation r : activeDayReservations) {
                if (!r.getReservationTime().isBefore(wStart) && !r.getReservationTime().isAfter(wEnd)) {
                    concurrentCount++;
                    if (r.getStoreTable() != null && r.getStoreTable().getId() != null) {
                        busyIds.add(r.getStoreTable().getId());
                    }
                }
            }

            List<StoreTable> freeTables = compatibleTables.stream()
                    .filter(t -> !busyIds.contains(t.getId()))
                    .toList();

            int freeCount = freeTables.size();
            if (offset == 0 && freeCount > 0) {
                desiredOpen = true;
            }
            if (freeCount <= 0 && safeOverbooking <= 0) {
                continue;
            }

            StoreTable bestTable = !freeTables.isEmpty() ? freeTables.get(0)
                    : (!compatibleTables.isEmpty() ? compatibleTables.get(0) : null);

            double slackRatio = totalCompatible > 0 ? (double) freeCount / totalCompatible : 0.0;
            double proximityScore = 1.0 - (Math.abs(offset) / 150.0);
            double yieldScore = round3((0.55 * proximityScore) + (0.45 * slackRatio));

            String badge = (offset == 0 && freeCount > 0) ? "KHUNG GIỜ YÊU CẦU (SẴN BÀN)"
                    : (slackRatio >= 0.70 ? "KHUNG GIỜ THOÁNG ĐÃNG TỐI ƯU" : "KHUNG GIỜ THAY THẾ GẦN NHẤT");

            slotDtos.add(RecommendedTimeSlotDto.builder()
                    .slotTimeFormatted(cand.format(fmt))
                    .slotIsoDateTime(cand.toString())
                    .offsetMinutesFromDesired(offset)
                    .concurrentColoredChannelsUsed(concurrentCount)
                    .freeCompatibleTables(freeCount)
                    .slotYieldScore(yieldScore)
                    .recommendedTableNumber(bestTable != null ? bestTable.getTableNumber() : "AUTO-ASSIGN")
                    .slotBadge(badge)
                    .build());
        }

        slotDtos.sort(Comparator.comparingDouble(RecommendedTimeSlotDto::getSlotYieldScore).reversed());
        List<RecommendedTimeSlotDto> topSlots = slotDtos.stream().limit(5).collect(Collectors.toList());

        return ReservationYieldPlanDto.builder()
                .storeId(store.getId())
                .storeName(store.getName())
                .evaluatedTimeFormatted(targetTime.format(fmt))
                .requestedGuestCount(guests)
                .activeCompatibleTables(totalCompatible)
                .peakIntervalChromaticLoad(peakChromatic)
                .empiricalNoShowProbability(round3(noShowProb))
                .safeOverbookingAllowanceTables(safeOverbooking)
                .desiredSlotAvailable(desiredOpen)
                .algorithm("Sweep-Line Interval Graph Coloring O(N log N) + Beta-Binomial No-Show & Binomial Overbooking Bound")
                .recommendedSlots(topSlots)
                .build();
    }

    /**
     * Exact Interval Graph Coloring via Min-Heap of end times: returns chromatic number chi(G),
     * i.e. minimum number of physical tables needed to serve all intervals without conflict.
     */
    public static int computeIntervalChromaticNumber(List<long[]> intervals) {
        if (intervals == null || intervals.isEmpty()) return 0;
        List<long[]> sorted = new ArrayList<>(intervals);
        sorted.sort(Comparator.comparingLong(a -> a[0]));

        PriorityQueue<Long> minEndHeap = new PriorityQueue<>();
        int maxColors = 0;
        for (long[] iv : sorted) {
            long start = iv[0];
            long end = iv[1];
            while (!minEndHeap.isEmpty() && minEndHeap.peek() < start) {
                minEndHeap.poll();
            }
            minEndHeap.offer(end);
            if (minEndHeap.size() > maxColors) {
                maxColors = minEndHeap.size();
            }
        }
        return maxColors;
    }

    public static double estimateNoShowProbability(List<TableReservation> history, double leadHours, int guestCount) {
        int noShowsOrCancels = 0;
        int totalPast = 0;
        if (history != null) {
            for (TableReservation r : history) {
                if (r == null || r.getStatus() == null) continue;
                if (r.getStatus() == ReservationStatus.CANCELLED) {
                    noShowsOrCancels++;
                    totalPast++;
                } else if (r.getStatus() == ReservationStatus.COMPLETED || r.getStatus() == ReservationStatus.SEATED) {
                    totalPast++;
                }
            }
        }
        double posteriorBase = (BETA_PRIOR_ALPHA + noShowsOrCancels) / (BETA_PRIOR_ALPHA + BETA_PRIOR_BETA + totalPast);
        double logit = Math.log(posteriorBase / Math.max(1e-6, 1.0 - posteriorBase));
        // Long lead time (>48h) and very large casual groups slightly increase no-show risk
        logit += Math.min(0.65, Math.max(0.0, (leadHours - 12.0) / 72.0) * 0.45);
        if (guestCount >= 8) {
            logit += 0.20;
        }
        double p = 1.0 / (1.0 + Math.exp(-logit));
        return Math.max(0.03, Math.min(0.75, p));
    }

    /**
     * Finds largest integer k >= 0 such that P(ShowUps > capacity | N = capacity + k, p_show = 1 - p_noshow) <= maxOverflowRisk.
     */
    public static int computeSafeOverbookingBuffer(int capacity, double noShowProb, double maxOverflowRisk) {
        if (capacity <= 2 || noShowProb <= 0.05) return 0;
        double pShow = 1.0 - noShowProb;
        int bestK = 0;
        for (int k = 1; k <= Math.min(5, capacity / 2); k++) {
            int n = capacity + k;
            double overflowProb = binomialTailGreaterThan(n, pShow, capacity);
            if (overflowProb <= maxOverflowRisk) {
                bestK = k;
            } else {
                break;
            }
        }
        return bestK;
    }

    private static double binomialTailGreaterThan(int n, double p, int threshold) {
        double tail = 0.0;
        for (int x = threshold + 1; x <= n; x++) {
            tail += Math.exp(logBinomPmf(n, x, p));
        }
        return Math.min(1.0, Math.max(0.0, tail));
    }

    private static double logBinomPmf(int n, int k, double p) {
        if (p <= 0.0) return k == 0 ? 0.0 : Double.NEGATIVE_INFINITY;
        if (p >= 1.0) return k == n ? 0.0 : Double.NEGATIVE_INFINITY;
        double logComb = logFactorial(n) - logFactorial(k) - logFactorial(n - k);
        return logComb + k * Math.log(p) + (n - k) * Math.log(1.0 - p);
    }

    private static double logFactorial(int m) {
        double s = 0.0;
        for (int i = 2; i <= m; i++) s += Math.log(i);
        return s;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

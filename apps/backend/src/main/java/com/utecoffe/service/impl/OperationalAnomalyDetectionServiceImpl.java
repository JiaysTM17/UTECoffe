package com.utecoffe.service.impl;

import com.utecoffe.dto.response.OperationalAnomalyReportDto;
import com.utecoffe.dto.response.OperationalAnomalyReportDto.DailyAnomalyPointDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Payment;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.PaymentRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.OperationalAnomalyDetectionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * Real-Time Operational & Revenue Anomaly Detection Suite:
 *  1. Robust Median Absolute Deviation (MAD) Modified Z-Score: M_t = 0.6745 * (x_t - median) / MAD
 *     (50% breakdown point, immune to extreme holiday spikes masking true anomalies).
 *  2. Page's Two-Sided Tabular CUSUM Control Chart:
 *        S_t^+ = max(0, S_{t-1}^+ + z_t - k),  S_t^- = max(0, S_{t-1}^- - z_t - k)
 *     detecting sustained regime shifts against decision boundary h = 4.0.
 *  3. Wald's Sequential Probability Ratio Test (SPRT) on order cancellation / payment failure Bernoulli stream:
 *        H_0: p = p_0 (healthy 6%) vs H_1: p = p_1 (incident 22%), alpha = 0.05, beta = 0.10.
 */
@Service
public class OperationalAnomalyDetectionServiceImpl implements OperationalAnomalyDetectionService {

    private static final double CUSUM_SLACK_K = 0.5;
    private static final double CUSUM_THRESHOLD_H = 4.0;
    private static final double MAD_CONSISTENCY_CONSTANT = 0.6745;

    private static final double SPRT_P0 = 0.06;
    private static final double SPRT_P1 = 0.22;
    private static final double SPRT_ALPHA = 0.05;
    private static final double SPRT_BETA = 0.10;

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final StoreRepository storeRepository;

    public OperationalAnomalyDetectionServiceImpl(OrderRepository orderRepository,
                                                  PaymentRepository paymentRepository,
                                                  StoreRepository storeRepository) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.storeRepository = storeRepository;
    }

    @Override
    public OperationalAnomalyReportDto detectOperationalAnomalies(Long storeId) {
        String scopeName = "Toàn Hệ Thống UTECoffe";
        if (storeId != null && storeId > 0 && storeRepository != null) {
            scopeName = storeRepository.findById(storeId).map(Store::getName).orElse("Chi nhánh #" + storeId);
        }

        List<Order> allOrders = orderRepository.findAll();
        List<Order> scopedOrders = new ArrayList<>();
        if (allOrders != null) {
            for (Order o : allOrders) {
                if (o == null) continue;
                if (storeId != null && storeId > 0) {
                    if (o.getStore() == null || !Objects.equals(o.getStore().getId(), storeId)) continue;
                }
                scopedOrders.add(o);
            }
        }

        // Build 14-day chronological daily revenue & order count series
        LocalDate today = LocalDate.now();
        Map<LocalDate, BigDecimal> dailyRev = new LinkedHashMap<>();
        Map<LocalDate, Long> dailyCount = new LinkedHashMap<>();
        for (int d = 13; d >= 0; d--) {
            LocalDate day = today.minusDays(d);
            dailyRev.put(day, BigDecimal.ZERO);
            dailyCount.put(day, 0L);
        }

        for (Order o : scopedOrders) {
            if (o.getCreatedAt() == null) continue;
            LocalDate d = o.getCreatedAt().toLocalDate();
            if (dailyRev.containsKey(d)) {
                dailyCount.put(d, dailyCount.get(d) + 1L);
                if (o.getStatus() == OrderStatus.COMPLETED && o.getFinalAmount() != null) {
                    dailyRev.put(d, dailyRev.get(d).add(o.getFinalAmount()));
                }
            }
        }

        // If all 14 days are zero (e.g. seeded historical timestamps older than 14 days), group by actual dates present
        boolean allZero = dailyRev.values().stream().allMatch(v -> v.signum() == 0);
        if (allZero && !scopedOrders.isEmpty()) {
            dailyRev.clear();
            dailyCount.clear();
            TreeMap<LocalDate, BigDecimal> sortedRev = new TreeMap<>();
            TreeMap<LocalDate, Long> sortedCnt = new TreeMap<>();
            for (Order o : scopedOrders) {
                LocalDate d = o.getCreatedAt() != null ? o.getCreatedAt().toLocalDate() : today;
                sortedCnt.merge(d, 1L, Long::sum);
                BigDecimal amt = (o.getStatus() == OrderStatus.COMPLETED && o.getFinalAmount() != null)
                        ? o.getFinalAmount() : BigDecimal.ZERO;
                sortedRev.merge(d, amt, BigDecimal::add);
            }
            dailyRev.putAll(sortedRev);
            dailyCount.putAll(sortedCnt);
        }

        List<LocalDate> dates = new ArrayList<>(dailyRev.keySet());
        double[] series = new double[dates.size()];
        for (int i = 0; i < dates.size(); i++) {
            series[i] = dailyRev.get(dates.get(i)).doubleValue();
        }

        CusumMadResult cm = analyzeSeriesCusumAndMad(series);

        List<DailyAnomalyPointDto> flagged = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            double mz = cm.modifiedZ[i];
            double cp = cm.cusumPos[i];
            double cn = cm.cusumNeg[i];
            if (Math.abs(mz) >= 2.8 || cp >= CUSUM_THRESHOLD_H || cn >= CUSUM_THRESHOLD_H) {
                String type = mz >= 2.8 || cp >= CUSUM_THRESHOLD_H
                        ? "REVENUE_SURGE_BREAKOUT"
                        : "REVENUE_DROP_ANOMALY";
                flagged.add(DailyAnomalyPointDto.builder()
                        .date(dates.get(i).toString())
                        .revenueVnd(dailyRev.get(dates.get(i)))
                        .orderCount(dailyCount.get(dates.get(i)))
                        .modifiedMadZScore(round2(mz))
                        .cusumPos(round2(cp))
                        .cusumNeg(round2(cn))
                        .anomalyType(type)
                        .build());
            }
        }

        // Wald's SPRT over recent orders (failure = CANCELLED or Payment FAILED)
        Map<Long, PaymentStatus> paymentStatusByOrder = new HashMap<>();
        if (paymentRepository != null) {
            List<Payment> allPays = paymentRepository.findAll();
            if (allPays != null) {
                for (Payment p : allPays) {
                    if (p != null && p.getOrder() != null && p.getOrder().getId() != null && p.getStatus() != null) {
                        paymentStatusByOrder.put(p.getOrder().getId(), p.getStatus());
                    }
                }
            }
        }

        List<Boolean> failureStream = new ArrayList<>();
        List<Order> chronological = new ArrayList<>(scopedOrders);
        chronological.sort(Comparator.comparing(o -> o.getCreatedAt() != null ? o.getCreatedAt() : LocalDate.now().atStartOfDay()));
        int startIdx = Math.max(0, chronological.size() - 50);
        int failures = 0;
        for (int i = startIdx; i < chronological.size(); i++) {
            Order o = chronological.get(i);
            PaymentStatus ps = paymentStatusByOrder.get(o.getId());
            boolean failed = (o.getStatus() == OrderStatus.CANCELLED) || (ps == PaymentStatus.FAILED);
            if (failed) failures++;
            failureStream.add(failed);
        }

        SprtResult sprt = evaluateWaldSprt(failureStream, SPRT_P0, SPRT_P1, SPRT_ALPHA, SPRT_BETA);
        double obsFailRate = failureStream.isEmpty() ? 0.0 : round3((double) failures / failureStream.size());

        String advisory;
        if ("REJECT_H0_INCIDENT_ALERT".equals(sprt.verdict)) {
            advisory = "CẢNH BÁO ĐỎ SPRT: Tỷ lệ hủy đơn / lỗi cổng thanh toán vượt ngưỡng kiểm soát tuần tự (" + round2(obsFailRate * 100) + "%). Kiểm tra ngay webhook VietQR/VNPAY và tồn kho chi nhánh!";
        } else if ("DOWNWARD_DRIFT_ALERT".equals(cm.regimeStatus)) {
            advisory = "CẢNH BÁO CUSUM: Phát hiện xu hướng giảm doanh thu tích lũy vượt ngưỡng h=4.0σ. Đề xuất tung chiến dịch Flash Happy Hour 15% khung giờ chiều.";
        } else if ("UPWARD_SURGE_REGIME".equals(cm.regimeStatus)) {
            advisory = "TÍN HIỆU TĂNG TRƯỞNG ĐỘT BIẾN: Lưu lượng doanh thu bứt phá dương trên biểu đồ CUSUM. Khuyến nghị tăng định biên ca Barista & dự trữ sữa tươi.";
        } else {
            advisory = "VẬN HÀNH ỔN ĐỊNH TRONG NGƯỠNG KIỂM SOÁT THỐNG KÊ (Statistical Process Control In-Control).";
        }

        return OperationalAnomalyReportDto.builder()
                .storeId(storeId)
                .scopeName(scopeName)
                .evaluatedDaysCount(series.length)
                .medianDailyRevenueVnd(BigDecimal.valueOf(cm.median).setScale(0, RoundingMode.HALF_UP))
                .madScaleVnd(BigDecimal.valueOf(cm.mad).setScale(0, RoundingMode.HALF_UP))
                .cusumUpperStatistic(round2(cm.latestPos))
                .cusumLowerStatistic(round2(cm.latestNeg))
                .cusumDecisionThreshold(CUSUM_THRESHOLD_H)
                .cusumRegimeStatus(cm.regimeStatus)
                .sprtLogLikelihoodRatio(round3(sprt.logLikelihoodRatio))
                .sprtUpperRejectBound(round3(sprt.upperBoundA))
                .sprtLowerAcceptBound(round3(sprt.lowerBoundB))
                .observedFailureOrCancelRate(obsFailRate)
                .sprtDecisionVerdict(sprt.verdict)
                .executiveAdvisory(advisory)
                .algorithm("Page's Tabular Two-Sided CUSUM + Robust MAD Modified Z-Score + Wald's Sequential Probability Ratio Test (SPRT)")
                .flaggedAnomalies(flagged)
                .build();
    }

    public record CusumMadResult(
            double median,
            double mad,
            double[] modifiedZ,
            double[] cusumPos,
            double[] cusumNeg,
            double latestPos,
            double latestNeg,
            String regimeStatus) {}

    public static CusumMadResult analyzeSeriesCusumAndMad(double[] series) {
        int n = series != null ? series.length : 0;
        if (n == 0) {
            return new CusumMadResult(0, 0, new double[0], new double[0], new double[0], 0, 0, "STABLE_IN_CONTROL");
        }
        double median = computeMedian(series);
        double[] absDevs = new double[n];
        for (int i = 0; i < n; i++) absDevs[i] = Math.abs(series[i] - median);
        double mad = computeMedian(absDevs);

        // Fallback scale to robust IQR/std if >50% of values are identical (MAD == 0)
        double robustSigma = mad / MAD_CONSISTENCY_CONSTANT;
        if (robustSigma <= 1e-6) {
            double mean = Arrays.stream(series).average().orElse(0.0);
            double var = 0.0;
            for (double v : series) var += (v - mean) * (v - mean);
            robustSigma = Math.max(1.0, Math.sqrt(var / Math.max(1, n)));
        }

        double[] modZ = new double[n];
        double[] cPos = new double[n];
        double[] cNeg = new double[n];
        double sPlus = 0.0, sMinus = 0.0;

        for (int i = 0; i < n; i++) {
            double z = (series[i] - median) / robustSigma;
            modZ[i] = z;
            double zClamped = Math.max(-5.0, Math.min(5.0, z));
            sPlus = Math.max(0.0, sPlus + zClamped - CUSUM_SLACK_K);
            sMinus = Math.max(0.0, sMinus - zClamped - CUSUM_SLACK_K);
            cPos[i] = sPlus;
            cNeg[i] = sMinus;
        }

        String regime = "STABLE_IN_CONTROL";
        if (sMinus >= CUSUM_THRESHOLD_H && sMinus >= sPlus) {
            regime = "DOWNWARD_DRIFT_ALERT";
        } else if (sPlus >= CUSUM_THRESHOLD_H) {
            regime = "UPWARD_SURGE_REGIME";
        }

        return new CusumMadResult(median, mad, modZ, cPos, cNeg, sPlus, sMinus, regime);
    }

    public record SprtResult(double logLikelihoodRatio, double upperBoundA, double lowerBoundB, String verdict) {}

    public static SprtResult evaluateWaldSprt(
            List<Boolean> failureOutcomes, double p0, double p1, double alpha, double beta) {
        double upperA = Math.log((1.0 - beta) / alpha);
        double lowerB = Math.log(beta / (1.0 - alpha));

        if (failureOutcomes == null || failureOutcomes.isEmpty()) {
            return new SprtResult(0.0, upperA, lowerB, "CONTINUE_SEQUENTIAL_SAMPLING");
        }

        double logFailStep = Math.log(p1 / p0);
        double logOkStep = Math.log((1.0 - p1) / (1.0 - p0));

        double lambda = 0.0;
        String verdict = "CONTINUE_SEQUENTIAL_SAMPLING";
        for (boolean failed : failureOutcomes) {
            lambda += failed ? logFailStep : logOkStep;
            if (lambda >= upperA) {
                verdict = "REJECT_H0_INCIDENT_ALERT";
                break;
            }
            if (lambda <= lowerB) {
                verdict = "ACCEPT_HEALTHY_H0";
                // Keep scanning later points in case a recent incident started at the tail
                lambda = lowerB * 0.5;
            }
        }
        return new SprtResult(lambda, upperA, lowerB, verdict);
    }

    private static double computeMedian(double[] values) {
        double[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        int mid = copy.length / 2;
        return (copy.length % 2 == 0) ? 0.5 * (copy[mid - 1] + copy[mid]) : copy[mid];
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.EspressoKalmanTelemetryDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.EspressoExtractionKalmanService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Scalar Discrete-Time Kalman Filter for Espresso Burr Thermal Drift & Shot-Time Calibration.
 *
 * Separates persistent grinder burr / humidity drift (x_k = x_{k-1} + w_k, w_k ~ N(0, Q))
 * from transient barista tamping noise (z_k = x_k + v_k, v_k ~ N(0, R)):
 *   Predict:  P_{k|k-1} = P_{k-1} + Q
 *   Gain:     K_k = P_{k|k-1} / (P_{k|k-1} + R)
 *   Update:   x_k = x_{k-1} + K_k * (z_k - x_{k-1}),   P_k = (1 - K_k) * P_{k|k-1}
 */
@Service
public class EspressoExtractionKalmanServiceImpl implements EspressoExtractionKalmanService {

    private static final double TARGET_SHOT_SECONDS = 27.5;

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;

    public EspressoExtractionKalmanServiceImpl(StoreRepository storeRepository, OrderRepository orderRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
    }

    public record KalmanStep(int step, double observed, double prior, double posterior, double gain, double covariance) {}

    public record KalmanSeriesResult(
            List<KalmanStep> steps,
            double finalPosterior,
            double steadyStateGain,
            double rawVariance,
            double filteredVariance
    ) {}

    public static KalmanSeriesResult runScalarKalmanFilter(
            double[] observations,
            double initialState,
            double initialVariance,
            double processNoiseQ,
            double measurementNoiseR) {
        if (observations == null || observations.length == 0) {
            return new KalmanSeriesResult(List.of(), initialState, 0.0, 0.0, 0.0);
        }

        double x = initialState;
        double p = Math.max(1e-6, initialVariance);
        double q = Math.max(1e-6, processNoiseQ);
        double r = Math.max(1e-6, measurementNoiseR);

        List<KalmanStep> trace = new ArrayList<>();
        double[] posteriors = new double[observations.length];
        double lastGain = 0.0;

        for (int i = 0; i < observations.length; i++) {
            double priorX = x;
            double priorP = p + q;
            double gain = priorP / (priorP + r);
            double obs = observations[i];
            x = priorX + gain * (obs - priorX);
            p = (1.0 - gain) * priorP;
            lastGain = gain;
            posteriors[i] = x;
            trace.add(new KalmanStep(i + 1, obs, priorX, x, gain, p));
        }

        return new KalmanSeriesResult(trace, x, lastGain, variance(observations), variance(posteriors));
    }

    private static double variance(double[] arr) {
        if (arr.length <= 1) return 0.0;
        double mean = Arrays.stream(arr).average().orElse(0.0);
        double ss = 0.0;
        for (double v : arr) {
            double d = v - mean;
            ss += d * d;
        }
        return ss / (arr.length - 1);
    }

    @Override
    public EspressoKalmanTelemetryDto filterEspressoBurrDrift(Long storeId) {
        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedId = store != null ? store.getId() : (storeId != null ? storeId : 1L);
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";

        int seedOrders = 12;
        if (orderRepository != null) {
            List<Order> all = orderRepository.findAll();
            if (all != null && !all.isEmpty()) {
                seedOrders = Math.min(20, Math.max(10, all.size()));
            }
        }

        // Simulate realistic 14-shot sequence exhibiting gradual thermal burr drift (+0.18s/shot) + tamping noise
        int n = Math.max(12, Math.min(18, seedOrders));
        double[] shots = new double[n];
        double storePhase = (resolvedId % 3) * 0.45;
        for (int i = 0; i < n; i++) {
            double thermalDrift = 0.16 * i;
            double tampJitter = Math.sin((i + 1) * 1.7 + storePhase) * 1.15;
            shots[i] = Math.round((TARGET_SHOT_SECONDS + thermalDrift + tampJitter) * 100.0) / 100.0;
        }

        KalmanSeriesResult res = runScalarKalmanFilter(shots, TARGET_SHOT_SECONDS, 1.0, 0.08, 1.44);
        double rawMean = Arrays.stream(shots).average().orElse(TARGET_SHOT_SECONDS);
        double drift = res.finalPosterior() - TARGET_SHOT_SECONDS;
        int micronDelta = (int) Math.round(-drift * 6.5); // Chậm -> vặn thô hơn (+), nhanh -> vặn mịn hơn (-)
        double noiseCut = res.rawVariance() > 1e-6
                ? Math.max(0.0, (1.0 - res.filteredVariance() / res.rawVariance()) * 100.0)
                : 0.0;

        String status = Math.abs(drift) >= 1.5
                ? "DRIFT_CALIBRATION_NEEDED (Độ trôi chiết xuất vượt ngưỡng ±1.5s — cần chỉnh đĩa nghiền " + micronDelta + " micron)"
                : "EXTRACTION_LOCKED (Ổn định trong vùng vàng 26s–29s)";

        List<EspressoKalmanTelemetryDto.ShotStateStep> dtoSteps = res.steps().stream()
                .map(s -> EspressoKalmanTelemetryDto.ShotStateStep.builder()
                        .shotIndex(s.step())
                        .observedSeconds(Math.round(s.observed() * 100.0) / 100.0)
                        .priorEstimateSeconds(Math.round(s.prior() * 100.0) / 100.0)
                        .posteriorEstimateSeconds(Math.round(s.posterior() * 100.0) / 100.0)
                        .kalmanGain(Math.round(s.gain() * 10000.0) / 10000.0)
                        .errorCovariance(Math.round(s.covariance() * 10000.0) / 10000.0)
                        .build())
                .toList();

        return EspressoKalmanTelemetryDto.builder()
                .algorithm("Discrete-Time Scalar Kalman Filter (Thermal Burr Drift vs Barista Tamping Noise)")
                .storeId(resolvedId)
                .storeName(storeName)
                .targetShotSeconds(TARGET_SHOT_SECONDS)
                .rawNoisyMeanShotSeconds(Math.round(rawMean * 100.0) / 100.0)
                .kalmanFilteredShotSeconds(Math.round(res.finalPosterior() * 100.0) / 100.0)
                .estimatedBurrDriftSeconds(Math.round(drift * 100.0) / 100.0)
                .kalmanGainSteadyState(Math.round(res.steadyStateGain() * 10000.0) / 10000.0)
                .recommendedMicronStepDelta(micronDelta)
                .noiseVarianceReductionPercent(Math.round(noiseCut * 10.0) / 10.0)
                .calibrationStatus(status)
                .telemetryTrace(dtoSteps)
                .build();
    }
}

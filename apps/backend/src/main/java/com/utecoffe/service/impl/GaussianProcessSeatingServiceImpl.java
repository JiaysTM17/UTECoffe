package com.utecoffe.service.impl;

import com.utecoffe.dto.response.GaussianProcessForecastDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.GaussianProcessSeatingService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact Gaussian Process Regression (Kriging with RBF Kernel & Cholesky Factorization)
 * for Store Patio Occupancy Mean & 95% Uncertainty Interval Prediction.
 */
@Service
public class GaussianProcessSeatingServiceImpl implements GaussianProcessSeatingService {

    private static final double SIGNAL_VAR = 225.0; // prior std-dev ~ 15%
    private static final double NOISE_VAR = 12.0;

    private final StoreRepository storeRepository;

    public GaussianProcessSeatingServiceImpl(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public record GpPrediction(double mean, double stdDev) {}

    public static List<GpPrediction> fitAndPredictGp(double[] trainX, double[] trainY,
                                                     double[] testX, double lengthScale, double noiseVar) {
        int n = trainX != null ? trainX.length : 0;
        if (n == 0 || testX == null) {
            return List.of();
        }
        double l = Math.max(0.4, lengthScale);
        double sn2 = Math.max(0.1, noiseVar);

        // Mean-center target observations around empirical sample average
        double priorMean = 0.0;
        for (double y : trainY) priorMean += y;
        priorMean /= n;

        double[] yCentered = new double[n];
        for (int i = 0; i < n; i++) yCentered[i] = trainY[i] - priorMean;

        double[][] kMat = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                kMat[i][j] = rbfKernel(trainX[i], trainX[j], l, SIGNAL_VAR) + (i == j ? sn2 : 0.0);
            }
        }

        double[][] cholL = cholesky(kMat);
        double[] z = forwardSub(cholL, yCentered);
        double[] alpha = backwardSubTranspose(cholL, z);

        List<GpPrediction> preds = new ArrayList<>(testX.length);
        for (double xs : testX) {
            double[] kStar = new double[n];
            for (int i = 0; i < n; i++) {
                kStar[i] = rbfKernel(trainX[i], xs, l, SIGNAL_VAR);
            }
            double mu = priorMean;
            for (int i = 0; i < n; i++) {
                mu += kStar[i] * alpha[i];
            }
            double[] v = forwardSub(cholL, kStar);
            double vNormSq = 0.0;
            for (double val : v) vNormSq += val * val;
            double var = Math.max(1e-4, rbfKernel(xs, xs, l, SIGNAL_VAR) - vNormSq);
            double clampedMean = Math.max(0.0, Math.min(100.0, mu));
            preds.add(new GpPrediction(round2(clampedMean), round2(Math.sqrt(var))));
        }
        return preds;
    }

    private static double rbfKernel(double x1, double x2, double l, double sigVar) {
        double diff = x1 - x2;
        return sigVar * Math.exp(-(diff * diff) / (2.0 * l * l));
    }

    private static double[][] cholesky(double[][] a) {
        int n = a.length;
        double[][] l = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double sum = 0.0;
                for (int k = 0; k < j; k++) sum += l[i][k] * l[j][k];
                if (i == j) {
                    l[i][j] = Math.sqrt(Math.max(1e-9, a[i][i] - sum));
                } else {
                    l[i][j] = (a[i][j] - sum) / Math.max(1e-9, l[j][j]);
                }
            }
        }
        return l;
    }

    private static double[] forwardSub(double[][] l, double[] b) {
        int n = b.length;
        double[] x = new double[n];
        for (int i = 0; i < n; i++) {
            double s = b[i];
            for (int k = 0; k < i; k++) s -= l[i][k] * x[k];
            x[i] = s / Math.max(1e-9, l[i][i]);
        }
        return x;
    }

    private static double[] backwardSubTranspose(double[][] l, double[] b) {
        int n = b.length;
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double s = b[i];
            for (int k = i + 1; k < n; k++) s -= l[k][i] * x[k];
            x[i] = s / Math.max(1e-9, l[i][i]);
        }
        return x;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @Override
    public GaussianProcessForecastDto forecastPatioOccupancyGp(Long storeId, double lengthScale) {
        Store store = (storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);

        Long resolvedId = store != null ? store.getId() : (storeId != null ? storeId : 1L);
        String storeName = store != null ? store.getName() : "UTECoffe Flagship";
        double safeL = Double.isFinite(lengthScale) ? Math.max(0.5, Math.min(8.0, lengthScale)) : 2.2;

        // Observed IoT patio seat sensor checkpoints (hours vs occupancy %)
        double[] obsHours = {7.5, 9.0, 11.5, 13.5, 16.0, 18.5, 20.5};
        double[] obsOcc = {48.0, 86.0, 54.0, 42.0, 68.0, 89.0, 72.0};
        double[] queryHours = {8.0, 10.0, 12.0, 14.5, 17.0, 19.5, 21.5};

        List<GpPrediction> gp = fitAndPredictGp(obsHours, obsOcc, queryHours, safeL, NOISE_VAR);
        List<GaussianProcessForecastDto.PosteriorPredictionPoint> dtoPoints = new ArrayList<>();
        for (int i = 0; i < queryHours.length; i++) {
            GpPrediction p = gp.get(i);
            double lo = round2(Math.max(0.0, p.mean() - 1.96 * p.stdDev()));
            double hi = round2(Math.min(100.0, p.mean() + 1.96 * p.stdDev()));
            dtoPoints.add(GaussianProcessForecastDto.PosteriorPredictionPoint.builder()
                    .hourOfDay(queryHours[i])
                    .posteriorMeanOccupancyPct(p.mean())
                    .posteriorStdDevPct(p.stdDev())
                    .ci95LowerPct(lo)
                    .ci95UpperPct(hi)
                    .build());
        }

        return GaussianProcessForecastDto.builder()
                .storeId(resolvedId)
                .storeName(storeName)
                .algorithm("Gaussian Process Regression (RBF Squared-Exponential Kernel & Cholesky LLT)")
                .rbfLengthScale(safeL)
                .noiseVarianceSigmaSq(NOISE_VAR)
                .observedControlHours(obsHours.length)
                .predictions(dtoPoints)
                .build();
    }
}

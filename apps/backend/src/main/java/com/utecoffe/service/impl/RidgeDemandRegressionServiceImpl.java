package com.utecoffe.service.impl;

import com.utecoffe.dto.response.RidgeRegressionDto;
import com.utecoffe.service.RidgeDemandRegressionService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * L2-Regularized Ridge Multivariate Linear Regression solved via exact Cholesky LL^T
 * decomposition on Normal Equations (X^T X + lambda * diag(0, 1, ..., 1)) beta = X^T y.
 */
@Service
public class RidgeDemandRegressionServiceImpl implements RidgeDemandRegressionService {

    public record RidgeModelOutcome(
            double intercept,
            double[] weights,
            double rSquared,
            double rmse) {}

    public static RidgeModelOutcome fitRidgeCholesky(double[][] features, double[] y, double lambda) {
        int n = features.length;
        int p = features[0].length;
        int cols = p + 1; // column 0 = unpenalized intercept
        double safeLambda = Double.isFinite(lambda) && lambda >= 0.0 ? lambda : 0.1;

        double[][] xtx = new double[cols][cols];
        double[] xty = new double[cols];

        for (int i = 0; i < n; i++) {
            double[] row = new double[cols];
            row[0] = 1.0;
            System.arraycopy(features[i], 0, row, 1, p);
            for (int r = 0; r < cols; r++) {
                xty[r] += row[r] * y[i];
                for (int c = 0; c < cols; c++) {
                    xtx[r][c] += row[r] * row[c];
                }
            }
        }

        // Tiny Tikhonov jitter on intercept guarantees SPD stability even for rank-deficient batches
        xtx[0][0] += 1e-8;
        for (int j = 1; j < cols; j++) {
            xtx[j][j] += safeLambda;
        }

        double[] beta = solveSymmetricCholesky(xtx, xty);
        double intercept = beta[0];
        double[] weights = new double[p];
        System.arraycopy(beta, 1, weights, 0, p);

        double meanY = 0.0;
        for (double v : y) meanY += v;
        meanY /= n;

        double ssRes = 0.0;
        double ssTot = 0.0;
        for (int i = 0; i < n; i++) {
            double pred = intercept;
            for (int j = 0; j < p; j++) pred += weights[j] * features[i][j];
            ssRes += Math.pow(y[i] - pred, 2);
            ssTot += Math.pow(y[i] - meanY, 2);
        }
        double r2 = ssTot > 1e-12 ? 1.0 - (ssRes / ssTot) : 1.0;
        double rmse = Math.sqrt(ssRes / n);

        return new RidgeModelOutcome(round4(intercept), weights, round4(r2), round4(rmse));
    }

    private static double[] solveSymmetricCholesky(double[][] a, double[] b) {
        int n = b.length;
        double[][] l = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double sum = a[i][j];
                for (int k = 0; k < j; k++) {
                    sum -= l[i][k] * l[j][k];
                }
                if (i == j) {
                    l[i][j] = Math.sqrt(Math.max(sum, 1e-10));
                } else {
                    l[i][j] = sum / l[j][j];
                }
            }
        }
        double[] z = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = b[i];
            for (int k = 0; k < i; k++) sum -= l[i][k] * z[k];
            z[i] = sum / l[i][i];
        }
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double sum = z[i];
            for (int k = i + 1; k < n; k++) sum -= l[k][i] * x[k];
            x[i] = sum / l[i][i];
        }
        return x;
    }

    @Override
    public RidgeRegressionDto estimateDemandElasticityRidge(String productSegment, double lambda) {
        String safeSeg = (productSegment == null || productSegment.isBlank()) ? "Iced Specialty Latte" : productSegment.trim();
        double safeLambda = (Double.isFinite(lambda) && lambda >= 0.0) ? lambda : 0.25;

        // Features: [priceDeviation10k, ambientTempC, promoActiveFlag, rainIntensity]
        double[][] x = {
                {0.0, 29.0, 0.0, 0.1},
                {0.5, 32.0, 0.0, 0.0},
                {-0.5, 34.0, 1.0, 0.0},
                {0.2, 26.0, 0.0, 0.8},
                {-0.4, 30.0, 1.0, 0.2},
                {0.8, 28.0, 0.0, 0.5},
                {0.0, 35.0, 1.0, 0.0},
                {-0.2, 31.0, 0.0, 0.3},
                {0.4, 33.5, 1.0, 0.0},
                {0.6, 25.0, 0.0, 0.9},
                {-0.6, 33.0, 1.0, 0.1},
                {0.1, 29.5, 0.0, 0.4}
        };
        double[] y = {148, 152, 212, 102, 184, 118, 224, 156, 198, 96, 206, 139};

        RidgeModelOutcome fit = fitRidgeCholesky(x, y, safeLambda);

        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("priceDeviation10kVnd", round4(fit.weights()[0]));
        weights.put("ambientTempC", round4(fit.weights()[1]));
        weights.put("promoActiveFlag", round4(fit.weights()[2]));
        weights.put("rainIntensity", round4(fit.weights()[3]));

        double baseline = fit.intercept()
                + fit.weights()[0] * 0.0
                + fit.weights()[1] * 30.0
                + fit.weights()[2] * 0.0
                + fit.weights()[3] * 0.2;
        double hotPromo = fit.intercept()
                + fit.weights()[0] * (-0.3)
                + fit.weights()[1] * 35.0
                + fit.weights()[2] * 1.0
                + fit.weights()[3] * 0.0;

        return RidgeRegressionDto.builder()
                .productSegment(safeSeg)
                .algorithm("L2 Tikhonov Ridge Regression (Exact Cholesky Normal Equations)")
                .sampleObservations(x.length)
                .ridgeLambda(safeLambda)
                .intercept(fit.intercept())
                .featureWeights(weights)
                .rSquared(fit.rSquared())
                .rmseUnits(fit.rmse())
                .baselineDailyCupsForecast(round2(Math.max(0.0, baseline)))
                .hotDayPromoScenarioCups(round2(Math.max(0.0, hotPromo)))
                .build();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}

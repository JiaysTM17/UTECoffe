package com.utecoffe.service.impl;

import com.utecoffe.dto.response.NelderMeadPourOverDto;
import com.utecoffe.service.NelderMeadBrewService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Derivative-Free Nelder-Mead Downhill Simplex Optimizer (Reflection, Expansion, Contraction, Shrink)
 * for Artisan V60 / Kalita Pour-Over Blooming & Pour Cadence.
 */
@Service
public class NelderMeadBrewServiceImpl implements NelderMeadBrewService {

    private static final double ALPHA = 1.0; // reflection
    private static final double GAMMA = 2.0; // expansion
    private static final double RHO = 0.5;   // contraction
    private static final double SIGMA = 0.5; // shrink
    private static final int MAX_ITERS = 120;

    public record SimplexOutcome(double[] bestParams, double initialScore, double bestScore,
                                 double diameter, int iterations) {}

    public interface ObjectiveFn {
        double evaluateLoss(double[] x);
    }

    public static SimplexOutcome optimizeSimplex(double[] initialPoint, double[] stepScales, ObjectiveFn fn) {
        int dim = initialPoint.length;
        int nVertices = dim + 1;
        double[][] simplex = new double[nVertices][dim];
        simplex[0] = Arrays.copyOf(initialPoint, dim);
        for (int i = 0; i < dim; i++) {
            simplex[i + 1] = Arrays.copyOf(initialPoint, dim);
            simplex[i + 1][i] += stepScales[i];
        }

        double[] vals = new double[nVertices];
        for (int i = 0; i < nVertices; i++) vals[i] = fn.evaluateLoss(simplex[i]);
        double initialBestLoss = Arrays.stream(vals).min().orElse(0.0);

        int iters = 0;
        for (int iter = 1; iter <= MAX_ITERS; iter++) {
            iters = iter;
            Integer[] idx = new Integer[nVertices];
            for (int i = 0; i < nVertices; i++) idx[i] = i;
            Arrays.sort(idx, Comparator.comparingDouble(i -> vals[i]));

            double[][] sortedS = new double[nVertices][dim];
            double[] sortedV = new double[nVertices];
            for (int i = 0; i < nVertices; i++) {
                sortedS[i] = simplex[idx[i]];
                sortedV[i] = vals[idx[i]];
            }
            System.arraycopy(sortedS, 0, simplex, 0, nVertices);
            System.arraycopy(sortedV, 0, vals, 0, nVertices);

            if (simplexDiameter(simplex) < 1e-4) break;

            // Centroid excluding worst vertex simplex[dim]
            double[] centroid = new double[dim];
            for (int i = 0; i < dim; i++) {
                for (int j = 0; j < dim; j++) centroid[j] += simplex[i][j] / dim;
            }

            // Reflection
            double[] xr = new double[dim];
            for (int j = 0; j < dim; j++) xr[j] = centroid[j] + ALPHA * (centroid[j] - simplex[dim][j]);
            double fr = fn.evaluateLoss(xr);

            if (fr >= vals[0] && fr < vals[dim - 1]) {
                simplex[dim] = xr;
                vals[dim] = fr;
                continue;
            }

            // Expansion
            if (fr < vals[0]) {
                double[] xe = new double[dim];
                for (int j = 0; j < dim; j++) xe[j] = centroid[j] + GAMMA * (xr[j] - centroid[j]);
                double fe = fn.evaluateLoss(xe);
                if (fe < fr) {
                    simplex[dim] = xe;
                    vals[dim] = fe;
                } else {
                    simplex[dim] = xr;
                    vals[dim] = fr;
                }
                continue;
            }

            // Contraction
            boolean outside = fr < vals[dim];
            double[] xc = new double[dim];
            for (int j = 0; j < dim; j++) {
                xc[j] = outside
                        ? centroid[j] + RHO * (xr[j] - centroid[j])
                        : centroid[j] + RHO * (simplex[dim][j] - centroid[j]);
            }
            double fc = fn.evaluateLoss(xc);
            if (fc < (outside ? fr : vals[dim])) {
                simplex[dim] = xc;
                vals[dim] = fc;
                continue;
            }

            // Shrink toward best vertex simplex[0]
            for (int i = 1; i < nVertices; i++) {
                for (int j = 0; j < dim; j++) {
                    simplex[i][j] = simplex[0][j] + SIGMA * (simplex[i][j] - simplex[0][j]);
                }
                vals[i] = fn.evaluateLoss(simplex[i]);
            }
        }

        return new SimplexOutcome(simplex[0], round4(initialBestLoss), round4(vals[0]),
                round4(simplexDiameter(simplex)), iters);
    }

    private static double simplexDiameter(double[][] s) {
        double maxD = 0.0;
        for (int i = 1; i < s.length; i++) {
            double d = 0.0;
            for (int j = 0; j < s[0].length; j++) {
                double diff = s[i][j] - s[0][j];
                d += diff * diff;
            }
            maxD = Math.max(maxD, Math.sqrt(d));
        }
        return maxD;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    @Override
    public NelderMeadPourOverDto optimizePourOverSimplex(String dripperProfile) {
        String profile = (dripperProfile != null && !dripperProfile.isBlank())
                ? dripperProfile.trim() : "Hario V60 Ceramic - Gesha Washed";

        // Parameters: [bloomWaterRatio (x2.5..3.5), bloomSeconds (35..50), pourIntervalSec (18..30)]
        double targetRatio = profile.toLowerCase().contains("kalita") ? 2.6 : 3.0;
        double targetBloom = profile.toLowerCase().contains("kalita") ? 38.0 : 42.0;
        double targetPour = 22.0;

        ObjectiveFn sensoryLossFn = x -> {
            double eRatio = (x[0] - targetRatio) * 10.0;
            double eBloom = (x[1] - targetBloom) * 0.4;
            double ePour = (x[2] - targetPour) * 0.5;
            return (eRatio * eRatio) + (eBloom * eBloom) + (ePour * ePour) + 0.25 * Math.sin(x[0] - x[2]);
        };

        double[] start = {2.1, 25.0, 32.0};
        double[] steps = {0.4, 5.0, 4.0};
        SimplexOutcome res = optimizeSimplex(start, steps, sensoryLossFn);

        double initScore = Math.max(50.0, Math.round((95.0 - Math.min(35.0, Math.sqrt(res.initialScore()) * 2.5)) * 100.0) / 100.0);
        double bestScore = Math.max(50.0, Math.round((95.0 - Math.min(35.0, Math.sqrt(Math.max(0.0, res.bestScore())) * 2.5)) * 100.0) / 100.0);

        return NelderMeadPourOverDto.builder()
                .dripperProfile(profile)
                .algorithm("Derivative-Free Nelder-Mead Downhill Simplex Optimizer")
                .simplexIterations(res.iterations())
                .initialSensoryScore(initScore)
                .convergedSensoryScore(bestScore)
                .optimalBloomWaterRatio(round3(res.bestParams()[0]))
                .optimalBloomSeconds(round3(res.bestParams()[1]))
                .optimalPourIntervalSeconds(round3(res.bestParams()[2]))
                .simplexDiameterFinal(res.diameter())
                .build();
    }
}

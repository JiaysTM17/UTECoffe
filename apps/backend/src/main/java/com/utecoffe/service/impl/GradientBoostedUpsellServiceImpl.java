package com.utecoffe.service.impl;

import com.utecoffe.dto.response.GbdpUpsellPropensityDto;
import com.utecoffe.service.GradientBoostedUpsellService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Forward Stagewise Additive Gradient Boosted Decision Stumps (GBDT Log-Loss Deviance)
 * for Predicting Cart Pastry/Topping Upsell Conversion Propensity.
 *
 * Fits M shallow regression stumps h_m(x) against pseudo-residuals r_im = y_i - p_i
 * with learning-rate shrinkage nu = 0.25 to minimize binary cross-entropy loss.
 */
@Service
public class GradientBoostedUpsellServiceImpl implements GradientBoostedUpsellService {

    private static final double SHRINKAGE = 0.25;
    private static final List<String> FEATURES = List.of(
            "SubtotalScale", "MissingPastryFlag", "MorningWindowFlag", "LoyaltyRankNorm");

    public record DecisionStump(int featureIdx, double threshold, double leftVal, double rightVal, double gain) {}

    public record GbdtModel(double baseLogOdds, List<DecisionStump> stumps, double finalLogLoss) {}

    public static GbdtModel fitStumpEnsemble(double[][] x, double[] y, int trees) {
        int n = x != null ? x.length : 0;
        int dim = n > 0 ? x[0].length : 0;
        if (n == 0 || dim == 0) {
            return new GbdtModel(0.0, List.of(), 0.0);
        }

        double posRate = Math.max(0.05, Math.min(0.95, Arrays.stream(y).average().orElse(0.5)));
        double f0 = Math.log(posRate / (1.0 - posRate));
        double[] f = new double[n];
        Arrays.fill(f, f0);

        int mTrees = Math.max(5, Math.min(50, trees));
        List<DecisionStump> stumps = new ArrayList<>(mTrees);

        for (int m = 0; m < mTrees; m++) {
            double[] residuals = new double[n];
            double[] weights = new double[n];
            for (int i = 0; i < n; i++) {
                double p = 1.0 / (1.0 + Math.exp(-Math.max(-30.0, Math.min(30.0, f[i]))));
                residuals[i] = y[i] - p;
                weights[i] = Math.max(1e-4, p * (1.0 - p));
            }

            DecisionStump bestStump = findBestStump(x, residuals, weights, dim);
            stumps.add(bestStump);

            for (int i = 0; i < n; i++) {
                double leaf = (x[i][bestStump.featureIdx()] <= bestStump.threshold())
                        ? bestStump.leftVal() : bestStump.rightVal();
                f[i] += SHRINKAGE * leaf;
            }
        }

        double logLoss = 0.0;
        for (int i = 0; i < n; i++) {
            double p = Math.max(1e-9, Math.min(1.0 - 1e-9, 1.0 / (1.0 + Math.exp(-f[i]))));
            logLoss -= y[i] * Math.log(p) + (1.0 - y[i]) * Math.log(1.0 - p);
        }
        return new GbdtModel(f0, stumps, Math.round((logLoss / n) * 10000.0) / 10000.0);
    }

    private static DecisionStump findBestStump(double[][] x, double[] res, double[] w, int dim) {
        int n = x.length;
        int bestAttr = 0;
        double bestThresh = 0.5, bestLeft = 0.0, bestRight = 0.0, bestGain = -1.0;

        for (int attr = 0; attr < dim; attr++) {
            for (int i = 0; i < n; i++) {
                double thr = x[i][attr];
                double rL = 0, wL = 0, rR = 0, wR = 0;
                double sumResL = 0, sumResR = 0;
                int cL = 0, cR = 0;
                for (int k = 0; k < n; k++) {
                    if (x[k][attr] <= thr) {
                        sumResL += res[k];
                        wL += w[k];
                        cL++;
                    } else {
                        sumResR += res[k];
                        wR += w[k];
                        cR++;
                    }
                }
                if (cL == 0 || cR == 0) continue;
                rL = sumResL / Math.max(1e-6, wL);
                rR = sumResR / Math.max(1e-6, wR);
                double gain = (sumResL * sumResL) / cL + (sumResR * sumResR) / cR;
                if (gain > bestGain) {
                    bestGain = gain;
                    bestAttr = attr;
                    bestThresh = thr;
                    bestLeft = Math.max(-3.0, Math.min(3.0, rL));
                    bestRight = Math.max(-3.0, Math.min(3.0, rR));
                }
            }
        }
        return new DecisionStump(bestAttr, bestThresh, bestLeft, bestRight, Math.max(0.0, bestGain));
    }

    public static double predictProbability(GbdtModel model, double[] x) {
        double score = model.baseLogOdds();
        for (DecisionStump s : model.stumps()) {
            score += SHRINKAGE * (x[s.featureIdx()] <= s.threshold() ? s.leftVal() : s.rightVal());
        }
        return Math.round((1.0 / (1.0 + Math.exp(-Math.max(-30.0, Math.min(30.0, score))))) * 10000.0) / 10000.0;
    }

    @Override
    public GbdpUpsellPropensityDto scoreCartUpsellPropensity(int numTrees) {
        int trees = Math.max(8, Math.min(40, numTrees));
        double[][] trainX = {
                {0.45, 1.0, 1.0, 0.8}, {0.60, 1.0, 1.0, 1.0}, {0.85, 1.0, 1.0, 0.7}, {0.55, 1.0, 0.8, 0.9},
                {0.20, 0.0, 0.2, 0.2}, {0.30, 0.0, 0.1, 0.0}, {0.40, 0.0, 0.4, 0.3}, {0.25, 1.0, 0.1, 0.1},
                {0.75, 1.0, 0.9, 0.5}, {0.15, 0.0, 0.0, 0.0}
        };
        double[] trainY = {1, 1, 1, 1, 0, 0, 0, 0, 1, 0};

        GbdtModel model = fitStumpEnsemble(trainX, trainY, trees);

        double[][] scenarios = {
                {0.80, 1.0, 1.0, 0.9},
                {0.50, 1.0, 0.5, 0.4},
                {0.22, 0.0, 0.1, 0.1}
        };
        String[] scenarioNames = {
                "VIP Morning Cart (No Pastry Yet)",
                "Midday Regular Drink Basket",
                "Solo Late-Night Coffee With Pastry Already Added"
        };

        List<GbdpUpsellPropensityDto.BoostedCartEvaluation> evals = new ArrayList<>();
        for (int i = 0; i < scenarios.length; i++) {
            double prob = predictProbability(model, scenarios[i]);
            String action = prob >= 0.70 ? "SHOW_CROISSANT_COMBO_POPUP"
                    : (prob >= 0.40 ? "SUBTLE_TOPPING_CHIP" : "NO_UPSELL_SUPPRESS");
            evals.add(GbdpUpsellPropensityDto.BoostedCartEvaluation.builder()
                    .scenarioName(scenarioNames[i])
                    .predictedUpsellProbability(prob)
                    .upsellAction(action)
                    .build());
        }

        List<GbdpUpsellPropensityDto.StumpFeatureGain> topGains = new ArrayList<>();
        int show = Math.min(5, model.stumps().size());
        for (int i = 0; i < show; i++) {
            DecisionStump s = model.stumps().get(i);
            topGains.add(GbdpUpsellPropensityDto.StumpFeatureGain.builder()
                    .featureName(FEATURES.get(s.featureIdx()))
                    .splitThreshold(Math.round(s.threshold() * 100.0) / 100.0)
                    .squaredGain(Math.round(s.gain() * 1000.0) / 1000.0)
                    .build());
        }

        return GbdpUpsellPropensityDto.builder()
                .algorithm("Gradient Boosted Decision Stumps (Forward Stagewise Log-Loss Deviance)")
                .ensembleTrees(trees)
                .learningRateShrinkage(SHRINKAGE)
                .trainingLogLoss(model.finalLogLoss())
                .cartPredictions(evals)
                .topSplitGains(topGains)
                .build();
    }
}

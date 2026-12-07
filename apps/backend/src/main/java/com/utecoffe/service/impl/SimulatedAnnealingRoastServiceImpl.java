package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SimulatedAnnealingExtractionDto;
import com.utecoffe.service.SimulatedAnnealingRoastService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Metropolis-Hastings Simulated Annealing Optimizer for Espresso Extraction Dial-In.
 *
 * Searches bounded continuous control vector (tempC, grindMicron, pressureBar, doseG)
 * to minimize non-convex sensory extraction energy (EY deviation + channeling risk + thermal loss)
 * under geometric cooling T_{k+1} = 0.955 * T_k.
 */
@Service
public class SimulatedAnnealingRoastServiceImpl implements SimulatedAnnealingRoastService {

    private static final int ITERATIONS = 320;

    public record ExtractionState(double tempC, double grindMicron, double pressureBar, double doseG) {}

    public record AnnealingOutcome(ExtractionState optimal, double initialEnergy, double bestEnergy,
                                   double predictedYieldPct, List<SimulatedAnnealingExtractionDto.AnnealingStep> trace) {}

    public static double computeExtractionYield(ExtractionState s, double originFactor) {
        // Non-linear extraction physics response curve around optimal dial-in ridge
        double tempTerm = 0.24 * (s.tempC() - 90.0);
        double grindTerm = 0.032 * (340.0 - s.grindMicron());
        double pressureRidge = -0.35 * Math.pow(s.pressureBar() - 8.8, 2);
        double doseBalance = -0.18 * Math.pow(s.doseG() - 18.8, 2);
        double base = 18.6 + originFactor + tempTerm + grindTerm + pressureRidge + doseBalance;
        return Math.max(12.0, Math.min(26.5, base));
    }

    public static double evaluateEnergy(ExtractionState s, double targetYieldPct, double originFactor) {
        double yield = computeExtractionYield(s, originFactor);
        double yieldErrSq = Math.pow(yield - targetYieldPct, 2) * 3.0;
        // Too fine grind at high bar triggers channeling (uneven extraction); too hot scorches aromatics
        double channelingPenalty = Math.max(0.0, (240.0 - s.grindMicron()) * 0.015) * (s.pressureBar() / 9.0);
        double scorchPenalty = Math.max(0.0, s.tempC() - 94.5) * 2.2;
        double thermalCost = 0.05 * Math.pow(s.tempC() - 92.5, 2) + 0.25 * Math.pow(s.pressureBar() - 9.0, 2);
        return yieldErrSq + channelingPenalty + scorchPenalty + thermalCost;
    }

    public static AnnealingOutcome runSimulatedAnnealing(ExtractionState initial, double targetYieldPct, double originFactor) {
        Random rng = new Random(2026L);
        ExtractionState curr = initial;
        double currE = evaluateEnergy(curr, targetYieldPct, originFactor);
        double initialE = currE;

        ExtractionState best = curr;
        double bestE = currE;

        double temp = 5.5;
        List<SimulatedAnnealingExtractionDto.AnnealingStep> trace = new ArrayList<>();
        trace.add(SimulatedAnnealingExtractionDto.AnnealingStep.builder()
                .iteration(0).temperature(round3(temp)).bestEnergy(round4(bestE)).build());

        for (int k = 1; k <= ITERATIONS; k++) {
            double scale = Math.max(0.12, temp / 5.5);
            ExtractionState cand = new ExtractionState(
                    clamp(curr.tempC() + rng.nextGaussian() * 1.4 * scale, 86.0, 96.5),
                    clamp(curr.grindMicron() + rng.nextGaussian() * 18.0 * scale, 180.0, 420.0),
                    clamp(curr.pressureBar() + rng.nextGaussian() * 0.85 * scale, 6.0, 11.0),
                    clamp(curr.doseG() + rng.nextGaussian() * 0.9 * scale, 15.0, 22.0));

            double candE = evaluateEnergy(cand, targetYieldPct, originFactor);
            double delta = candE - currE;

            if (delta < 0.0 || rng.nextDouble() < Math.exp(-delta / Math.max(1e-6, temp))) {
                curr = cand;
                currE = candE;
                if (currE < bestE) {
                    best = curr;
                    bestE = currE;
                }
            }
            temp *= 0.962;
            if (k % 40 == 0 || k == ITERATIONS) {
                trace.add(SimulatedAnnealingExtractionDto.AnnealingStep.builder()
                        .iteration(k).temperature(round3(temp)).bestEnergy(round4(bestE)).build());
            }
        }

        double bestYield = computeExtractionYield(best, originFactor);
        return new AnnealingOutcome(best, round4(initialE), round4(bestE), round2(bestYield), trace);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    @Override
    public SimulatedAnnealingExtractionDto optimizeEspressoExtraction(String originProfile, double targetYieldPct) {
        String profile = (originProfile != null && !originProfile.isBlank())
                ? originProfile.trim() : "Cầu Đất Arabica Honey";
        double targetYield = Double.isFinite(targetYieldPct) ? clamp(targetYieldPct, 16.5, 24.0) : 20.5;
        double originFactor = profile.toLowerCase().contains("robusta") ? -0.45 : 0.35;

        // Deliberately uncalibrated cold/coarse morning baseline
        ExtractionState initial = new ExtractionState(87.2, 370.0, 10.6, 16.2);
        AnnealingOutcome out = runSimulatedAnnealing(initial, targetYield, originFactor);

        double impPct = out.initialEnergy() > 0
                ? round2(((out.initialEnergy() - out.bestEnergy()) / out.initialEnergy()) * 100.0)
                : 0.0;

        return SimulatedAnnealingExtractionDto.builder()
                .originProfile(profile)
                .algorithm("Metropolis-Hastings Simulated Annealing (Geometric Schedule Espresso Dial-In)")
                .annealingIterations(ITERATIONS)
                .initialEnergy(out.initialEnergy())
                .finalMinimumEnergy(out.bestEnergy())
                .improvementPercent(impPct)
                .optimalBrewTempCelsius(round2(out.optimal().tempC()))
                .optimalGrindMicron(round2(out.optimal().grindMicron()))
                .optimalPressureBar(round2(out.optimal().pressureBar()))
                .optimalDoseGrams(round2(out.optimal().doseG()))
                .predictedExtractionYieldPct(out.predictedYieldPct())
                .convergenceTrace(out.trace())
                .build();
    }
}

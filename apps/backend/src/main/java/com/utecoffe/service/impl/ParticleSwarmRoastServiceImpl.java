package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ParticleSwarmRoastDto;
import com.utecoffe.service.ParticleSwarmRoastService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Inertia-Weighted Particle Swarm Optimization (PSO) over continuous roaster controls:
 * [chargeTempC (185..225), drumAirflowPct (20..90), developmentTimeRatioPct (12..26)].
 */
@Service
public class ParticleSwarmRoastServiceImpl implements ParticleSwarmRoastService {

    public interface SwarmObjective {
        double evaluate(double[] position);
    }

    public record PsoOutcome(
            double[] globalBest,
            double initialBestValue,
            double convergedBestValue,
            List<Double> trace,
            int iterations) {}

    public static PsoOutcome runPso(
            double[] lowerBounds,
            double[] upperBounds,
            int swarmSize,
            int maxIterations,
            long seed,
            SwarmObjective objective) {
        int dim = lowerBounds.length;
        int safeSwarm = Math.max(6, Math.min(64, swarmSize));
        int safeIters = Math.max(5, Math.min(250, maxIterations));
        Random rng = new Random(seed);

        double[][] pos = new double[safeSwarm][dim];
        double[][] vel = new double[safeSwarm][dim];
        double[][] pBest = new double[safeSwarm][dim];
        double[] pBestVal = new double[safeSwarm];
        double[] vMax = new double[dim];

        for (int d = 0; d < dim; d++) {
            vMax[d] = 0.25 * (upperBounds[d] - lowerBounds[d]);
        }

        double[] gBest = new double[dim];
        double gBestVal = Double.POSITIVE_INFINITY;

        for (int i = 0; i < safeSwarm; i++) {
            for (int d = 0; d < dim; d++) {
                double span = upperBounds[d] - lowerBounds[d];
                pos[i][d] = lowerBounds[d] + rng.nextDouble() * span;
                vel[i][d] = (rng.nextDouble() * 2.0 - 1.0) * 0.1 * span;
                pBest[i][d] = pos[i][d];
            }
            pBestVal[i] = objective.evaluate(pos[i]);
            if (pBestVal[i] < gBestVal) {
                gBestVal = pBestVal[i];
                gBest = Arrays.copyOf(pos[i], dim);
            }
        }

        double initialBest = gBestVal;
        List<Double> trace = new ArrayList<>();
        trace.add(round4(gBestVal));

        double c1 = 1.49445;
        double c2 = 1.49445;

        for (int iter = 1; iter <= safeIters; iter++) {
            // Linearly decaying inertia weight 0.78 -> 0.42 balances exploration vs exploitation
            double inertia = 0.78 - 0.36 * ((double) iter / safeIters);
            for (int i = 0; i < safeSwarm; i++) {
                for (int d = 0; d < dim; d++) {
                    double r1 = rng.nextDouble();
                    double r2 = rng.nextDouble();
                    vel[i][d] = inertia * vel[i][d]
                            + c1 * r1 * (pBest[i][d] - pos[i][d])
                            + c2 * r2 * (gBest[d] - pos[i][d]);
                    vel[i][d] = Math.max(-vMax[d], Math.min(vMax[d], vel[i][d]));

                    pos[i][d] += vel[i][d];
                    if (pos[i][d] < lowerBounds[d]) {
                        pos[i][d] = lowerBounds[d];
                        vel[i][d] *= -0.35;
                    } else if (pos[i][d] > upperBounds[d]) {
                        pos[i][d] = upperBounds[d];
                        vel[i][d] *= -0.35;
                    }
                }
                double val = objective.evaluate(pos[i]);
                if (val < pBestVal[i]) {
                    pBestVal[i] = val;
                    pBest[i] = Arrays.copyOf(pos[i], dim);
                }
                if (val < gBestVal) {
                    gBestVal = val;
                    gBest = Arrays.copyOf(pos[i], dim);
                }
            }
            if (iter % Math.max(1, safeIters / 6) == 0 || iter == safeIters) {
                trace.add(round4(gBestVal));
            }
        }

        return new PsoOutcome(gBest, round4(initialBest), round4(gBestVal), trace, safeIters);
    }

    @Override
    public ParticleSwarmRoastDto optimizeDrumProfilePso(String roastOrigin, int iterations) {
        String safeOrigin = (roastOrigin == null || roastOrigin.isBlank()) ? "Cau Dat Bourbon Washed" : roastOrigin.trim();
        boolean darkFilter = safeOrigin.toLowerCase().contains("espresso") || safeOrigin.toLowerCase().contains("robusta");

        double targetCharge = darkFilter ? 214.0 : 203.5;
        double targetAirflow = darkFilter ? 48.0 : 62.5;
        double targetDev = darkFilter ? 21.5 : 16.8;

        double[] lb = {185.0, 20.0, 12.0};
        double[] ub = {225.0, 90.0, 26.0};
        PsoOutcome out = runPso(lb, ub, 24, iterations > 0 ? iterations : 55, 2026L, x -> {
            double eCharge = Math.pow((x[0] - targetCharge) / 8.0, 2);
            double eAir = Math.pow((x[1] - targetAirflow) / 14.0, 2);
            double eDev = Math.pow((x[2] - targetDev) / 3.0, 2);
            double thermalCoupling = 0.25 * Math.pow((x[0] - 205.0) * 0.05 + (x[1] - 55.0) * 0.02 - 0.15, 2);
            double energyPenalty = 0.04 * (x[0] - 185.0) / 40.0;
            return eCharge + eAir + eDev + thermalCoupling + energyPenalty;
        });

        return ParticleSwarmRoastDto.builder()
                .roastOrigin(safeOrigin)
                .algorithm("Inertia-Weighted Particle Swarm Optimization (PSO)")
                .swarmSize(24)
                .iterationsExecuted(out.iterations())
                .optimalChargeTempC(round2(out.globalBest()[0]))
                .optimalAirflowPct(round2(out.globalBest()[1]))
                .optimalDevelopmentRatioPct(round2(out.globalBest()[2]))
                .initialSwarmPenalty(out.initialBestValue())
                .convergedGlobalBestPenalty(out.convergedBestValue())
                .convergenceTrace(out.trace())
                .build();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MenuCannibalizationRk4Dto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.MenuCannibalizationOdeService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 4th-Order Runge-Kutta (RK4) Lotka-Volterra Competitive & Halo Menu Dynamics Solver.
 *
 * Integrates coupled ODE system:
 *   dx_i / dt = r_i * x_i * (1 - (x_i + sum_{j != i} alpha_{ij} x_j) / K_i)
 * quantifying cannibalization (alpha > 0 between overlapping drinks) and pastry halo synergy (alpha < 0).
 */
@Service
public class MenuCannibalizationOdeServiceImpl implements MenuCannibalizationOdeService {

    private static final double STEP_H = 0.25; // quarter-day RK4 integration step

    private final ProductRepository productRepository;

    public MenuCannibalizationOdeServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record Rk4Outcome(double[] initialCups, double[] equilibriumCups) {}

    public static Rk4Outcome integrateLotkaVolterraRk4(double[] x0, double[] growthRates,
                                                       double[] capacities, double[][] alpha, int days) {
        int n = x0 != null ? x0.length : 0;
        if (n == 0) {
            return new Rk4Outcome(new double[0], new double[0]);
        }
        int steps = Math.max(4, (int) Math.round(days / STEP_H));
        double[] x = Arrays.copyOf(x0, n);

        for (int s = 0; s < steps; s++) {
            double[] k1 = derivatives(x, growthRates, capacities, alpha);
            double[] k2 = derivatives(addScaled(x, k1, 0.5 * STEP_H), growthRates, capacities, alpha);
            double[] k3 = derivatives(addScaled(x, k2, 0.5 * STEP_H), growthRates, capacities, alpha);
            double[] k4 = derivatives(addScaled(x, k3, STEP_H), growthRates, capacities, alpha);

            for (int i = 0; i < n; i++) {
                double dx = (STEP_H / 6.0) * (k1[i] + 2.0 * k2[i] + 2.0 * k3[i] + k4[i]);
                x[i] = Math.max(1.0, Math.min(capacities[i] * 1.8, x[i] + dx));
            }
        }
        return new Rk4Outcome(x0, x);
    }

    private static double[] derivatives(double[] x, double[] r, double[] kCap, double[][] alpha) {
        int n = x.length;
        double[] d = new double[n];
        for (int i = 0; i < n; i++) {
            double interaction = 0.0;
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    interaction += alpha[i][j] * x[j];
                }
            }
            d[i] = r[i] * x[i] * (1.0 - (x[i] + interaction) / Math.max(1.0, kCap[i]));
        }
        return d;
    }

    private static double[] addScaled(double[] base, double[] vec, double factor) {
        double[] out = new double[base.length];
        for (int i = 0; i < base.length; i++) {
            out[i] = Math.max(0.0, base[i] + factor * vec[i]);
        }
        return out;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @Override
    public MenuCannibalizationRk4Dto simulateCannibalizationAndHalo(int horizonDays) {
        int days = Math.max(7, Math.min(90, horizonDays));

        List<Product> products = productRepository.findByIsAvailableTrue();
        List<String> names = new ArrayList<>();
        if (products != null && products.size() >= 4) {
            for (int i = 0; i < 4; i++) {
                names.add(products.get(i).getName());
            }
        } else {
            names = List.of(
                    "Bạc Xỉu Muối Caramel (New Hero)",
                    "Latte Truyền Thống",
                    "Espresso Đen Đá",
                    "Croissant Bơ Pháp (Pastry Halo)");
        }

        String[] roles = {"NEW_HERO_LAUNCH", "DIRECT_SUBSTITUTE", "CORE_ANCHOR", "COMPLEMENT_HALO"};
        double[] x0 = {32.0, 58.0, 64.0, 28.0};
        double[] r = {0.38, 0.22, 0.24, 0.30};
        double[] kCap = {68.0, 65.0, 72.0, 42.0};

        // alpha[i][j] > 0: j cannibalizes i; alpha[i][j] < 0: j boosts/halos i
        double[][] alpha = {
                {0.00,  0.14,  0.04, -0.10},
                {0.28,  0.00,  0.08, -0.05}, // New Hero pulls ~28% from Traditional Latte
                {0.05,  0.06,  0.00, -0.08},
                {-0.32, -0.15, -0.10, 0.00}  // New Hero + Drinks lift Pastry attachment
        };

        Rk4Outcome res = integrateLotkaVolterraRk4(x0, r, kCap, alpha, days);
        double initTotal = Arrays.stream(res.initialCups()).sum();
        double eqTotal = Arrays.stream(res.equilibriumCups()).sum();
        double liftPct = initTotal > 0 ? round2(((eqTotal - initTotal) / initTotal) * 100.0) : 0.0;

        List<MenuCannibalizationRk4Dto.ProductEcosystemCurve> curves = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double init = res.initialCups()[i];
            double eq = round2(res.equilibriumCups()[i]);
            double delta = init > 0 ? round2(((eq - init) / init) * 100.0) : 0.0;
            curves.add(MenuCannibalizationRk4Dto.ProductEcosystemCurve.builder()
                    .productName(names.get(i))
                    .roleTag(roles[i])
                    .initialDailyCups(round2(init))
                    .equilibriumDailyCups(eq)
                    .deltaPercent(delta)
                    .build());
        }

        return MenuCannibalizationRk4Dto.builder()
                .algorithm("4th-Order Runge-Kutta (RK4) Lotka-Volterra Competitive & Halo ODE")
                .horizonDays(days)
                .stepSizeH(STEP_H)
                .netPortfolioLiftPercent(liftPct)
                .ecosystems(curves)
                .build();
    }
}

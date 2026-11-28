package com.utecoffe.service.impl;

import com.utecoffe.dto.response.LinUcbDaypartSlateDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.ContextualLinUcbPairingService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * LinUCB (Disjoint Linear Upper Confidence Bound) Contextual Bandit with Exact Gauss-Jordan Inversion.
 *
 * For each beverage arm a with ridge design matrix A_a = lambda*I + sum x_t x_t^T and response vector b_a:
 *   theta_a = A_a^{-1} b_a
 *   UCB(x, a) = theta_a^T x + alpha * sqrt( x^T A_a^{-1} x )
 * trading off contextual reward exploitation against ellipsoid uncertainty exploration.
 */
@Service
public class ContextualLinUcbPairingServiceImpl implements ContextualLinUcbPairingService {

    private final ProductRepository productRepository;

    public ContextualLinUcbPairingServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record LinUcbEvaluation(double expectedReward, double ucbWidth, double totalScore) {}

    public static double[][] invertMatrix(double[][] mat) {
        int n = mat.length;
        double[][] aug = new double[n][2 * n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(mat[i], 0, aug[i], 0, n);
            aug[i][n + i] = 1.0;
        }
        for (int col = 0; col < n; col++) {
            int pivot = col;
            for (int r = col + 1; r < n; r++) {
                if (Math.abs(aug[r][col]) > Math.abs(aug[pivot][col])) {
                    pivot = r;
                }
            }
            double[] tmp = aug[col];
            aug[col] = aug[pivot];
            aug[pivot] = tmp;

            double diag = Math.abs(aug[col][col]) > 1e-12 ? aug[col][col] : 1e-12;
            for (int c = 0; c < 2 * n; c++) aug[col][c] /= diag;

            for (int r = 0; r < n; r++) {
                if (r == col) continue;
                double factor = aug[r][col];
                for (int c = 0; c < 2 * n; c++) {
                    aug[r][c] -= factor * aug[col][c];
                }
            }
        }
        double[][] inv = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(aug[i], n, inv[i], 0, n);
        }
        return inv;
    }

    public static LinUcbEvaluation scoreLinUcbArm(
            double[][] designFeatures,
            double[] rewards,
            double[] contextX,
            double lambda,
            double alpha) {
        int d = contextX.length;
        double[][] A = new double[d][d];
        double[] b = new double[d];
        for (int i = 0; i < d; i++) A[i][i] = Math.max(1e-4, lambda);

        if (designFeatures != null && rewards != null) {
            int rows = Math.min(designFeatures.length, rewards.length);
            for (int r = 0; r < rows; r++) {
                double[] x = designFeatures[r];
                double y = rewards[r];
                for (int i = 0; i < d; i++) {
                    b[i] += y * x[i];
                    for (int j = 0; j < d; j++) {
                        A[i][j] += x[i] * x[j];
                    }
                }
            }
        }

        double[][] aInv = invertMatrix(A);
        double[] theta = new double[d];
        for (int i = 0; i < d; i++) {
            for (int j = 0; j < d; j++) theta[i] += aInv[i][j] * b[j];
        }

        double exploit = 0.0;
        double quadForm = 0.0;
        for (int i = 0; i < d; i++) {
            exploit += theta[i] * contextX[i];
            double ax = 0.0;
            for (int j = 0; j < d; j++) ax += aInv[i][j] * contextX[j];
            quadForm += contextX[i] * ax;
        }
        double width = alpha * Math.sqrt(Math.max(0.0, quadForm));
        return new LinUcbEvaluation(exploit, width, exploit + width);
    }

    @Override
    public LinUcbDaypartSlateDto recommendContextualLinUcb(int hourOfDay, boolean rainyWeather, double alpha) {
        int safeHour = Math.max(0, Math.min(23, hourOfDay));
        double safeAlpha = Math.max(0.05, Math.min(2.5, alpha > 0 ? alpha : 0.45));
        double ridgeLambda = 1.0;

        // Context vector x in R^3: [IsMorningRush, WarmComfortWeatherBias, EveningTreatBias]
        double isMorning = (safeHour >= 6 && safeHour <= 11) ? 1.0 : 0.15;
        double isWarmComfort = rainyWeather ? 1.0 : 0.25;
        double isAfternoonEvening = (safeHour >= 14) ? 1.0 : 0.20;
        double[] ctx = {isMorning, isWarmComfort, isAfternoonEvening};

        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        if (products == null || products.isEmpty()) {
            products = List.of(
                    Product.builder().id(1L).name("Cà Phê Muối Hoàng Gia").basePrice(BigDecimal.valueOf(55_000)).isFeatured(true).build(),
                    Product.builder().id(2L).name("Cold Brew Cam Vàng").basePrice(BigDecimal.valueOf(59_000)).isFeatured(true).build(),
                    Product.builder().id(3L).name("Matcha Ceremonial Nóng").basePrice(BigDecimal.valueOf(65_000)).isFeatured(false).build(),
                    Product.builder().id(4L).name("Croissant Bơ Pháp Nướng Nóng").basePrice(BigDecimal.valueOf(45_000)).isFeatured(false).build()
            );
        }
        if (products.size() > 8) products = products.subList(0, 8);

        double[][] histX = {
                {1.0, 0.2, 0.2},
                {0.2, 1.0, 0.8},
                {0.8, 0.9, 0.3},
                {0.1, 0.3, 1.0}
        };

        List<LinUcbDaypartSlateDto.LinUcbArmScore> arms = new ArrayList<>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            String nm = p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";
            double morningAffinity = nm.contains("cà phê") || nm.contains("espresso") ? 0.92 : 0.48;
            double cozyAffinity = nm.contains("nóng") || nm.contains("latte") || nm.contains("matcha") ? 0.90 : 0.55;
            double sweetAffinity = nm.contains("bánh") || nm.contains("croissant") || nm.contains("cold brew") ? 0.88 : 0.60;
            double[] histY = {
                    morningAffinity,
                    cozyAffinity,
                    0.5 * (morningAffinity + cozyAffinity),
                    sweetAffinity + (Boolean.TRUE.equals(p.getIsFeatured()) ? 0.08 : 0.0)
            };

            LinUcbEvaluation ev = scoreLinUcbArm(histX, histY, ctx, ridgeLambda, safeAlpha);
            String badge = ev.ucbWidth() >= 0.35
                    ? "HIGH_UNCERTAINTY_EXPLORE (Khám phá ngữ cảnh mới)"
                    : "EXPLOIT_CONFIDENT_WINNER (Chủ lực chuyển đổi cao)";
            arms.add(LinUcbDaypartSlateDto.LinUcbArmScore.builder()
                    .productId(p.getId())
                    .productName(p.getName())
                    .expectedContextReward(Math.round(ev.expectedReward() * 10000.0) / 10000.0)
                    .confidenceBonusWidth(Math.round(ev.ucbWidth() * 10000.0) / 10000.0)
                    .ucbTotalScore(Math.round(ev.totalScore() * 10000.0) / 10000.0)
                    .actionBadge(badge)
                    .build());
        }

        arms.sort(Comparator.comparingDouble(LinUcbDaypartSlateDto.LinUcbArmScore::getUcbTotalScore).reversed());
        for (int i = 0; i < arms.size(); i++) arms.get(i).setRank(i + 1);

        String ctxDesc = String.format("Hour=%02d:00 | Weather=%s", safeHour, rainyWeather ? "Mưa mát (Ưa đồ ấm)" : "Nắng ráo");
        return LinUcbDaypartSlateDto.builder()
                .algorithm("LinUCB Disjoint Ridge Contextual Bandit (Exact Gauss-Jordan Inverse)")
                .activeContextLabel(ctxDesc)
                .explorationAlpha(safeAlpha)
                .ridgeLambda(ridgeLambda)
                .rankedArms(arms)
                .build();
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SmartComboBundleDto;
import com.utecoffe.dto.response.SmartComboBundleDto.CuratedBundleItemDto;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Recipe;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.RecipeRepository;
import com.utecoffe.service.SmartComboBundleService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Multi-Objective Pareto Skyline + TOPSIS Bundle & Combo Synthesizer:
 *  1. Generates candidate cross-category (Specialty Beverage x Artisan Pastry) bundles
 *     with dynamically calibrated bundle discounts (8% - 15%) respecting a minimum 55% gross margin floor.
 *  2. Evaluates 3 maximization objectives per candidate x = (f1: Sensory Harmony, f2: Net Margin VND, f3: Customer Savings Appeal).
 *  3. Extracts the exact Rank-1 Pareto Non-Dominated Skyline Frontier:
 *        A dominates B iff f_k(A) >= f_k(B) for all k in {1,2,3} and strictly > for at least one k.
 *  4. Ranks Skyline combos via TOPSIS Closeness Coefficient C_i* = D_i^- / (D_i^+ + D_i^-)
 *     using vector-normalized weighted Euclidean distance to Ideal (A^+) and Anti-Ideal (A^-) anchors.
 */
@Service
public class SmartComboBundleServiceImpl implements SmartComboBundleService {

    private final ProductRepository productRepository;
    private final RecipeRepository recipeRepository;

    public SmartComboBundleServiceImpl(ProductRepository productRepository,
                                       RecipeRepository recipeRepository) {
        this.productRepository = productRepository;
        this.recipeRepository = recipeRepository;
    }

    @Override
    public SmartComboBundleDto synthesizeParetoCombos(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 15));
        List<Product> available = productRepository.findByIsAvailableTrue();
        if (available == null || available.size() < 2) {
            return SmartComboBundleDto.builder()
                    .totalCandidatePairsEvaluated(0)
                    .paretoSkylineBundlesCount(0)
                    .algorithm("3D Pareto Non-Dominated Skyline Operator + TOPSIS Ideal-Point Ranking")
                    .recommendedBundles(Collections.emptyList())
                    .build();
        }

        List<Product> beverages = new ArrayList<>();
        List<Product> pastries = new ArrayList<>();
        for (Product p : available) {
            String catSlug = (p.getCategory() != null && p.getCategory().getSlug() != null)
                    ? p.getCategory().getSlug().toLowerCase() : "";
            String pName = p.getName() != null ? p.getName().toLowerCase() : "";
            if (catSlug.contains("banh") || pName.contains("croissant") || pName.contains("tart")
                    || pName.contains("cheesecake") || pName.contains("mousse") || pName.contains("danish") || pName.contains("canele")) {
                pastries.add(p);
            } else {
                beverages.add(p);
            }
        }

        // Fallback split if catalog has only one category
        if (pastries.isEmpty() || beverages.isEmpty()) {
            int half = available.size() / 2;
            beverages = available.subList(0, Math.max(1, half));
            pastries = available.subList(Math.max(1, half), available.size());
        }

        List<CandidateCombo> candidates = new ArrayList<>();
        int seq = 1;
        for (Product bev : beverages) {
            BigDecimal bevPrice = bev.getBasePrice() != null ? bev.getBasePrice() : BigDecimal.valueOf(55_000);
            BigDecimal bevCogs = estimateCogs(bev, bevPrice, 0.25);

            for (Product pas : pastries) {
                if (Objects.equals(bev.getId(), pas.getId())) continue;
                BigDecimal pasPrice = pas.getBasePrice() != null ? pas.getBasePrice() : BigDecimal.valueOf(45_000);
                BigDecimal pasCogs = estimateCogs(pas, pasPrice, 0.33);

                BigDecimal combinedListPrice = bevPrice.add(pasPrice);
                BigDecimal totalCogs = bevCogs.add(pasCogs);

                double harmony = scoreSensoryHarmony(bev, pas);
                double discountRate = harmony >= 0.92 ? 0.12 : 0.10;
                BigDecimal rawBundlePrice = combinedListPrice.multiply(BigDecimal.valueOf(1.0 - discountRate))
                        .divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(1000));

                // Enforce minimum 55% gross margin floor: bundlePrice >= totalCogs / 0.45
                BigDecimal minFloorPrice = totalCogs.divide(BigDecimal.valueOf(0.45), 0, RoundingMode.CEILING)
                        .divide(BigDecimal.valueOf(1000), 0, RoundingMode.CEILING)
                        .multiply(BigDecimal.valueOf(1000));
                BigDecimal finalBundlePrice = rawBundlePrice.max(minFloorPrice).min(combinedListPrice);
                BigDecimal savings = combinedListPrice.subtract(finalBundlePrice).max(BigDecimal.ZERO);
                BigDecimal netMargin = finalBundlePrice.subtract(totalCogs).max(BigDecimal.ZERO);

                double marginPct = finalBundlePrice.signum() > 0
                        ? round2(netMargin.doubleValue() * 100.0 / finalBundlePrice.doubleValue())
                        : 0.0;
                double customerAppeal = round3((savings.doubleValue() / Math.max(1.0, combinedListPrice.doubleValue())) * 5.0 + (harmony * 0.4));

                candidates.add(new CandidateCombo(
                        String.format("COMBO-UTE-%02d", seq++),
                        bev,
                        pas,
                        combinedListPrice,
                        finalBundlePrice,
                        savings,
                        netMargin,
                        marginPct,
                        new double[]{harmony, netMargin.doubleValue(), customerAppeal}
                ));
            }
        }

        // Compute Pareto Skyline flags
        double[][] objMatrix = new double[candidates.size()][3];
        for (int i = 0; i < candidates.size(); i++) objMatrix[i] = candidates.get(i).objectives;

        boolean[] isSkyline = computeParetoSkylineFlags(objMatrix);
        double[] topsisScores = computeTopsisScores(objMatrix, new double[]{0.40, 0.35, 0.25});

        int skylineCount = 0;
        List<CuratedBundleItemDto> allDtos = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            if (isSkyline[i]) skylineCount++;
            CandidateCombo c = candidates.get(i);
            allDtos.add(CuratedBundleItemDto.builder()
                    .bundleCode(c.code)
                    .bundleTitle("Set Thưởng Thức " + c.bev.getName() + " & " + c.pas.getName())
                    .beverageProductId(c.bev.getId())
                    .beverageName(c.bev.getName())
                    .pastryProductId(c.pas.getId())
                    .pastryName(c.pas.getName())
                    .originalCombinedPriceVnd(c.combinedPrice)
                    .bundleSpecialPriceVnd(c.bundlePrice)
                    .customerSavingsVnd(c.savings)
                    .storeNetContributionMarginVnd(c.netMargin)
                    .grossMarginPercent(c.marginPct)
                    .sensoryHarmonyObjective(round3(c.objectives[0]))
                    .customerValueObjective(round3(c.objectives[2]))
                    .topsisClosenessScore(round3(topsisScores[i]))
                    .paretoNonDominated(isSkyline[i])
                    .merchandisingPitch("Tối ưu đa mục tiêu Pareto-TOPSIS: Tiết kiệm ngay " + c.savings.toPlainString() + "₫, bảo toàn biên lợi nhuận " + c.marginPct + "%.")
                    .build());
        }

        // Prioritize Pareto Non-Dominated Skyline items first, then sort by TOPSIS closeness descending
        allDtos.sort(Comparator
                .comparing(CuratedBundleItemDto::isParetoNonDominated).reversed()
                .thenComparing(Comparator.comparingDouble(CuratedBundleItemDto::getTopsisClosenessScore).reversed()));

        return SmartComboBundleDto.builder()
                .totalCandidatePairsEvaluated(candidates.size())
                .paretoSkylineBundlesCount(skylineCount)
                .algorithm("3D Multi-Objective Pareto Skyline Operator + Weighted TOPSIS Ideal-Solution Ranking")
                .recommendedBundles(allDtos.stream().limit(safeLimit).collect(Collectors.toList()))
                .build();
    }

    /**
     * Returns boolean[N] where flag[i] == true iff point i is NOT Pareto-dominated by any point j != i
     * (all objectives maximized).
     */
    public static boolean[] computeParetoSkylineFlags(double[][] points) {
        int n = points.length;
        boolean[] nonDominated = new boolean[n];
        Arrays.fill(nonDominated, true);
        if (n == 0) return nonDominated;
        int dims = points[0].length;

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                boolean jAtLeastAsGoodAll = true;
                boolean jStrictlyBetterOne = false;
                for (int k = 0; k < dims; k++) {
                    if (points[j][k] + 1e-9 < points[i][k]) {
                        jAtLeastAsGoodAll = false;
                        break;
                    }
                    if (points[j][k] > points[i][k] + 1e-9) {
                        jStrictlyBetterOne = true;
                    }
                }
                if (jAtLeastAsGoodAll && jStrictlyBetterOne) {
                    nonDominated[i] = false;
                    break;
                }
            }
        }
        return nonDominated;
    }

    /**
     * Multi-Criteria TOPSIS closeness coefficient in [0, 1] for benefit criteria.
     */
    public static double[] computeTopsisScores(double[][] matrix, double[] weights) {
        int n = matrix.length;
        if (n == 0) return new double[0];
        int m = matrix[0].length;
        double[] scores = new double[n];
        if (n == 1) {
            scores[0] = 1.0;
            return scores;
        }

        double[] colNorm = new double[m];
        for (int k = 0; k < m; k++) {
            double sq = 0.0;
            for (int i = 0; i < n; i++) sq += matrix[i][k] * matrix[i][k];
            colNorm[k] = Math.max(1e-9, Math.sqrt(sq));
        }

        double[][] weighted = new double[n][m];
        double[] idealBest = new double[m];
        double[] idealWorst = new double[m];
        Arrays.fill(idealBest, Double.NEGATIVE_INFINITY);
        Arrays.fill(idealWorst, Double.POSITIVE_INFINITY);

        for (int i = 0; i < n; i++) {
            for (int k = 0; k < m; k++) {
                double v = (matrix[i][k] / colNorm[k]) * weights[k];
                weighted[i][k] = v;
                if (v > idealBest[k]) idealBest[k] = v;
                if (v < idealWorst[k]) idealWorst[k] = v;
            }
        }

        for (int i = 0; i < n; i++) {
            double dPlusSq = 0.0, dMinusSq = 0.0;
            for (int k = 0; k < m; k++) {
                double dp = weighted[i][k] - idealBest[k];
                double dm = weighted[i][k] - idealWorst[k];
                dPlusSq += dp * dp;
                dMinusSq += dm * dm;
            }
            double dPlus = Math.sqrt(dPlusSq);
            double dMinus = Math.sqrt(dMinusSq);
            scores[i] = (dPlus + dMinus) > 1e-12 ? (dMinus / (dPlus + dMinus)) : 0.5;
        }
        return scores;
    }

    private BigDecimal estimateCogs(Product p, BigDecimal price, double fallbackRatio) {
        if (recipeRepository != null && p.getId() != null) {
            List<Recipe> recipes = recipeRepository.findByProductId(p.getId());
            if (recipes != null && !recipes.isEmpty()) {
                BigDecimal sum = BigDecimal.ZERO;
                for (Recipe r : recipes) {
                    if (r != null && r.getIngredient() != null && r.getIngredient().getCurrentCostPrice() != null && r.getQuantityRequired() != null) {
                        sum = sum.add(r.getQuantityRequired().multiply(r.getIngredient().getCurrentCostPrice()));
                    }
                }
                if (sum.signum() > 0 && sum.compareTo(price) < 0) {
                    return sum.setScale(0, RoundingMode.HALF_UP);
                }
            }
        }
        return price.multiply(BigDecimal.valueOf(fallbackRatio)).setScale(0, RoundingMode.HALF_UP);
    }

    private static double scoreSensoryHarmony(Product bev, Product pas) {
        String bn = (bev.getName() != null ? bev.getName() : "").toLowerCase();
        String pn = (pas.getName() != null ? pas.getName() : "").toLowerCase();
        if ((bn.contains("pour over") || bn.contains("geisha") || bn.contains("cam")) && (pn.contains("croissant") || pn.contains("tart") || pn.contains("danish"))) {
            return 0.96;
        }
        if ((bn.contains("espresso") || bn.contains("muối") || bn.contains("latte")) && (pn.contains("cheesecake") || pn.contains("chocolat") || pn.contains("canele"))) {
            return 0.94;
        }
        if (bn.contains("trà") && (pn.contains("mousse") || pn.contains("tart"))) {
            return 0.93;
        }
        return 0.85;
    }

    private record CandidateCombo(
            String code,
            Product bev,
            Product pas,
            BigDecimal combinedPrice,
            BigDecimal bundlePrice,
            BigDecimal savings,
            BigDecimal netMargin,
            double marginPct,
            double[] objectives) {}

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CoffeeBlendFormulaDto;
import com.utecoffe.dto.response.CoffeeBlendFormulaDto.OriginComponentDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.service.CoffeeBlendOptimizationService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Specialty Coffee Blend Optimizer via Nesterov Accelerated Projected Gradient Descent (FISTA)
 * on the Probability Simplex Delta^n = { w in R^n : sum(w_i) = 1, w_i >= 0 }.
 *
 * Minimizes convex quadratic sensory + caffeine + cost objective:
 *   J(w) = || S^T w - t ||_2^2 + lambda_caff * ((c^T w - c_target) / 80)^2 + lambda_cost * (p^T w / p_ref)
 * using exact O(n log n) Duchi-Shalev-Shwartz-Singer-Chandra Euclidean Simplex Projection at each step.
 */
@Service
public class CoffeeBlendOptimizationServiceImpl implements CoffeeBlendOptimizationService {

    private static final double DOUBLE_SHOT_GRAMS = 18.0;
    private static final double LAMBDA_CAFFEINE = 0.65;
    private static final double LAMBDA_COST = 0.08;
    private static final int MAX_FISTA_ITERS = 250;
    private static final double CONVERGENCE_TOL = 1e-7;

    private final IngredientRepository ingredientRepository;
    private final StoreInventoryRepository storeInventoryRepository;

    public CoffeeBlendOptimizationServiceImpl(IngredientRepository ingredientRepository,
                                              StoreInventoryRepository storeInventoryRepository) {
        this.ingredientRepository = ingredientRepository;
        this.storeInventoryRepository = storeInventoryRepository;
    }

    public record BeanLotSpec(
            String code,
            String name,
            String terroir,
            double[] sensory5D,      // [acidity, body, sweetness, bitterness, aroma] in 1.0..5.0
            double scaScore,
            double caffeineMgPerGram, // Arabica ~11-13 mg/g, Fine Robusta ~21-23 mg/g
            double costPerKgVnd) {}

    private static final List<BeanLotSpec> CANONICAL_LOTS = List.of(
            new BeanLotSpec("LOT-GEISHA-CD", "Arabica Geisha Đỉnh Cầu Đất Washed", "Đỉnh Cầu Đất 1.700m, Lâm Đồng",
                    new double[]{4.9, 2.4, 4.7, 1.1, 5.0}, 91.0, 11.2, 1_150_000),
            new BeanLotSpec("LOT-TYPICA-CD", "Arabica Typica Di Sản Cầu Đất Honey", "Cầu Đất 1.650m, Đà Lạt",
                    new double[]{4.5, 3.0, 4.4, 1.7, 4.8}, 88.5, 11.8, 620_000),
            new BeanLotSpec("LOT-BOURBON-DL", "Yellow Bourbon Đà Lạt Natural", "Trạm Hành 1.550m, Lâm Đồng",
                    new double[]{3.6, 3.8, 4.6, 2.2, 4.5}, 86.5, 12.4, 480_000),
            new BeanLotSpec("LOT-CATIMOR-QT", "Arabica Catimor Khe Sanh Full-City", "Hướng Hóa, Quảng Trị",
                    new double[]{3.0, 4.1, 3.6, 3.4, 3.9}, 84.5, 13.0, 340_000),
            new BeanLotSpec("LOT-FINEROB-BMT", "Fine Robusta Buôn Ma Thuột Anaerobic", "Ea Kao, Đắk Lắk",
                    new double[]{1.6, 4.9, 3.3, 4.7, 4.1}, 84.0, 22.0, 260_000)
    );

    @Override
    public CoffeeBlendFormulaDto optimizeSpecialtyBlend(
            double targetAcidity,
            double targetBody,
            double targetSweetness,
            double targetBitterness,
            double targetAroma,
            double targetCaffeineMg,
            Long storeId) {

        double[] target = new double[]{
                clamp(targetAcidity, 1.0, 5.0),
                clamp(targetBody, 1.0, 5.0),
                clamp(targetSweetness, 1.0, 5.0),
                clamp(targetBitterness, 1.0, 5.0),
                clamp(targetAroma, 1.0, 5.0)
        };
        double safeTargetCaffMg = clamp(targetCaffeineMg, 160.0, 400.0);

        // Enrich lot cost dynamically if live roasted bean ingredients exist in DB
        List<BeanLotSpec> lots = resolveActiveLots(storeId);
        int n = lots.size();

        // Estimate Lipschitz smoothness constant L of gradient nabla J(w)
        double maxNormSq = 0.0;
        double refCost = 600_000.0;
        for (BeanLotSpec lot : lots) {
            double rowNormSq = 0.0;
            for (double s : lot.sensory5D) rowNormSq += s * s;
            double caffPerShot = lot.caffeineMgPerGram * DOUBLE_SHOT_GRAMS;
            rowNormSq += LAMBDA_CAFFEINE * Math.pow(caffPerShot / 80.0, 2);
            maxNormSq += rowNormSq;
        }
        double stepSize = 1.0 / Math.max(10.0, 2.0 * maxNormSq);

        // FISTA (Fast Iterative Shrinkage-Thresholding / Nesterov Accelerated Simplex Projection)
        double[] w = new double[n];
        Arrays.fill(w, 1.0 / n);
        double[] y = Arrays.copyOf(w, n);
        double tMomentum = 1.0;
        int convergedIter = MAX_FISTA_ITERS;

        for (int iter = 1; iter <= MAX_FISTA_ITERS; iter++) {
            double[] grad = computeGradient(y, lots, target, safeTargetCaffMg, refCost);
            double[] unprojected = new double[n];
            for (int i = 0; i < n; i++) {
                unprojected[i] = y[i] - stepSize * grad[i];
            }
            double[] wNext = projectOntoProbabilitySimplex(unprojected);

            double diffNorm = 0.0;
            for (int i = 0; i < n; i++) {
                double d = wNext[i] - w[i];
                diffNorm += d * d;
            }

            double tNext = 0.5 * (1.0 + Math.sqrt(1.0 + 4.0 * tMomentum * tMomentum));
            double beta = (tMomentum - 1.0) / tNext;
            for (int i = 0; i < n; i++) {
                y[i] = wNext[i] + beta * (wNext[i] - w[i]);
            }
            w = wNext;
            tMomentum = tNext;

            if (Math.sqrt(diffNorm) < CONVERGENCE_TOL) {
                convergedIter = iter;
                break;
            }
        }

        // Clean tiny numerical dust (< 1.5%) and re-normalize onto simplex
        double cleanSum = 0.0;
        for (int i = 0; i < n; i++) {
            if (w[i] < 0.015) w[i] = 0.0;
            cleanSum += w[i];
        }
        if (cleanSum > 0) {
            for (int i = 0; i < n; i++) w[i] /= cleanSum;
        } else {
            w[0] = 1.0;
        }

        double[] achieved = new double[5];
        double achievedCaffMg = 0.0;
        double compositeSca = 0.0;
        double costPerKg = 0.0;
        List<OriginComponentDto> components = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            if (w[i] <= 1e-4) continue;
            BeanLotSpec lot = lots.get(i);
            for (int k = 0; k < 5; k++) {
                achieved[k] += w[i] * lot.sensory5D[k];
            }
            achievedCaffMg += w[i] * (lot.caffeineMgPerGram * DOUBLE_SHOT_GRAMS);
            compositeSca += w[i] * lot.scaScore;
            costPerKg += w[i] * lot.costPerKgVnd;

            components.add(OriginComponentDto.builder()
                    .originCode(lot.code)
                    .beanName(lot.name)
                    .regionTerroir(lot.terroir)
                    .weightRatioPercent(round2(w[i] * 100.0))
                    .gramsPer18gDoubleShot(round2(w[i] * DOUBLE_SHOT_GRAMS))
                    .gramsPer1KgRoastBatch(round1(w[i] * 1000.0))
                    .scaScore(lot.scaScore)
                    .caffeineMgPerGram(lot.caffeineMgPerGram)
                    .costPerKgVnd(BigDecimal.valueOf(lot.costPerKgVnd).setScale(0, RoundingMode.HALF_UP))
                    .build());
        }
        components.sort(Comparator.comparingDouble(OriginComponentDto::getWeightRatioPercent).reversed());

        double mse = 0.0, dot = 0.0, nt = 0.0, na = 0.0;
        for (int k = 0; k < 5; k++) {
            double err = achieved[k] - target[k];
            mse += err * err;
            dot += target[k] * achieved[k];
            nt += target[k] * target[k];
            na += achieved[k] * achieved[k];
        }
        double rmse = round3(Math.sqrt(mse / 5.0));
        double cosMatchPct = (nt > 0 && na > 0) ? round2((dot / (Math.sqrt(nt) * Math.sqrt(na))) * 100.0) : 100.0;

        BigDecimal kgCostVnd = BigDecimal.valueOf(costPerKg).setScale(0, RoundingMode.HALF_UP);
        BigDecimal shotCostVnd = BigDecimal.valueOf(costPerKg * (DOUBLE_SHOT_GRAMS / 1000.0)).setScale(0, RoundingMode.HALF_UP);

        String profileTitle = achieved[0] >= 4.2 ? "Grand Cru Floral Filter / Light Espresso Blend"
                : (achieved[1] >= 4.2 ? "Velvet Crema Bold Signature Blend" : "Balanced Artisan House Blend");
        int tempC = achieved[0] >= 4.2 ? 93 : (achieved[1] >= 4.2 ? 90 : 92);
        String brewRecipe = String.format("Dose %.1fg | Nhiệt độ nước %d°C | Tỷ lệ 1:2.0 (%.0fg yield) | Chiết xuất 28-31 giây",
                DOUBLE_SHOT_GRAMS, tempC, DOUBLE_SHOT_GRAMS * 2.0);

        return CoffeeBlendFormulaDto.builder()
                .blendProfileName(profileTitle)
                .targetSensoryVector(toSensoryMap(target))
                .achievedSensoryVector(toSensoryMap(achieved))
                .sensoryCosineMatchPercent(cosMatchPct)
                .sensoryRmseError(rmse)
                .targetCaffeineMgPerCup(round1(safeTargetCaffMg))
                .achievedCaffeineMgPerCup(round1(achievedCaffMg))
                .compositeScaCuppingScore(round2(compositeSca))
                .greenBeanCostPerKgVnd(kgCostVnd)
                .doubleShot18gCostVnd(shotCostVnd)
                .fistaIterationsConverged(convergedIter)
                .recommendedExtractionRecipe(brewRecipe)
                .algorithm("FISTA Nesterov Accelerated Projected Gradient Descent + Duchi O(n log n) Euclidean Simplex Projection")
                .components(components)
                .build();
    }

    /**
     * Exact Euclidean projection onto the probability simplex Delta^n = { w >= 0, sum(w) = 1 }
     * in O(n log n) time (Duchi et al., ICML 2008).
     */
    public static double[] projectOntoProbabilitySimplex(double[] v) {
        int n = v.length;
        Double[] sortedDesc = new Double[n];
        for (int i = 0; i < n; i++) sortedDesc[i] = v[i];
        Arrays.sort(sortedDesc, Comparator.reverseOrder());

        double cssv = 0.0;
        int rho = -1;
        for (int j = 0; j < n; j++) {
            cssv += sortedDesc[j];
            double t = (cssv - 1.0) / (j + 1);
            if (sortedDesc[j] - t > 0) {
                rho = j;
            }
        }
        double sumUpToRho = 0.0;
        for (int j = 0; j <= rho; j++) sumUpToRho += sortedDesc[j];
        double theta = (sumUpToRho - 1.0) / (rho + 1.0);

        double[] w = new double[n];
        for (int i = 0; i < n; i++) {
            w[i] = Math.max(0.0, v[i] - theta);
        }
        return w;
    }

    private static double[] computeGradient(
            double[] w, List<BeanLotSpec> lots, double[] target, double targetCaffMg, double refCost) {
        int n = lots.size();
        double[] currentSensory = new double[5];
        double currentCaff = 0.0;
        for (int i = 0; i < n; i++) {
            BeanLotSpec lot = lots.get(i);
            for (int k = 0; k < 5; k++) currentSensory[k] += w[i] * lot.sensory5D[k];
            currentCaff += w[i] * (lot.caffeineMgPerGram * DOUBLE_SHOT_GRAMS);
        }

        double[] grad = new double[n];
        double caffDiffScaled = (currentCaff - targetCaffMg) / 80.0;
        for (int i = 0; i < n; i++) {
            BeanLotSpec lot = lots.get(i);
            double g = 0.0;
            for (int k = 0; k < 5; k++) {
                g += 2.0 * (currentSensory[k] - target[k]) * lot.sensory5D[k];
            }
            double lotCaff = lot.caffeineMgPerGram * DOUBLE_SHOT_GRAMS;
            g += 2.0 * LAMBDA_CAFFEINE * caffDiffScaled * (lotCaff / 80.0);
            g += LAMBDA_COST * (lot.costPerKgVnd / refCost);
            grad[i] = g;
        }
        return grad;
    }

    private List<BeanLotSpec> resolveActiveLots(Long storeId) {
        List<Ingredient> ingredients = ingredientRepository != null ? ingredientRepository.findAll() : Collections.emptyList();
        Double dbArabicaPerKg = null;
        if (ingredients != null) {
            for (Ingredient ing : ingredients) {
                if (ing != null && ing.getName() != null && ing.getCurrentCostPrice() != null) {
                    String low = ing.getName().toLowerCase();
                    if (low.contains("arabica") && "gram".equalsIgnoreCase(ing.getUnit())) {
                        double cand = ing.getCurrentCostPrice().doubleValue() * 1000.0;
                        if (cand >= 150_000 && cand <= 2_500_000) {
                            dbArabicaPerKg = cand;
                            break;
                        }
                    }
                }
            }
        }
        if (dbArabicaPerKg == null && storeId != null && storeInventoryRepository != null) {
            List<StoreInventory> invs = storeInventoryRepository.findByStoreId(storeId);
            if (invs != null && invs.isEmpty()) {
                return CANONICAL_LOTS;
            }
        }
        if (dbArabicaPerKg == null) {
            return CANONICAL_LOTS;
        }
        double scale = dbArabicaPerKg / 620_000.0;
        List<BeanLotSpec> scaled = new ArrayList<>();
        for (BeanLotSpec b : CANONICAL_LOTS) {
            scaled.add(new BeanLotSpec(b.code, b.name, b.terroir, b.sensory5D, b.scaScore, b.caffeineMgPerGram,
                    Math.round(b.costPerKgVnd * scale)));
        }
        return scaled;
    }

    private static Map<String, Double> toSensoryMap(double[] v) {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("acidity", round2(v[0]));
        m.put("body", round2(v[1]));
        m.put("sweetness", round2(v[2]));
        m.put("bitterness", round2(v[3]));
        m.put("aroma", round2(v[4]));
        return m;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private static double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}

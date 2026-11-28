package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ColdBrewSteepPlanDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.ColdBrewSteepDiffusionService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Nernst-Brunner Cold Brew Extraction Diffusion Kinetics + Exact Golden-Section Utility Optimizer.
 *
 * Models soluble aroma/sugar release Y(t) = Y_max * (1 - exp(-k_s(T) * t)) against slower
 * astringent tannin emergence B(t) = B_max * (1 - exp(-k_b(T) * t))^1.6, solving the unimodal
 * sensory utility function U(t) via Golden-Section Search phi = (sqrt(5) - 1) / 2 over [6h, 24h].
 */
@Service
public class ColdBrewSteepDiffusionServiceImpl implements ColdBrewSteepDiffusionService {

    private static final double GOLDEN_INV = (Math.sqrt(5.0) - 1.0) / 2.0; // ~0.6180339887
    private final ProductRepository productRepository;

    public ColdBrewSteepDiffusionServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public static double evaluateSensoryUtility(double steepHours, double tempCelsius) {
        double tempScale = 1.0 + 0.045 * (tempCelsius - 4.0);
        double kSweet = 0.115 * Math.max(0.5, tempScale);
        double kBitter = 0.055 * Math.max(0.5, tempScale);
        double yieldPct = 23.5 * (1.0 - Math.exp(-kSweet * steepHours));
        double tannin = 14.0 * Math.pow(1.0 - Math.exp(-kBitter * steepHours), 1.65);
        // Sweet spot balance peaks around 19%-21.5% extraction yield (~14-16h at 5C) before astringency dominates
        double overExtractPenalty = Math.max(0.0, yieldPct - 21.8) * 1.8;
        return (yieldPct * 4.6) - (tannin * 4.8) - overExtractPenalty;
    }

    public static double[] optimizeGoldenSectionSteepTime(double aMinHours, double bMaxHours, double tempCelsius, double tol) {
        double a = aMinHours;
        double b = bMaxHours;
        double c = b - GOLDEN_INV * (b - a);
        double d = a + GOLDEN_INV * (b - a);
        double fc = evaluateSensoryUtility(c, tempCelsius);
        double fd = evaluateSensoryUtility(d, tempCelsius);

        while ((b - a) > tol) {
            if (fc > fd) {
                b = d;
                d = c;
                fd = fc;
                c = b - GOLDEN_INV * (b - a);
                fc = evaluateSensoryUtility(c, tempCelsius);
            } else {
                a = c;
                c = d;
                fc = fd;
                d = a + GOLDEN_INV * (b - a);
                fd = evaluateSensoryUtility(d, tempCelsius);
            }
        }
        double tOpt = (a + b) / 2.0;
        return new double[]{tOpt, evaluateSensoryUtility(tOpt, tempCelsius)};
    }

    @Override
    public ColdBrewSteepPlanDto optimizeColdBrewSteep(String beanProfile, double steepTempCelsius) {
        String bean = (beanProfile != null && !beanProfile.isBlank()) ? beanProfile.trim() : null;
        if (bean == null && productRepository != null) {
            bean = productRepository.findByIsAvailableTrue().stream()
                    .map(Product::getName)
                    .filter(Objects::nonNull)
                    .filter(n -> n.toLowerCase(Locale.ROOT).contains("cold brew"))
                    .findFirst()
                    .orElse("Ethiopia Guji Washed — Cold Brew Concentrate");
        }
        if (bean == null) bean = "Ethiopia Guji Washed — Cold Brew Concentrate";

        double tempC = Math.max(2.0, Math.min(20.0, steepTempCelsius > 0 ? steepTempCelsius : 5.0));
        double[] opt = optimizeGoldenSectionSteepTime(6.0, 24.0, tempC, 1e-4);
        double optHours = opt[0];
        double optUtility = opt[1];

        double tempScale = 1.0 + 0.045 * (tempC - 4.0);
        double kSweet = 0.115 * Math.max(0.5, tempScale);
        double kBitter = 0.055 * Math.max(0.5, tempScale);

        double optYield = 23.5 * (1.0 - Math.exp(-kSweet * optHours));
        double optTds = optYield * 0.068; // ~1:14.7 brew ratio -> TDS%

        List<ColdBrewSteepPlanDto.SteepTimeSample> samples = new ArrayList<>();
        for (int h = 6; h <= 24; h += 2) {
            double y = 23.5 * (1.0 - Math.exp(-kSweet * h));
            double tds = y * 0.068;
            double tannin = 14.0 * Math.pow(1.0 - Math.exp(-kBitter * h), 1.65);
            double util = evaluateSensoryUtility(h, tempC);
            samples.add(ColdBrewSteepPlanDto.SteepTimeSample.builder()
                    .steepHours((double) h)
                    .extractionYieldPercent(Math.round(y * 100.0) / 100.0)
                    .tdsPercent(Math.round(tds * 100.0) / 100.0)
                    .bitternessTanninIndex(Math.round(tannin * 100.0) / 100.0)
                    .sensoryUtilityScore(Math.round(util * 100.0) / 100.0)
                    .build());
        }

        return ColdBrewSteepPlanDto.builder()
                .algorithm("Nernst-Brunner Extraction Diffusion + Exact Golden-Section Unimodal Optimizer")
                .beanProfile(bean)
                .steepTempCelsius(tempC)
                .optimalSteepHours(Math.round(optHours * 10.0) / 10.0)
                .peakSensoryUtilityScore(Math.round(optUtility * 100.0) / 100.0)
                .expectedExtractionYieldPercent(Math.round(optYield * 100.0) / 100.0)
                .expectedTdsPercent(Math.round(optTds * 100.0) / 100.0)
                .brewMasterGuidance("Lọc bã tại mốc " + (Math.round(optHours * 10.0) / 10.0)
                        + " giờ ở " + tempC + "°C để đạt hương hoa quả & độ ngọt tối đa trước khi tanin đắng bùng phát")
                .kineticSamples(samples)
                .build();
    }
}

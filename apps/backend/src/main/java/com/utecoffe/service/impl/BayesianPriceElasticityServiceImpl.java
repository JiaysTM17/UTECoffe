package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ElasticityMarkdownPlanDto;
import com.utecoffe.entity.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.BayesianPriceElasticityService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.*;

/**
 * Contextual Price Elasticity Estimation & Gallego-van Ryzin Perishable Markdown Dynamic Programming.
 *
 * 1. Bayesian Shrinkage Log-Linear Price Elasticity:
 *    ln(q) = alpha - epsilon * ln(p), shrunk toward category elasticity prior (coffee ~ 1.45, pastry ~ 2.15).
 * 2. Lerner Index Optimal Monopoly/Differentiated Markup:
 *    p_Lerner = c_BOM * epsilon / (epsilon - 1).
 * 3. Gallego-van Ryzin Finite-Horizon Stochastic Markdown DP for perishable items:
 *    V(n, t) = max_{m in MarkdownLadder} [ lambda(p_m) * ( (p_m - c_salvage) + V(n-1, t-1) ) + (1 - lambda(p_m)) * V(n, t-1) ]
 *    over discrete hourly sub-intervals so remaining pastries/cold-brew clear profitably before closing.
 */
@Service
public class BayesianPriceElasticityServiceImpl implements BayesianPriceElasticityService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(BayesianPriceElasticityServiceImpl.class);
    private static final double[] MARKDOWN_MULTIPLIERS = {1.00, 0.92, 0.85, 0.78, 0.70};

    private final ProductRepository productRepository;
    private final RecipeRepository recipeRepository;
    private final OrderItemRepository orderItemRepository;
    private final StoreRepository storeRepository;

    public BayesianPriceElasticityServiceImpl(ProductRepository productRepository,
                                              RecipeRepository recipeRepository,
                                              OrderItemRepository orderItemRepository,
                                              StoreRepository storeRepository) {
        this.productRepository = productRepository;
        this.recipeRepository = recipeRepository;
        this.orderItemRepository = orderItemRepository;
        this.storeRepository = storeRepository;
    }

    public record GvrMarkdownSolution(double optimalMultiplier, double expectedRevenueNetCost, double expectedSoldUnits) {}

    /**
     * Exact Gallego-van Ryzin discrete-time Bellman backward induction over sub-periods S = remainingHours * 4 (15-min ticks).
     */
    public static GvrMarkdownSolution solveGallegoVanRyzinMarkdown(int initialUnits, int remainingHours,
                                                                   double basePrice, double unitCost,
                                                                   double baseArrivalProbPerTick, double elasticity) {
        int N = Math.max(0, Math.min(80, initialUnits));
        int S = Math.max(1, Math.min(96, remainingHours * 4));
        if (N == 0) {
            return new GvrMarkdownSolution(1.0, 0.0, 0.0);
        }

        double[][] V = new double[N + 1][S + 1];
        double[][] EUnits = new double[N + 1][S + 1];
        int[][] policyIdx = new int[N + 1][S + 1];

        for (int s = 1; s <= S; s++) {
            for (int n = 1; n <= N; n++) {
                double bestVal = -1e18;
                int bestIdx = 0;
                double bestSold = 0.0;

                for (int mIdx = 0; mIdx < MARKDOWN_MULTIPLIERS.length; mIdx++) {
                    double mult = MARKDOWN_MULTIPLIERS[mIdx];
                    double candidatePrice = Math.max(unitCost * 1.05, basePrice * mult);
                    // Isoelastic arrival rate: lambda(p) = lambda_0 * (p / p_0)^(-epsilon), capped <= 0.92 per 15-min tick
                    double demandBoost = Math.pow(candidatePrice / Math.max(1.0, basePrice), -Math.max(1.05, elasticity));
                    double probSale = Math.min(0.92, Math.max(0.01, baseArrivalProbPerTick * demandBoost));

                    double marginIfSold = candidatePrice - (unitCost * 0.35); // sunk bake cost partially salvageable
                    double expectedVal = probSale * (marginIfSold + V[n - 1][s - 1])
                            + (1.0 - probSale) * V[n][s - 1];

                    if (expectedVal > bestVal) {
                        bestVal = expectedVal;
                        bestIdx = mIdx;
                        bestSold = probSale * (1.0 + EUnits[n - 1][s - 1]) + (1.0 - probSale) * EUnits[n][s - 1];
                    }
                }
                V[n][s] = bestVal;
                policyIdx[n][s] = bestIdx;
                EUnits[n][s] = bestSold;
            }
        }

        int chosenIdx = policyIdx[N][S];
        return new GvrMarkdownSolution(MARKDOWN_MULTIPLIERS[chosenIdx], V[N][S], EUnits[N][S]);
    }

    /**
     * Bayesian-shrunk log-linear elasticity estimator combining observed price-quantity dispersion with F&B category prior.
     */
    public static double estimateBayesianElasticity(List<double[]> priceQtyPairs, double priorElasticity, double ridgeLambda) {
        if (priceQtyPairs == null || priceQtyPairs.size() < 2) {
            return priorElasticity;
        }
        int n = priceQtyPairs.size();
        double meanLogP = 0.0;
        double meanLogQ = 0.0;
        for (double[] pq : priceQtyPairs) {
            meanLogP += Math.log(Math.max(1000.0, pq[0]));
            meanLogQ += Math.log(Math.max(1.0, pq[1]));
        }
        meanLogP /= n;
        meanLogQ /= n;

        double sxx = 0.0;
        double sxy = 0.0;
        for (double[] pq : priceQtyPairs) {
            double dx = Math.log(Math.max(1000.0, pq[0])) - meanLogP;
            double dy = Math.log(Math.max(1.0, pq[1])) - meanLogQ;
            sxx += dx * dx;
            sxy += dx * dy;
        }
        if (sxx < 1e-6) {
            return priorElasticity;
        }
        // Ridge shrinkage toward -priorElasticity slope
        double empiricalElasticity = Math.max(1.08, -sxy / (sxx + Math.max(0.01, ridgeLambda)));
        double weight = Math.min(0.75, n / (n + 8.0));
        double posterior = weight * empiricalElasticity + (1.0 - weight) * priorElasticity;
        return Math.max(1.12, Math.min(3.80, posterior));
    }

    @Override
    public ElasticityMarkdownPlanDto optimizeStoreMarkdownAndElasticity(Long storeId, Integer currentHourOverride) {
        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";
        Long resolvedStoreId = store != null ? store.getId() : 1L;

        int closeHour = 22;
        if (store != null && store.getClosingTime() != null && !store.getClosingTime().isBlank()) {
            try {
                closeHour = LocalTime.parse(store.getClosingTime().trim()).getHour();
            } catch (Exception ex) {
                log.debug("Invalid store closingTime '{}', using default closeHour=22: {}", store.getClosingTime(), ex.getMessage());
            }
        }
        int nowHour = currentHourOverride != null
                ? Math.max(0, Math.min(23, currentHourOverride))
                : LocalTime.now().getHour();
        int remainingHours = closeHour >= nowHour ? Math.max(1, closeHour - nowHour) : Math.max(1, (24 - nowHour) + closeHour);

        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        if (products == null || products.isEmpty()) {
            Category pastryCat = Category.builder().id(2L).name("Bánh Nghệ Nhân").slug("banh-ngot-thu-cong").build();
            Category coffeeCat = Category.builder().id(1L).name("Cà Phê Đặc Sản").slug("ca-phe-dac-san").build();
            products = List.of(
                    Product.builder().id(1L).name("Croissant Bơ Pháp Ngàn Lớp").category(pastryCat).basePrice(BigDecimal.valueOf(55000)).isAvailable(true).build(),
                    Product.builder().id(2L).name("Cold Brew Ủ Lạnh 18 Giờ").category(coffeeCat).basePrice(BigDecimal.valueOf(65000)).isAvailable(true).build()
            );
        }

        Map<Long, List<double[]>> observedPairsByProd = new HashMap<>();
        if (orderItemRepository != null) {
            List<OrderItem> allItems = orderItemRepository.findAll();
            if (allItems != null) {
                for (OrderItem oi : allItems) {
                    if (oi == null || oi.getProduct() == null || oi.getProduct().getId() == null) continue;
                    double p = oi.getUnitPrice() != null ? oi.getUnitPrice().doubleValue() : 50_000.0;
                    double q = oi.getQuantity() != null ? oi.getQuantity() : 1.0;
                    observedPairsByProd.computeIfAbsent(oi.getProduct().getId(), k -> new ArrayList<>()).add(new double[]{p, q});
                }
            }
        }

        List<ElasticityMarkdownPlanDto.ProductMarkdownPolicy> policies = new ArrayList<>();
        BigDecimal totalIncrementalProfit = BigDecimal.ZERO;
        double baselineUnsoldUnits = 0.0;
        double markdownUnsoldUnits = 0.0;

        for (Product p : products) {
            if (p == null || p.getBasePrice() == null) continue;
            double basePrice = p.getBasePrice().doubleValue();
            double bomCost = computeBomCostVnd(p, basePrice);

            String catSlug = p.getCategory() != null && p.getCategory().getSlug() != null ? p.getCategory().getSlug().toLowerCase(Locale.ROOT) : "";
            String catName = p.getCategory() != null && p.getCategory().getName() != null ? p.getCategory().getName() : "Thức Uống Đặc Sản";
            String pNameLower = p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";

            boolean perishableBatch = catSlug.contains("banh") || pNameLower.contains("croissant")
                    || pNameLower.contains("cake") || pNameLower.contains("tiramisu") || pNameLower.contains("cold brew");

            double priorElasticity = perishableBatch ? 2.15 : 1.52;
            double elasticity = estimateBayesianElasticity(observedPairsByProd.get(p.getId()), priorElasticity, 0.25);

            // Lerner optimal markup price: p* = c * eps / (eps - 1)
            double lernerRaw = bomCost * (elasticity / Math.max(0.20, elasticity - 1.0));
            BigDecimal lernerRounded = roundToThousandVnd(lernerRaw);

            BigDecimal recommendedPrice;
            double markdownPct;
            int remainingUnits;
            double expectedCleared;
            String rationale;

            if (perishableBatch) {
                remainingUnits = Math.max(3, Math.min(18, remainingHours * 2 + (int) ((p.getId() != null ? p.getId() : 1L) % 5)));
                double baseTickArrival = 0.16;
                GvrMarkdownSolution gvr = solveGallegoVanRyzinMarkdown(remainingUnits, remainingHours, basePrice, bomCost, baseTickArrival, elasticity);
                GvrMarkdownSolution noDiscountBaseline = solveGallegoVanRyzinMarkdown(remainingUnits, remainingHours, basePrice, bomCost, baseTickArrival, 0.001);
                // Baseline sold units at multiplier 1.0:
                double baselineSold = Math.min(remainingUnits, remainingHours * 4 * baseTickArrival);

                double chosenPrice = Math.max(bomCost * 1.15, basePrice * gvr.optimalMultiplier());
                recommendedPrice = roundToThousandVnd(chosenPrice);
                markdownPct = round1(Math.max(0.0, (basePrice - recommendedPrice.doubleValue()) / basePrice * 100.0));
                expectedCleared = round1(Math.min(remainingUnits, gvr.expectedSoldUnits()));

                baselineUnsoldUnits += Math.max(0.0, remainingUnits - baselineSold);
                markdownUnsoldUnits += Math.max(0.0, remainingUnits - expectedCleared);

                double incremental = Math.max(0.0, (expectedCleared * (recommendedPrice.doubleValue() - bomCost))
                        - (baselineSold * (basePrice - bomCost)));
                totalIncrementalProfit = totalIncrementalProfit.add(BigDecimal.valueOf(Math.round(incremental)));
                rationale = markdownPct > 0
                        ? String.format("Gallego-van Ryzin DP (còn %dh, lô %d phần): Giảm %.1f%% tối ưu thu hồi vốn & chống hủy hàng cuối ngày", remainingHours, remainingUnits, markdownPct)
                        : "Tốc độ tiêu thụ tự nhiên đủ giải phóng hết lô tươi trước giờ đóng cửa";
            } else {
                remainingUnits = 0;
                // Bound Lerner recommendation within brand-safe [-12%, +8%] corridor
                double bounded = Math.max(basePrice * 0.88, Math.min(basePrice * 1.08, lernerRaw));
                if (nowHour >= 14 && nowHour <= 16) {
                    bounded = Math.min(bounded, basePrice * 0.90);
                }
                recommendedPrice = roundToThousandVnd(Math.max(bomCost * 1.35, bounded));
                markdownPct = round1(Math.max(0.0, (basePrice - recommendedPrice.doubleValue()) / basePrice * 100.0));
                expectedCleared = round1(8.0 * Math.pow(recommendedPrice.doubleValue() / basePrice, -elasticity));
                rationale = String.format("Chỉ số Lerner (ε = %.2f): Cân bằng biên lợi nhuận gộp BOM và độ co giãn cầu theo khung giờ", elasticity);
            }

            BigDecimal expectedMargin = recommendedPrice.subtract(BigDecimal.valueOf(Math.round(bomCost)))
                    .multiply(BigDecimal.valueOf(expectedCleared))
                    .setScale(0, RoundingMode.HALF_UP);

            policies.add(ElasticityMarkdownPlanDto.ProductMarkdownPolicy.builder()
                    .productId(p.getId())
                    .productName(p.getName())
                    .categoryName(catName)
                    .perishableClearanceCandidate(perishableBatch)
                    .basePriceVnd(p.getBasePrice())
                    .bomUnitCostVnd(BigDecimal.valueOf(Math.round(bomCost)))
                    .estimatedPriceElasticity(round2(elasticity))
                    .lernerUnconstrainedOptimalVnd(lernerRounded)
                    .recommendedDynamicPriceVnd(recommendedPrice)
                    .markdownPercent(markdownPct)
                    .estimatedRemainingBatchUnits(remainingUnits)
                    .expectedClearanceUnits(expectedCleared)
                    .expectedGrossMarginVnd(expectedMargin.max(BigDecimal.ZERO))
                    .rationale(rationale)
                    .build());
        }

        double spoilageReduction = baselineUnsoldUnits > 0.01
                ? round1(Math.max(0.0, (baselineUnsoldUnits - markdownUnsoldUnits) / baselineUnsoldUnits * 100.0))
                : 0.0;

        return ElasticityMarkdownPlanDto.builder()
                .algorithm("Bayesian Ridge Log-Linear Price Elasticity + Lerner Markup + Gallego-van Ryzin Perishable Markdown DP")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .remainingHoursToClose(remainingHours)
                .totalEvaluatedProducts(policies.size())
                .projectedIncrementalGrossProfitVnd(totalIncrementalProfit)
                .expectedSpoilageReductionPercent(spoilageReduction)
                .policies(policies)
                .build();
    }

    private double computeBomCostVnd(Product p, double basePrice) {
        if (recipeRepository != null && p.getId() != null) {
            List<Recipe> recipes = recipeRepository.findByProductId(p.getId());
            if (recipes != null && !recipes.isEmpty()) {
                double sum = 0.0;
                for (Recipe r : recipes) {
                    if (r == null || r.getQuantityRequired() == null || r.getIngredient() == null
                            || r.getIngredient().getCurrentCostPrice() == null) continue;
                    sum += r.getQuantityRequired().doubleValue() * r.getIngredient().getCurrentCostPrice().doubleValue();
                }
                if (sum >= 3_000.0 && sum < basePrice * 0.85) {
                    return sum;
                }
            }
        }
        return Math.max(8_000.0, basePrice * 0.30);
    }

    private static BigDecimal roundToThousandVnd(double v) {
        long thousands = Math.max(10L, Math.round(v / 1000.0));
        return BigDecimal.valueOf(thousands * 1000L);
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

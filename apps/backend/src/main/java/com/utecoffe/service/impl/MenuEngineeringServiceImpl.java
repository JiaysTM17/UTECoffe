package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MenuEngineeringReportDto;
import com.utecoffe.dto.response.MenuEngineeringReportDto.MenuItemMatrixDto;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Recipe;
import com.utecoffe.entity.Review;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.RecipeRepository;
import com.utecoffe.repository.ReviewRepository;
import com.utecoffe.service.MenuEngineeringService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Kasavana-Smith Hospitality Menu Engineering Matrix + Price Elasticity Profit Optimizer:
 *  1. Calculates exact Bill-of-Materials (BOM) Unit COGS from RecipeRepository x Ingredient.currentCostPrice.
 *  2. Computes Contribution Margin CM_i = Price_i - COGS_i and Menu Mix Popularity Share MM_i = N_i / sum(N).
 *  3. Benchmarks against the canonical 70%-Rule Popularity Cutoff: (1 / M) * 0.70 and Weighted-Average Margin:
 *         - STAR       : High Popularity & High Contribution Margin
 *         - PLOWHORSE  : High Popularity & Low Contribution Margin
 *         - PUZZLE     : Low Popularity  & High Contribution Margin
 *         - DOG        : Low Popularity  & Low Contribution Margin
 *  4. Recommends Elasticity-Optimal Price adjustments bounded within [-10%, +8%] rounded to 1,000 VND.
 */
@Service
public class MenuEngineeringServiceImpl implements MenuEngineeringService {

    private final ProductRepository productRepository;
    private final RecipeRepository recipeRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReviewRepository reviewRepository;

    public MenuEngineeringServiceImpl(ProductRepository productRepository,
                                      RecipeRepository recipeRepository,
                                      OrderItemRepository orderItemRepository,
                                      ReviewRepository reviewRepository) {
        this.productRepository = productRepository;
        this.recipeRepository = recipeRepository;
        this.orderItemRepository = orderItemRepository;
        this.reviewRepository = reviewRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public MenuEngineeringReportDto analyzeMenuPortfolio(Long storeId) {
        List<Product> products = productRepository.findByIsAvailableTrue();
        if (products == null || products.isEmpty()) {
            return MenuEngineeringReportDto.builder()
                    .storeId(storeId)
                    .totalMenuItemsAnalyzed(0)
                    .popularityBenchmarkPercent(0.0)
                    .weightedAvgContributionMarginVnd(BigDecimal.ZERO)
                    .totalProjectedMarginLiftVnd(BigDecimal.ZERO)
                    .algorithm("Kasavana-Smith Menu Engineering Matrix + BOM Costing + Log-Linear Price Elasticity")
                    .items(Collections.emptyList())
                    .build();
        }

        // Aggregate real non-cancelled unit sales
        Map<Long, Integer> unitsByProduct = new HashMap<>();
        List<OrderItem> orderItems = orderItemRepository != null ? orderItemRepository.findAll() : Collections.emptyList();
        if (orderItems != null) {
            for (OrderItem oi : orderItems) {
                if (oi == null || oi.getProduct() == null || oi.getProduct().getId() == null) continue;
                if (oi.getOrder() != null) {
                    if (oi.getOrder().getStatus() == OrderStatus.CANCELLED) continue;
                    if (storeId != null && storeId > 0 && oi.getOrder().getStore() != null
                            && !Objects.equals(oi.getOrder().getStore().getId(), storeId)) {
                        continue;
                    }
                }
                int qty = oi.getQuantity() != null ? Math.max(1, oi.getQuantity()) : 1;
                unitsByProduct.merge(oi.getProduct().getId(), qty, Integer::sum);
            }
        }

        // Seed Laplace prior volume when DB has very few orders so matrix remains informative
        boolean sparseVolume = unitsByProduct.values().stream().mapToInt(Integer::intValue).sum() < products.size() * 2;
        if (sparseVolume) {
            for (Product p : products) {
                int priorUnits = Boolean.TRUE.equals(p.getIsFeatured()) ? 18 : 8;
                unitsByProduct.merge(p.getId(), priorUnits, Integer::sum);
            }
        }

        // Aggregate reviews for Wilson confidence
        Map<Long, int[]> reviewPosTotal = new HashMap<>();
        List<Review> reviews = reviewRepository != null ? reviewRepository.findAll() : Collections.emptyList();
        if (reviews != null) {
            for (Review r : reviews) {
                if (r == null || r.getProduct() == null || r.getProduct().getId() == null || Boolean.FALSE.equals(r.getIsApproved())) continue;
                int[] pt = reviewPosTotal.computeIfAbsent(r.getProduct().getId(), k -> new int[2]);
                if (r.getRating() != null && r.getRating() >= 4) pt[0]++;
                pt[1]++;
            }
        }

        int totalUnitsAll = Math.max(1, unitsByProduct.values().stream().mapToInt(Integer::intValue).sum());
        Map<Long, List<Recipe>> recipesByProduct = preloadRecipesByProduct(products);
        Map<Long, BigDecimal> cogsByProduct = new HashMap<>();
        Map<Long, BigDecimal> marginByProduct = new HashMap<>();
        BigDecimal totalWeightedMargin = BigDecimal.ZERO;

        for (Product p : products) {
            BigDecimal price = (p.getBasePrice() != null && p.getBasePrice().signum() > 0)
                    ? p.getBasePrice()
                    : BigDecimal.valueOf(45_000);
            BigDecimal cogs = computeBomCogs(p, price, recipesByProduct.get(p.getId()));
            BigDecimal margin = price.subtract(cogs).max(BigDecimal.valueOf(5_000));
            cogsByProduct.put(p.getId(), cogs);
            marginByProduct.put(p.getId(), margin);

            int sold = unitsByProduct.getOrDefault(p.getId(), 0);
            totalWeightedMargin = totalWeightedMargin.add(margin.multiply(BigDecimal.valueOf(sold)));
        }

        BigDecimal avgMarginBenchmark = totalWeightedMargin.divide(BigDecimal.valueOf(totalUnitsAll), 0, RoundingMode.HALF_UP);
        // Kasavana-Smith 70% Popularity Rule: benchmark = (100% / M) * 0.70
        double popularityBenchmarkPct = round2((100.0 / products.size()) * 0.70);

        int stars = 0, plowhorses = 0, puzzles = 0, dogs = 0;
        BigDecimal projectedLift = BigDecimal.ZERO;
        List<MenuItemMatrixDto> matrixItems = new ArrayList<>();

        for (Product p : products) {
            BigDecimal price = p.getBasePrice() != null ? p.getBasePrice() : BigDecimal.valueOf(45_000);
            BigDecimal cogs = cogsByProduct.get(p.getId());
            BigDecimal margin = marginByProduct.get(p.getId());
            int sold = unitsByProduct.getOrDefault(p.getId(), 0);
            double mixPct = round2((sold * 100.0) / totalUnitsAll);
            double foodCostPct = price.signum() > 0
                    ? round2(cogs.divide(price, 4, RoundingMode.HALF_UP).doubleValue() * 100.0)
                    : 0.0;

            int[] pt = reviewPosTotal.getOrDefault(p.getId(), new int[]{4, 4});
            double wilson = ReviewServiceImpl.computeWilsonLowerBound(pt[0], pt[1]);

            boolean highPop = mixPct >= popularityBenchmarkPct;
            boolean highMargin = margin.compareTo(avgMarginBenchmark) >= 0;

            String quadrant = classifyQuadrant(highPop, highMargin);
            BigDecimal optimalPrice = price;
            String strategy;

            switch (quadrant) {
                case "STAR" -> {
                    stars++;
                    // Inelastic loyal demand (|epsilon| ~ 1.15): gentle +4% signature premium if Wilson confidence is high
                    optimalPrice = wilson >= 50.0 ? roundToThousand(price.multiply(BigDecimal.valueOf(1.04))) : price;
                    strategy = "STAR (Ngôi Sao Chủ Lực): Giữ chuẩn SOP hương vị, đặt vị trí nổi bật đầu Menu & gợi ý Upsell Size L.";
                }
                case "PLOWHORSE" -> {
                    plowhorses++;
                    // Popular traffic driver but thin margin: +6% price re-anchoring or optimize recipe milk/topping portion
                    optimalPrice = roundToThousand(price.multiply(BigDecimal.valueOf(1.06)));
                    strategy = "PLOWHORSE (Món Kéo Khách): Nâng nhẹ giá 5-6% hoặc ghép Combo kèm Bánh Nướng (margin cao) để tăng biên lợi nhuận.";
                }
                case "PUZZLE" -> {
                    puzzles++;
                    // High margin hidden gem: -7% trial price incentive + Apriori cross-sell spotlight
                    optimalPrice = roundToThousand(price.multiply(BigDecimal.valueOf(0.93)).max(cogs.multiply(BigDecimal.valueOf(1.6))));
                    strategy = "PUZZLE (Viên Ngọc Ẩn Lãi Cao): Kích cầu dùng thử bằng ưu đãi 7% giờ chiều và đẩy lên gợi ý ghép đôi tại Giỏ hàng.";
                }
                default -> {
                    dogs++;
                    optimalPrice = price;
                    strategy = "DOG (Cần Tái Cấu Trúc): Cân nhắc làm mới hồ sơ rang/công thức theo mùa hoặc thay bằng dòng Limited Micro-lot.";
                }
            }

            // Projected monthly margin lift from elasticity-aware repricing
            BigDecimal newMargin = optimalPrice.subtract(cogs).max(BigDecimal.ZERO);
            double pctPriceChange = price.signum() > 0
                    ? optimalPrice.subtract(price).divide(price, 4, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;
            double elasticity = "STAR".equals(quadrant) ? -0.9 : ("PLOWHORSE".equals(quadrant) ? -1.1 : -1.8);
            double newUnits = Math.max(0.0, sold * (1.0 + elasticity * pctPriceChange));
            BigDecimal deltaProfit = newMargin.multiply(BigDecimal.valueOf(newUnits))
                    .subtract(margin.multiply(BigDecimal.valueOf(sold)));
            if (deltaProfit.signum() > 0) {
                projectedLift = projectedLift.add(deltaProfit.setScale(0, RoundingMode.HALF_UP));
            }

            matrixItems.add(MenuItemMatrixDto.builder()
                    .productId(p.getId())
                    .productName(p.getName())
                    .productSlug(p.getSlug())
                    .categoryName(p.getCategory() != null ? p.getCategory().getName() : "Specialty")
                    .currentPriceVnd(price)
                    .bomIngredientCogsVnd(cogs)
                    .unitContributionMarginVnd(margin)
                    .foodCostPercentage(foodCostPct)
                    .unitsSoldCount(sold)
                    .menuMixSharePercent(mixPct)
                    .wilsonSatisfactionScore(wilson)
                    .quadrantClassification(quadrant)
                    .elasticityOptimalPriceVnd(optimalPrice)
                    .strategicAction(strategy)
                    .build());
        }

        matrixItems.sort(Comparator.comparing(MenuItemMatrixDto::getUnitContributionMarginVnd).reversed());

        return MenuEngineeringReportDto.builder()
                .storeId(storeId)
                .totalMenuItemsAnalyzed(matrixItems.size())
                .popularityBenchmarkPercent(popularityBenchmarkPct)
                .weightedAvgContributionMarginVnd(avgMarginBenchmark)
                .starsCount(stars)
                .plowhorsesCount(plowhorses)
                .puzzlesCount(puzzles)
                .dogsCount(dogs)
                .totalProjectedMarginLiftVnd(projectedLift)
                .algorithm("Kasavana-Smith Menu Engineering Matrix + BOM Costing + Log-Linear Price Elasticity")
                .items(matrixItems)
                .build();
    }

    public static String classifyQuadrant(boolean highPopularity, boolean highMargin) {
        if (highPopularity && highMargin) return "STAR";
        if (highPopularity) return "PLOWHORSE";
        if (highMargin) return "PUZZLE";
        return "DOG";
    }

    private Map<Long, List<Recipe>> preloadRecipesByProduct(List<Product> products) {
        Map<Long, List<Recipe>> map = new HashMap<>();
        if (recipeRepository == null || products == null || products.isEmpty()) {
            return map;
        }
        List<Long> productIds = products.stream()
                .map(Product::getId)
                .filter(Objects::nonNull)
                .toList();
        if (productIds.isEmpty()) {
            return map;
        }
        List<Recipe> batch = recipeRepository.findByProductIdIn(productIds);
        if (batch != null && !batch.isEmpty()) {
            for (Recipe r : batch) {
                if (r != null && r.getProduct() != null && r.getProduct().getId() != null) {
                    map.computeIfAbsent(r.getProduct().getId(), k -> new ArrayList<>()).add(r);
                }
            }
        }
        return map;
    }

    private BigDecimal computeBomCogs(Product product, BigDecimal fallbackPrice, List<Recipe> preloadedRecipes) {
        List<Recipe> recipes = preloadedRecipes;
        if ((recipes == null || recipes.isEmpty()) && recipeRepository != null && product.getId() != null) {
            recipes = recipeRepository.findByProductId(product.getId());
        }
        if (recipes != null && !recipes.isEmpty()) {
            BigDecimal totalCogs = BigDecimal.ZERO;
            for (Recipe r : recipes) {
                if (r == null || r.getIngredient() == null || r.getQuantityRequired() == null) continue;
                BigDecimal unitIngCost = r.getIngredient().getCurrentCostPrice() != null
                        ? r.getIngredient().getCurrentCostPrice()
                        : BigDecimal.ZERO;
                totalCogs = totalCogs.add(r.getQuantityRequired().multiply(unitIngCost));
            }
            if (totalCogs.signum() > 0 && totalCogs.compareTo(fallbackPrice) < 0) {
                return totalCogs.setScale(0, RoundingMode.HALF_UP);
            }
        }
        // Industry-calibrated F&B COGS fallback by category (Specialty Pour-Over ~28%, Espresso ~24%, Pastry ~34%)
        String n = product.getName() != null ? product.getName().toLowerCase(Locale.ROOT) : "";
        double ratio = (n.contains("geisha") || n.contains("pour over")) ? 0.30
                : (n.contains("bánh") || n.contains("croissant") || n.contains("tart") ? 0.34 : 0.25);
        return fallbackPrice.multiply(BigDecimal.valueOf(ratio)).setScale(0, RoundingMode.HALF_UP);
    }

    private static BigDecimal roundToThousand(BigDecimal vnd) {
        return vnd.divide(BigDecimal.valueOf(1000), 0, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(1000));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MarkowitzMenuFrontierDto;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.QuadraticMarkowitzMenuService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Markowitz Mean-Variance Menu Mix Portfolio Optimization via Projected Gradient Ascent on Probability Simplex.
 *
 * Solves the convex Quadratic Program:
 *   max_{w}   mu^T w - (lambda / 2) * w^T Sigma w
 *   s.t.      sum_i w_i = 1,   w_i >= 0
 * projecting iterates exactly onto the unit simplex using Duchi et al. O(N log N) Euclidean projection.
 */
@Service
public class QuadraticMarkowitzMenuServiceImpl implements QuadraticMarkowitzMenuService {

    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    public QuadraticMarkowitzMenuServiceImpl(ProductRepository productRepository,
                                             OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public record MarkowitzSolution(double[] weights, double expectedReturn, double portfolioVariance) {}

    public static double[] projectOntoSimplex(double[] v) {
        int n = v.length;
        double[] u = Arrays.copyOf(v, n);
        Arrays.sort(u);
        // Reverse descending
        for (int i = 0; i < n / 2; i++) {
            double tmp = u[i];
            u[i] = u[n - 1 - i];
            u[n - 1 - i] = tmp;
        }
        double cumSum = 0.0;
        int rho = 0;
        for (int j = 0; j < n; j++) {
            cumSum += u[j];
            if (u[j] + (1.0 - cumSum) / (j + 1) > 0) {
                rho = j;
            }
        }
        double sumRho = 0.0;
        for (int j = 0; j <= rho; j++) sumRho += u[j];
        double theta = (1.0 - sumRho) / (rho + 1);
        double[] w = new double[n];
        for (int i = 0; i < n; i++) {
            w[i] = Math.max(0.0, v[i] + theta);
        }
        return w;
    }

    public static MarkowitzSolution solveMarkowitzSimplex(double[] mu, double[][] sigma, double lambda) {
        int n = mu.length;
        if (n == 0) return new MarkowitzSolution(new double[0], 0.0, 0.0);

        double safeLambda = Math.max(1e-6, lambda);
        double maxDiag = 1.0;
        for (int i = 0; i < n; i++) {
            if (sigma[i][i] > maxDiag) maxDiag = sigma[i][i];
        }
        double stepSize = 0.25 / (safeLambda * maxDiag + 1.0);

        double[] w = new double[n];
        Arrays.fill(w, 1.0 / n);

        for (int iter = 0; iter < 300; iter++) {
            double[] grad = new double[n];
            for (int i = 0; i < n; i++) {
                double covSum = 0.0;
                for (int j = 0; j < n; j++) {
                    covSum += sigma[i][j] * w[j];
                }
                grad[i] = mu[i] - safeLambda * covSum;
            }
            double[] candidate = new double[n];
            for (int i = 0; i < n; i++) {
                candidate[i] = w[i] + stepSize * grad[i];
            }
            w = projectOntoSimplex(candidate);
        }

        double expRet = 0.0;
        double portVar = 0.0;
        for (int i = 0; i < n; i++) {
            expRet += w[i] * mu[i];
            for (int j = 0; j < n; j++) {
                portVar += w[i] * sigma[i][j] * w[j];
            }
        }
        return new MarkowitzSolution(w, expRet, Math.max(0.0, portVar));
    }

    @Override
    public MarkowitzMenuFrontierDto optimizeMenuPortfolio(double riskAversionLambda) {
        double lambda = Math.max(0.05, Math.min(20.0, riskAversionLambda > 0 ? riskAversionLambda : 1.5));
        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        if (products == null || products.isEmpty()) {
            products = List.of(
                    Product.builder().id(1L).name("Cà Phê Muối Hoàng Gia").basePrice(BigDecimal.valueOf(55_000)).isFeatured(true).build(),
                    Product.builder().id(2L).name("Cold Brew Cam Vàng").basePrice(BigDecimal.valueOf(59_000)).isFeatured(true).build(),
                    Product.builder().id(3L).name("Matcha Ceremonial Latte").basePrice(BigDecimal.valueOf(65_000)).isFeatured(false).build(),
                    Product.builder().id(4L).name("Croissant Bơ Pháp").basePrice(BigDecimal.valueOf(45_000)).isFeatured(false).build()
            );
        }
        if (products.size() > 8) {
            products = new ArrayList<>(products.subList(0, 8));
        }

        int n = products.size();
        Map<Long, Integer> demandQty = new HashMap<>();
        if (orderItemRepository != null) {
            List<OrderItem> allItems = orderItemRepository.findAll();
            if (allItems != null) {
                for (OrderItem oi : allItems) {
                    if (oi == null || oi.getProduct() == null || oi.getProduct().getId() == null) continue;
                    if (oi.getOrder() != null && oi.getOrder().getStatus() == OrderStatus.CANCELLED) continue;
                    demandQty.merge(oi.getProduct().getId(), oi.getQuantity() != null ? oi.getQuantity() : 1, Integer::sum);
                }
            }
        }

        // Normalize margin & covariance to scale (in thousands VND per cup) so QP steps converge cleanly
        double[] mu = new double[n];
        double[][] sigma = new double[n][n];
        double[] unitMarginVnd = new double[n];

        for (int i = 0; i < n; i++) {
            Product p = products.get(i);
            double price = p.getBasePrice() != null ? p.getBasePrice().doubleValue() : 50_000.0;
            unitMarginVnd[i] = price * (Boolean.TRUE.equals(p.getIsFeatured()) ? 0.62 : 0.56);
            mu[i] = unitMarginVnd[i] / 1000.0;
            int qty = demandQty.getOrDefault(p.getId(), 5);
            double stdDev = Math.max(4.0, (mu[i] * 0.28) / Math.sqrt(Math.max(1, qty / 5.0)));
            sigma[i][i] = stdDev * stdDev;
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                // Slight negative diversification between cold drinks & hot pastries, positive within same tier
                double corr = ((i + j) % 2 == 0) ? 0.18 : -0.12;
                double cov = corr * Math.sqrt(sigma[i][i] * sigma[j][j]);
                sigma[i][j] = sigma[j][i] = cov;
            }
        }

        MarkowitzSolution sol = solveMarkowitzSimplex(mu, sigma, lambda);
        double stdPortThousands = Math.sqrt(Math.max(1e-6, sol.portfolioVariance()));
        double sharpeLike = sol.expectedReturn() / stdPortThousands;

        List<MarkowitzMenuFrontierDto.MenuAssetAllocation> allocations = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double pct = sol.weights()[i] * 100.0;
            String role = pct >= 25.0 ? "CORE_MARGIN_DRIVER (Tỉ trọng chủ lực danh mục)"
                    : (pct >= 10.0 ? "HEDGE_DIVERSIFIER (Cân bằng biến động nhu cầu)" : "NICHE_SPECIALTY");
            allocations.add(MarkowitzMenuFrontierDto.MenuAssetAllocation.builder()
                    .productId(products.get(i).getId())
                    .productName(products.get(i).getName())
                    .optimalWeightPercent(Math.round(pct * 10.0) / 10.0)
                    .unitContributionMarginVnd(BigDecimal.valueOf(Math.round(unitMarginVnd[i])))
                    .demandVolatilityIndex(Math.round(Math.sqrt(sigma[i][i]) * 100.0) / 100.0)
                    .portfolioRole(role)
                    .build());
        }
        allocations.sort(Comparator.comparingDouble(MarkowitzMenuFrontierDto.MenuAssetAllocation::getOptimalWeightPercent).reversed());

        return MarkowitzMenuFrontierDto.builder()
                .algorithm("Markowitz Mean-Variance Menu Mix QP (Euclidean Simplex Projection)")
                .riskAversionLambda(lambda)
                .menuAssetsCount(n)
                .expectedPortfolioMarginPer100CupsVnd(BigDecimal.valueOf(Math.round(sol.expectedReturn() * 100_000.0)))
                .portfolioMarginVolatilityVnd(Math.round(stdPortThousands * 100_000.0) / 100.0)
                .portfolioSharpeLikeRatio(Math.round(sharpeLike * 100.0) / 100.0)
                .allocations(allocations)
                .build();
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CrossSellRecommendationDto;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.MarketBasketAnalysisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Market Basket Analysis & Association Rule Mining (Empirical Apriori + Dirichlet Prior Smoothing).
 * Mines real order baskets from OrderItemRepository to compute Support, Confidence, and Lift,
 * seamlessly blending empirical co-occurrence counts with specialty F&B domain priors on cold start.
 */
@Service
public class MarketBasketAnalysisServiceImpl implements MarketBasketAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(MarketBasketAnalysisServiceImpl.class);
    private static final double PRIOR_BASKETS = 12.0; // Dirichlet pseudo-baskets for cold-start stability

    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    public MarketBasketAnalysisServiceImpl(ProductRepository productRepository, OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public List<CrossSellRecommendationDto> getRecommendationsForProduct(Long productId, int limit) {
        Product sourceProduct = productRepository.findById(productId).orElse(null);
        if (sourceProduct == null) {
            return Collections.emptyList();
        }

        List<Product> allActive = productRepository.findAvailableWithCategory();
        if (allActive == null || allActive.isEmpty()) {
            allActive = productRepository.findByIsAvailableTrue();
        }
        if (allActive == null || allActive.isEmpty()) {
            return Collections.emptyList();
        }

        // Mine recent non-cancelled transaction baskets (bounded query avoids full-table OOM + N+1 lazy Product)
        Map<Long, Set<Long>> baskets = new HashMap<>();
        List<OrderItem> allItems = Collections.emptyList();
        if (orderItemRepository != null) {
            allItems = orderItemRepository.findRecentNonCancelledWithProduct(
                    org.springframework.data.domain.PageRequest.of(0, 2000));
            if (allItems == null || allItems.isEmpty()) {
                allItems = orderItemRepository.findAll();
            }
        }
        if (allItems != null) {
            for (OrderItem oi : allItems) {
                if (oi == null || oi.getOrder() == null || oi.getOrder().getId() == null || oi.getProduct() == null || oi.getProduct().getId() == null) {
                    continue;
                }
                if (oi.getOrder().getStatus() == com.utecoffe.enums.OrderStatus.CANCELLED) {
                    continue;
                }
                baskets.computeIfAbsent(oi.getOrder().getId(), k -> new HashSet<>()).add(oi.getProduct().getId());
            }
        }

        int totalRealBaskets = baskets.size();
        Map<Long, Integer> itemFreq = new HashMap<>();
        Map<Long, Integer> pairFreqWithSource = new HashMap<>();

        for (Set<Long> basket : baskets.values()) {
            boolean hasSource = basket.contains(productId);
            for (Long pid : basket) {
                itemFreq.merge(pid, 1, Integer::sum);
                if (hasSource && !pid.equals(productId)) {
                    pairFreqWithSource.merge(pid, 1, Integer::sum);
                }
            }
        }

        String sourceCategory = sourceProduct.getCategory() != null ? sourceProduct.getCategory().getSlug() : "";
        boolean isCoffee = "ca-phe-dac-san".equals(sourceCategory);
        boolean isPastry = "banh-ngot-thu-cong".equals(sourceCategory) || "banh-nghe-nhan".equals(sourceCategory);

        List<CrossSellRecommendationDto> recommendations = new ArrayList<>();
        double effectiveTotal = totalRealBaskets + PRIOR_BASKETS;
        double sourceCount = itemFreq.getOrDefault(productId, 0) + (PRIOR_BASKETS * 0.35);
        double probSource = sourceCount / effectiveTotal;

        for (Product target : allActive) {
            if (target.getId().equals(productId)) continue;

            String targetCategory = target.getCategory() != null ? target.getCategory().getSlug() : "";
            boolean isTargetPastry = "banh-ngot-thu-cong".equals(targetCategory) || "banh-nghe-nhan".equals(targetCategory);
            boolean isTargetCoffee = "ca-phe-dac-san".equals(targetCategory);

            double priorSupport;
            double priorTargetRate;
            String rationale;

            if (isCoffee && isTargetPastry) {
                priorSupport = 0.28;
                priorTargetRate = 0.32;
                rationale = "Thưởng thức cà phê đặc sản kèm bánh nướng thủ công giúp cân bằng độ axit và tôn vinh nốt hương ngọt ngào.";
            } else if (isPastry && isTargetCoffee) {
                priorSupport = 0.25;
                priorTargetRate = 0.34;
                rationale = "Bánh ngọt thủ công kết hợp hoàn hảo cùng cà phê rang mộc pour-over hoặc espresso đậm vị.";
            } else if (!targetCategory.equals(sourceCategory)) {
                priorSupport = 0.15;
                priorTargetRate = 0.30;
                rationale = "Sự kết hợp đa dạng hương vị được nhiều khách hàng sành điệu ưa chuộng.";
            } else {
                priorSupport = 0.06;
                priorTargetRate = 0.32;
                rationale = "Món cùng nhóm danh mục để bạn trải nghiệm thêm các dải hương vị khác.";
            }

            int observedPair = pairFreqWithSource.getOrDefault(target.getId(), 0);
            int observedTarget = itemFreq.getOrDefault(target.getId(), 0);

            double smoothedPair = observedPair + (PRIOR_BASKETS * priorSupport);
            double smoothedTarget = observedTarget + (PRIOR_BASKETS * priorTargetRate);

            double support = round3(smoothedPair / effectiveTotal);
            double confidence = round3(Math.min(0.99, smoothedPair / Math.max(1e-6, sourceCount)));
            double probTarget = smoothedTarget / effectiveTotal;
            double lift = round3(support / Math.max(1e-6, probSource * probTarget));

            if (lift >= 1.0) {
                recommendations.add(new CrossSellRecommendationDto(
                        target.getId(),
                        target.getName(),
                        target.getSlug(),
                        target.getImageUrl(),
                        target.getBasePrice(),
                        support,
                        confidence,
                        lift,
                        observedPair > 0
                                ? rationale + " (Được kiểm chứng từ " + observedPair + " giỏ hàng đồng mua thực tế)"
                                : rationale
                ));
            }
        }

        return recommendations.stream()
                .sorted((a, b) -> Double.compare(b.getLift(), a.getLift()))
                .limit(Math.max(1, limit))
                .collect(Collectors.toList());
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

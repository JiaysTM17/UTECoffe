package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ContextualRecommendationDto;
import com.utecoffe.dto.response.TasteMatchResultDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Review;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.ReviewRepository;
import com.utecoffe.service.ContextualRecommendationService;
import com.utecoffe.service.TasteProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Hybrid Personalization Engine combining:
 *  1. Item-Item Adjusted Cosine Collaborative Filtering over historical order & review matrices
 *  2. 5D Sensory Palate Vector Affinity (User's historical sensory centroid vs Candidate drink)
 *  3. Circadian Chronobiology Context Matching (Morning Espresso -> Midday Cold Brew -> Afternoon Tea & Pastry -> Evening Herbal/Low-Caffeine)
 *  4. Upper Confidence Bound (UCB1) Multi-Armed Bandit Exploration Bonus: beta * sqrt(ln(N + e) / (n_i + 1))
 */
@Service
public class ContextualRecommendationServiceImpl implements ContextualRecommendationService {

    private static final double UCB_BETA = 0.14;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReviewRepository reviewRepository;
    private final TasteProfileService tasteProfileService;

    public ContextualRecommendationServiceImpl(ProductRepository productRepository,
                                               OrderRepository orderRepository,
                                               OrderItemRepository orderItemRepository,
                                               ReviewRepository reviewRepository,
                                               TasteProfileService tasteProfileService) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.reviewRepository = reviewRepository;
        this.tasteProfileService = tasteProfileService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContextualRecommendationDto> recommendForContext(Long userId, Integer hourOfDay, int limit) {
        int hour = (hourOfDay != null && hourOfDay >= 0 && hourOfDay <= 23)
                ? hourOfDay
                : LocalTime.now().getHour();
        int safeLimit = Math.max(1, Math.min(limit, 20));

        List<Product> activeProducts = productRepository.findAvailableWithCategory();
        if (activeProducts == null || activeProducts.isEmpty()) {
            activeProducts = productRepository.findByIsAvailableTrue();
        }
        if (activeProducts == null || activeProducts.isEmpty()) {
            return Collections.emptyList();
        }

        // Build User -> (Product -> Implicit/Explicit Affinity) matrix
        Map<Long, Map<Long, Double>> userItemMatrix = new HashMap<>();
        Map<Long, Integer> globalItemExposure = new HashMap<>();
        int totalObservations = 0;

        List<OrderItem> allOrderItems = orderItemRepository != null ? orderItemRepository.findAll() : Collections.emptyList();
        if (allOrderItems != null) {
            for (OrderItem oi : allOrderItems) {
                if (oi == null || oi.getProduct() == null || oi.getProduct().getId() == null) continue;
                Order ord = oi.getOrder();
                if (ord != null && ord.getStatus() == OrderStatus.CANCELLED) continue;

                Long pid = oi.getProduct().getId();
                int qty = oi.getQuantity() != null ? Math.max(1, oi.getQuantity()) : 1;
                globalItemExposure.merge(pid, qty, Integer::sum);
                totalObservations += qty;

                if (ord != null && ord.getUser() != null && ord.getUser().getId() != null) {
                    Long uid = ord.getUser().getId();
                    userItemMatrix.computeIfAbsent(uid, k -> new HashMap<>())
                            .merge(pid, Math.min(5.0, 3.5 + 0.5 * qty), Double::max);
                }
            }
        }

        List<Review> allReviews = reviewRepository != null ? reviewRepository.findAll() : Collections.emptyList();
        if (allReviews != null) {
            for (Review rev : allReviews) {
                if (rev == null || Boolean.FALSE.equals(rev.getIsApproved())
                        || rev.getUser() == null || rev.getProduct() == null || rev.getRating() == null) {
                    continue;
                }
                Long uid = rev.getUser().getId();
                Long pid = rev.getProduct().getId();
                if (uid != null && pid != null) {
                    userItemMatrix.computeIfAbsent(uid, k -> new HashMap<>())
                            .put(pid, (double) Math.max(1, Math.min(5, rev.getRating())));
                    globalItemExposure.merge(pid, 1, Integer::sum);
                    totalObservations++;
                }
            }
        }

        Map<Long, Double> targetUserProfile = userId != null
                ? userItemMatrix.getOrDefault(userId, Collections.emptyMap())
                : Collections.emptyMap();

        // Precompute user mean ratings for Adjusted Cosine Similarity
        Map<Long, Double> userMeans = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> e : userItemMatrix.entrySet()) {
            double avg = e.getValue().values().stream().mapToDouble(Double::doubleValue).average().orElse(4.0);
            userMeans.put(e.getKey(), avg);
        }

        // Map sensory profiles by productId
        Map<Long, TasteMatchResultDto> sensoryMap = new HashMap<>();
        if (tasteProfileService != null) {
            List<TasteMatchResultDto> allSensory = tasteProfileService.matchPalate(3.5, 3.5, 3.8, 2.5, 4.2, 100);
            if (allSensory != null) {
                for (TasteMatchResultDto sm : allSensory) {
                    if (sm.getProductId() != null) sensoryMap.put(sm.getProductId(), sm);
                }
            }
        }

        // Estimate user's 5D sensory centroid from past liked items (or circadian target vector)
        double[] userSensoryCentroid = computeTargetSensoryVector(targetUserProfile, sensoryMap, hour);
        String circadianWindow = resolveCircadianWindowLabel(hour);

        List<ContextualRecommendationDto> results = new ArrayList<>();
        int effectiveN = Math.max(10, totalObservations);

        for (Product candidate : activeProducts) {
            Long cid = candidate.getId();
            TasteMatchResultDto candSensory = sensoryMap.get(cid);

            // 1. Collaborative Filtering Score (Adjusted Cosine weighted sum over target user's history)
            double cfScore;
            if (!targetUserProfile.isEmpty()) {
                double num = 0.0;
                double den = 0.0;
                for (Map.Entry<Long, Double> hist : targetUserProfile.entrySet()) {
                    Long hid = hist.getKey();
                    if (Objects.equals(hid, cid)) continue;
                    double sim = computeAdjustedCosineItemSim(cid, hid, userItemMatrix, userMeans);
                    if (sim > 0) {
                        num += sim * (hist.getValue() / 5.0);
                        den += Math.abs(sim);
                    }
                }
                cfScore = den > 1e-6 ? (num / den) : (Boolean.TRUE.equals(candidate.getIsFeatured()) ? 0.78 : 0.62);
            } else {
                int exp = globalItemExposure.getOrDefault(cid, 0);
                cfScore = Math.min(0.95, 0.60 + (0.35 * Math.log1p(exp) / Math.log1p(effectiveN)));
            }

            // 2. 5D Sensory Cosine Affinity
            double[] candVec = candSensory != null
                    ? new double[]{candSensory.getAcidity(), candSensory.getBody(), candSensory.getSweetness(), candSensory.getBitterness(), candSensory.getAroma()}
                    : new double[]{3.2, 3.5, 3.8, 2.5, 4.0};
            double sensoryScore = cosine(userSensoryCentroid, candVec);

            // 3. Circadian Chronobiology Context Fit
            double circadianScore = computeCircadianFit(candidate, hour);

            // 4. UCB1 Exploration Bonus
            int itemPulls = globalItemExposure.getOrDefault(cid, 0);
            double ucbBonus = Math.min(0.25, UCB_BETA * Math.sqrt(Math.log(effectiveN + Math.E) / (itemPulls + 1.0)));

            double hybrid = (0.35 * cfScore) + (0.30 * sensoryScore) + (0.25 * circadianScore) + ucbBonus;
            hybrid = Double.isFinite(hybrid) ? round3(Math.max(0.0, Math.min(1.0, hybrid))) : 0.0;

            String badge = circadianScore >= 0.90 ? "CHUẨN GU KHUNG GIỜ VÀNG"
                    : (!targetUserProfile.isEmpty() && cfScore >= 0.78 ? "DÀNH RIÊNG CHO HỒ SƠ VỊ GIÁC CỦA BẠN"
                    : (itemPulls <= 1 ? "TUYỆT PHẨM MỚI ĐÁNG THỬ (UCB EXPLORE)" : "SIGNATURE ĐƯỢC YÊU THÍCH"));

            String reason = buildExplainableReason(candidate, circadianWindow, targetUserProfile.containsKey(cid));

            results.add(ContextualRecommendationDto.builder()
                    .productId(cid)
                    .productName(candidate.getName())
                    .productSlug(candidate.getSlug())
                    .productImageUrl(candidate.getImageUrl())
                    .basePrice(candidate.getBasePrice())
                    .categoryName(candidate.getCategory() != null ? candidate.getCategory().getName() : "Specialty")
                    .circadianContextWindow(circadianWindow)
                    .collaborativeFilteringScore(round3(cfScore))
                    .sensoryAffinityScore(round3(sensoryScore))
                    .circadianMatchScore(round3(circadianScore))
                    .ucbExplorationBonus(round3(ucbBonus))
                    .hybridCompositeScore(hybrid)
                    .recommendationBadge(badge)
                    .explainableReason(reason)
                    .product(candidate)
                    .matchedTastingTags(candSensory != null && candSensory.getTastingNotes() != null
                            ? candSensory.getTastingNotes()
                            : List.of("Rang Mộc Cầu Đất", "Thủ Công Chuẩn SCA"))
                    .build());
        }

        results.sort(Comparator.comparingDouble(ContextualRecommendationDto::getHybridCompositeScore).reversed());
        return results.stream().limit(safeLimit).collect(Collectors.toList());
    }

    public static double computeAdjustedCosineItemSim(
            Long itemA, Long itemB,
            Map<Long, Map<Long, Double>> userItemMatrix,
            Map<Long, Double> userMeans) {
        if (itemA == null || itemB == null || userItemMatrix == null || userItemMatrix.isEmpty()) {
            return 0.0;
        }
        double num = 0.0, normA = 0.0, normB = 0.0;
        int coUsers = 0;
        for (Map.Entry<Long, Map<Long, Double>> entry : userItemMatrix.entrySet()) {
            Map<Long, Double> ratings = entry.getValue();
            if (ratings != null && ratings.containsKey(itemA) && ratings.containsKey(itemB)) {
                double mean = userMeans != null ? userMeans.getOrDefault(entry.getKey(), 3.8) : 3.8;
                double da = ratings.get(itemA) - mean + 0.1; // slight offset avoids zero-variance collapse when all ratings == 5
                double db = ratings.get(itemB) - mean + 0.1;
                num += da * db;
                normA += da * da;
                normB += db * db;
                coUsers++;
            }
        }
        if (coUsers == 0 || normA <= 1e-9 || normB <= 1e-9) return 0.0;
        double raw = num / (Math.sqrt(normA) * Math.sqrt(normB));
        // Shrinkage factor coUsers / (coUsers + 2) prevents noisy 1-user 1.0 correlations
        return Math.max(0.0, raw * ((double) coUsers / (coUsers + 2.0)));
    }

    public static double computeCircadianFit(Product p, int hour) {
        if (p == null) return 0.5;
        String name = p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";
        String cat = (p.getCategory() != null && p.getCategory().getSlug() != null)
                ? p.getCategory().getSlug().toLowerCase(Locale.ROOT) : "";
        boolean isPastry = cat.contains("banh") || name.contains("croissant") || name.contains("tart") || name.contains("cheesecake");
        boolean isTeaOrFruit = cat.contains("tra") || name.contains("trà") || name.contains("yuzu") || name.contains("cam");
        boolean isStrongEspresso = name.contains("espresso") || name.contains("americano") || name.contains("muối") || name.contains("phin") || name.contains("latte");
        boolean isColdBrewOrPour = name.contains("cold brew") || name.contains("pour over") || name.contains("v60") || name.contains("chemex");

        if (hour >= 6 && hour <= 10) {
            // Morning energy: Espresso, Latte, Breakfast Croissant
            if (isStrongEspresso) return 0.96;
            if (isPastry && name.contains("croissant")) return 0.92;
            if (isColdBrewOrPour) return 0.84;
            return 0.65;
        } else if (hour >= 11 && hour <= 14) {
            // Midday tropical heat: Cold Brew, Citrus Specialty, Fruit Teas
            if (isColdBrewOrPour || (isTeaOrFruit && (name.contains("cam") || name.contains("đào") || name.contains("yuzu")))) return 0.96;
            if (isStrongEspresso) return 0.78;
            return 0.72;
        } else if (hour >= 15 && hour <= 18) {
            // Afternoon artisan break: Pour-Over + Artisanal Pastry + Floral Tea
            if (isPastry || isColdBrewOrPour || isTeaOrFruit) return 0.94;
            return 0.74;
        } else {
            // Evening calm (19:00 - 05:59): Low-caffeine Floral/Herbal Tea & Dessert Pastries
            if (isTeaOrFruit && !isStrongEspresso) return 0.97;
            if (isPastry) return 0.91;
            if (isStrongEspresso) return 0.48; // Penalize heavy caffeine late at night
            return 0.70;
        }
    }

    private double[] computeTargetSensoryVector(
            Map<Long, Double> targetProfile,
            Map<Long, TasteMatchResultDto> sensoryMap,
            int hour) {
        if (!targetProfile.isEmpty() && !sensoryMap.isEmpty()) {
            double[] sum = new double[5];
            double wSum = 0.0;
            for (Map.Entry<Long, Double> e : targetProfile.entrySet()) {
                TasteMatchResultDto sm = sensoryMap.get(e.getKey());
                if (sm != null) {
                    double w = Math.max(0.5, e.getValue());
                    sum[0] += sm.getAcidity() * w;
                    sum[1] += sm.getBody() * w;
                    sum[2] += sm.getSweetness() * w;
                    sum[3] += sm.getBitterness() * w;
                    sum[4] += sm.getAroma() * w;
                    wSum += w;
                }
            }
            if (wSum > 0) {
                for (int i = 0; i < 5; i++) sum[i] /= wSum;
                return sum;
            }
        }
        // Circadian default sensory target vector [acidity, body, sweetness, bitterness, aroma]
        if (hour >= 6 && hour <= 10) return new double[]{2.4, 4.5, 3.6, 3.9, 4.4};
        if (hour >= 11 && hour <= 14) return new double[]{4.4, 2.7, 4.2, 1.6, 4.8};
        if (hour >= 15 && hour <= 18) return new double[]{3.8, 3.2, 4.5, 1.8, 4.7};
        return new double[]{2.6, 2.8, 4.6, 1.1, 4.9};
    }

    private static String resolveCircadianWindowLabel(int hour) {
        if (hour >= 6 && hour <= 10) return "MORNING_ENERGIZE (06:00 - 10:59)";
        if (hour >= 11 && hour <= 14) return "MIDDAY_REFRESH (11:00 - 14:59)";
        if (hour >= 15 && hour <= 18) return "AFTERNOON_ARTISAN_BREAK (15:00 - 18:59)";
        return "EVENING_SERENITY_LOUNGE (19:00 - 05:59)";
    }

    private static String buildExplainableReason(Product p, String window, boolean repeatFavorite) {
        if (repeatFavorite) {
            return "Món quen thuộc hợp gu vị giác của bạn, tối ưu cho khung giờ " + window + ".";
        }
        if (window.startsWith("MORNING")) {
            return "Chiết xuất đậm mượt giàu năng lượng khởi đầu ngày mới tỉnh táo.";
        }
        if (window.startsWith("MIDDAY")) {
            return "Tầng hương thanh mát giải nhiệt buổi trưa và cân bằng vị giác.";
        }
        if (window.startsWith("AFTERNOON")) {
            return "Hài hòa tinh tế cho giờ thưởng trà, cà phê thủ công và bánh nướng buổi chiều.";
        }
        return "Êm dịu nhẹ caffeine, lý tưởng để thư giãn không gian tối cùng âm nhạc.";
    }

    private static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na <= 1e-9 || nb <= 1e-9) return 0.0;
        return Math.max(0.0, Math.min(1.0, dot / (Math.sqrt(na) * Math.sqrt(nb))));
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.dto.response.ProductReviewSummaryDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Review;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.ReviewRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ReviewServiceImpl implements ReviewService {

    private static final double BAYESIAN_PRIOR_STRENGTH = 4.0;
    private static final double BAYESIAN_PRIOR_MEAN = 4.65; // Specialty coffee storewide prior
    private static final double WILSON_Z_95 = 1.96;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired(required = false)
    private com.utecoffe.repository.OrderItemRepository orderItemRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional
    public Review addReview(ReviewRequest request, Long userId) {
        if (request == null || request.getProductId() == null) {
            throw new IllegalArgumentException("Thông tin sản phẩm đánh giá không hợp lệ");
        }
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException("Điểm đánh giá phải nằm trong khoảng từ 1 đến 5 sao");
        }
        User user = (userId != null) ? userRepository.findById(userId).orElse(null) : null;
        if (user == null) {
            throw new IllegalArgumentException("Vui long dang nhap de gui danh gia mon");
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Sản phẩm không tồn tại: " + request.getProductId()));

        Order order = null;
        if (request.getOrderId() != null) {
            order = orderRepository.findById(request.getOrderId())
                    .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại: " + request.getOrderId()));
            if (order.getUser() == null || !Objects.equals(order.getUser().getId(), userId)) {
                throw new IllegalArgumentException("Bạn không thể gắn đánh giá vào đơn hàng không thuộc tài khoản của mình");
            }
            if (order.getStatus() != OrderStatus.COMPLETED) {
                throw new IllegalStateException("Chỉ đơn hàng đã hoàn thành mới có thể dùng để xác thực đánh giá mua hàng");
            }
            if (orderItemRepository != null && order.getId() != null) {
                List<com.utecoffe.entity.OrderItem> orderItems = orderItemRepository.findByOrderId(order.getId());
                boolean boughtThisProduct = orderItems != null && orderItems.stream()
                        .anyMatch(oi -> oi.getProduct() != null && Objects.equals(oi.getProduct().getId(), product.getId()));
                if (!boughtThisProduct) {
                    throw new IllegalArgumentException("Đơn hàng này không chứa món '" + product.getName() + "' nên không thể gắn nhãn Đã mua hàng");
                }
            }
        }

        // Prevent duplicate spam reviews on the same (user, product, order) tuple via indexed DB EXISTS check
        boolean alreadyReviewed = (request.getOrderId() != null)
                ? reviewRepository.existsByUserIdAndProductIdAndOrderId(userId, product.getId(), request.getOrderId())
                : reviewRepository.existsByUserIdAndProductIdAndOrderIsNull(userId, product.getId());
        if (alreadyReviewed) {
            throw new IllegalStateException("Bạn đã gửi đánh giá cho món này trên đơn hàng này rồi");
        }

        String sanitizedComment = request.getComment() != null
                ? request.getComment().replaceAll("<[^>]*>", "").trim()
                : "";
        if (sanitizedComment.length() > 1000) {
            sanitizedComment = sanitizedComment.substring(0, 1000);
        }

        Review review = Review.builder()
                .user(user)
                .product(product)
                .order(order)
                .rating(request.getRating())
                .comment(sanitizedComment)
                .isApproved(true)
                .build();

        return reviewRepository.save(review);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Review> getApprovedReviewsByProduct(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
        }
        return reviewRepository.findByProductIdAndIsApprovedTrueOrderByCreatedAtDesc(productId);
    }

    @Override
    public Double getProductAverageRating(Long productId) {
        List<Review> reviews = getApprovedReviewsByProduct(productId);
        if (reviews.isEmpty()) {
            return 5.0; // Default 5.0 for fresh products
        }
        double sum = 0;
        for (Review r : reviews) {
            int rating = r.getRating() != null ? Math.max(1, Math.min(5, r.getRating())) : 5;
            sum += rating;
        }
        return Math.round((sum / reviews.size()) * 10.0) / 10.0;
    }

    /**
     * Computes 95% Wilson Score Lower Bound on positive recommendation proportion pHat = pos / n.
     */
    public static double computeWilsonLowerBound(int positiveCount, int totalCount) {
        if (totalCount <= 0) return 0.0;
        double n = totalCount;
        double pHat = Math.max(0.0, Math.min(1.0, (double) positiveCount / n));
        double z2 = WILSON_Z_95 * WILSON_Z_95;
        double numerator = pHat + (z2 / (2.0 * n))
                - WILSON_Z_95 * Math.sqrt((pHat * (1.0 - pHat) + z2 / (4.0 * n)) / n);
        double denominator = 1.0 + (z2 / n);
        return Math.max(0.0, Math.round((numerator / denominator) * 1000.0) / 10.0);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductReviewSummaryDto getProductReviewSummary(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
        }
        Product product = productRepository.findById(productId).orElse(null);
        String productName = (product != null) ? product.getName() : "Sản Phẩm UTECoffe #" + productId;

        List<Review> reviews = getApprovedReviewsByProduct(productId);
        Map<Integer, Integer> starMap = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) {
            starMap.put(i, 0);
        }

        if (reviews.isEmpty()) {
            return ProductReviewSummaryDto.builder()
                    .productId(productId)
                    .productName(productName)
                    .averageRating(5.0)
                    .totalReviews(0)
                    .starBreakdown(starMap)
                    .fiveStarPercent(100.0)
                    .recommendationRatePercent(100.0)
                    .verifiedPurchaseCount(0)
                    .bayesianWeightedRating(Math.round(BAYESIAN_PRIOR_MEAN * 100.0) / 100.0)
                    .wilsonLowerBoundScore(0.0)
                    .ratingConsistencyIndex(100.0)
                    .sentimentVerdict("Món mới tinh hoa đang sẵn sàng đón nhận những cảm nhận cupping đầu tiên từ quý khách.")
                    .highlightedFlavorNotes(List.of("Hương Hoa Trắng", "Hậu Vị Ngọt Sâu", "Hạt Rang Mộc Cầu Đất"))
                    .build();
        }

        double sum = 0.0;
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        int verifiedCount = 0;
        int recCount = 0;

        Set<String> detectedNotes = new LinkedHashSet<>();

        for (Review r : reviews) {
            int rating = Math.max(1, Math.min(5, (r.getRating() != null ? r.getRating() : 5)));
            boolean verified = (r.getOrder() != null);
            double trustWeight = verified ? 1.35 : 1.0; // Verified purchase reviews carry 35% higher Bayesian weight

            sum += rating;
            weightedSum += rating * trustWeight;
            weightTotal += trustWeight;
            starMap.put(rating, starMap.getOrDefault(rating, 0) + 1);

            if (rating >= 4) recCount++;
            if (verified) verifiedCount++;

            if (r.getComment() != null) {
                String c = r.getComment().toLowerCase(Locale.ROOT);
                if (c.contains("thơm") || c.contains("aroma")) detectedNotes.add("Hương Thơm Nồng Nàn");
                if (c.contains("chua") || c.contains("thanh")) detectedNotes.add("Độ Chua Thanh Tự Nhiên");
                if (c.contains("ngọt") || c.contains("hậu")) detectedNotes.add("Ngọt Hậu Sâu Lắng");
                if (c.contains("đậm") || c.contains("body")) detectedNotes.add("Thể Chất Dày Dặn");
                if (c.contains("cam") || c.contains("hoa") || c.contains("quả")) detectedNotes.add("Nốt Hương Trái Cây Tươi Mới");
                if (c.contains("béo") || c.contains("ngậy") || c.contains("sữa")) detectedNotes.add("Vị Sữa Mịn Mượt");
            }
        }

        if (detectedNotes.isEmpty()) {
            detectedNotes.add("Rang Mộc Thủ Công");
            detectedNotes.add("Cà Phê Đặc Sản 85+ SCA");
        }

        int total = reviews.size();
        double avg = Math.round((sum / total) * 10.0) / 10.0;
        double fiveStarPct = Math.round(((double) starMap.get(5) / total) * 1000.0) / 10.0;
        double recPct = Math.round(((double) recCount / total) * 1000.0) / 10.0;

        // Empirical Bayes shrinkage rating + Wilson lower bound + Normalized Shannon Entropy consistency
        double bayesianRating = (BAYESIAN_PRIOR_STRENGTH * BAYESIAN_PRIOR_MEAN + weightedSum)
                / (BAYESIAN_PRIOR_STRENGTH + weightTotal);
        bayesianRating = Math.round(bayesianRating * 100.0) / 100.0;

        double wilsonLb = computeWilsonLowerBound(recCount, total);

        double entropy = 0.0;
        for (int count : starMap.values()) {
            if (count > 0) {
                double p = (double) count / total;
                entropy -= p * Math.log(p);
            }
        }
        double maxEntropy = Math.log(5.0); // Uniform split across 1..5 stars (polarized/inconsistent)
        double consistencyIndex = Math.round((1.0 - (entropy / maxEntropy)) * 1000.0) / 10.0;

        String verdict;
        if (avg >= 4.7) {
            verdict = "Được khách hàng đặc biệt khen ngợi về hương vị nguyên bản và chất lượng mẻ rang thủ công.";
        } else if (avg >= 4.0) {
            verdict = "Được đánh giá tích cực với độ cân bằng hương vị hài hòa và hậu vị dễ chịu.";
        } else {
            verdict = "Hương vị cá tính, đang tiếp tục được nghệ nhân roaster tinh chỉnh hồ sơ rang.";
        }

        return ProductReviewSummaryDto.builder()
                .productId(productId)
                .productName(productName)
                .averageRating(avg)
                .totalReviews(total)
                .starBreakdown(starMap)
                .fiveStarPercent(fiveStarPct)
                .recommendationRatePercent(recPct)
                .verifiedPurchaseCount(verifiedCount)
                .bayesianWeightedRating(bayesianRating)
                .wilsonLowerBoundScore(wilsonLb)
                .ratingConsistencyIndex(consistencyIndex)
                .sentimentVerdict(verdict)
                .highlightedFlavorNotes(new ArrayList<>(detectedNotes))
                .build();
    }
}

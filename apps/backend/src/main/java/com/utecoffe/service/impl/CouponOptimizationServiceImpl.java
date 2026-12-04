package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CouponKnapsackResultDto;
import com.utecoffe.entity.Coupon;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Order;
import com.utecoffe.enums.LoyaltyTier;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.CouponRepository;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.UserCouponRepository;
import com.utecoffe.service.CouponOptimizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Coupon Optimization via Group-Constrained 0/1 Knapsack Dynamic Programming.
 *
 * Partitions eligible vouchers into mutually exclusive promotion groups:
 *  - Group 0 (PRIMARY_ORDER): core percentage / fixed cart discounts (at most 1 chosen)
 *  - Group 1 (SHIPPING_SUBSIDY): FREESHIP / SHIP_* delivery fee waivers (at most 1 chosen, stackable with Group 0)
 *  - Group 2 (LOYALTY_BONUS): BONUS_* / TOPPING_* member perks (at most 1 chosen, stackable with Groups 0 & 1)
 *
 * Uses exact Multiple-Choice 0/1 Knapsack DP over quantized 1,000-VND budget units
 * so total discount never exceeds payable value while maximizing real customer savings.
 */
@Service
public class CouponOptimizationServiceImpl implements CouponOptimizationService {

    private static final Logger log = LoggerFactory.getLogger(CouponOptimizationServiceImpl.class);
    private static final long UNIT_VND = 1_000L;

    private final CouponRepository couponRepository;

    @Autowired(required = false)
    private OrderRepository orderRepository;

    @Autowired(required = false)
    private UserCouponRepository userCouponRepository;

    @Autowired(required = false)
    private LoyaltyCardRepository loyaltyCardRepository;

    @Autowired
    public CouponOptimizationServiceImpl(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public CouponKnapsackResultDto findOptimalCouponCombination(BigDecimal cartSubtotal, List<String> availableCouponCodes) {
        return findOptimalCouponCombinationForUser(cartSubtotal, BigDecimal.ZERO, availableCouponCodes, null);
    }

    @Override
    @Transactional(readOnly = true)
    public CouponKnapsackResultDto findOptimalCouponCombinationForUser(
            BigDecimal cartSubtotal,
            BigDecimal shippingFee,
            List<String> availableCouponCodes,
            Long userId) {

        BigDecimal safeSubtotal = cartSubtotal != null ? cartSubtotal : BigDecimal.ZERO;
        BigDecimal safeShipping = shippingFee != null && shippingFee.signum() > 0 ? shippingFee : BigDecimal.ZERO;

        if (safeSubtotal.compareTo(BigDecimal.ZERO) <= 0 || availableCouponCodes == null || availableCouponCodes.isEmpty()) {
            return new CouponKnapsackResultDto(
                    safeSubtotal,
                    BigDecimal.ZERO,
                    safeSubtotal,
                    Collections.emptyList(),
                    Collections.emptyList(),
                    "Không có mã giảm giá khả dụng",
                    0.0
            );
        }

        LocalDateTime now = LocalDateTime.now();
        Set<String> deduplicatedCodes = new LinkedHashSet<>();
        for (String raw : availableCouponCodes) {
            if (raw != null && !raw.isBlank()) {
                deduplicatedCodes.add(raw.trim().toUpperCase(Locale.ROOT));
            }
        }

        LoyaltyTier cachedTier = null;
        if (userId != null && loyaltyCardRepository != null) {
            cachedTier = loyaltyCardRepository.findByUserId(userId)
                    .map(LoyaltyCard::getTier)
                    .orElse(LoyaltyTier.BRONZE);
        }

        List<Coupon> loadedCoupons = preloadCouponsByCodes(deduplicatedCodes);
        List<Coupon> eligibleCoupons = new ArrayList<>();
        for (Coupon c : loadedCoupons) {
            if (!isEligibleForUser(c, safeSubtotal, now, userId, cachedTier)) continue;
            eligibleCoupons.add(c);
        }

        if (eligibleCoupons.isEmpty()) {
            return new CouponKnapsackResultDto(
                    safeSubtotal,
                    BigDecimal.ZERO,
                    safeSubtotal,
                    Collections.emptyList(),
                    Collections.emptyList(),
                    "Đơn hàng chưa đạt điều kiện áp dụng của các voucher trong ví",
                    0.0
            );
        }

        // Group coupons into Multiple-Choice Knapsack classes:
        // Group 0 = Primary cart discount, Group 1 = Shipping voucher, Group 2 = Loyalty/Topping bonus
        List<List<ScoredVoucher>> groups = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        BigDecimal maxBudget = safeSubtotal.add(safeShipping);

        for (Coupon c : eligibleCoupons) {
            String upper = c.getCode() != null ? c.getCode().toUpperCase(Locale.ROOT) : "";
            int groupIdx = classifyVoucherGroup(upper);
            BigDecimal rawDiscount;
            if (groupIdx == 1) {
                if (safeShipping.signum() <= 0) {
                    rawDiscount = BigDecimal.ZERO;
                } else {
                    BigDecimal computed = OrderServiceImpl.computeCouponDiscount(c, maxBudget);
                    rawDiscount = computed.signum() > 0 ? computed.min(safeShipping) : safeShipping;
                }
            } else {
                rawDiscount = OrderServiceImpl.computeCouponDiscount(c, safeSubtotal);
            }
            if (rawDiscount.signum() > 0) {
                groups.get(groupIdx).add(new ScoredVoucher(c, rawDiscount));
            }
        }

        // Multiple-Choice 0/1 Knapsack DP over capacity W = ceil(maxBudget / 1000 VND)
        int capacityUnits = (int) Math.min(50_000L, Math.max(1L,
                maxBudget.divide(BigDecimal.valueOf(UNIT_VND), 0, RoundingMode.CEILING).longValue()));

        BigDecimal[] dp = new BigDecimal[capacityUnits + 1];
        Arrays.fill(dp, BigDecimal.ZERO);
        @SuppressWarnings("unchecked")
        List<ScoredVoucher>[] chosenAt = new List[capacityUnits + 1];
        for (int w = 0; w <= capacityUnits; w++) {
            chosenAt[w] = Collections.emptyList();
        }

        for (List<ScoredVoucher> group : groups) {
            if (group.isEmpty()) continue;
            BigDecimal[] nextDp = Arrays.copyOf(dp, dp.length);
            @SuppressWarnings("unchecked")
            List<ScoredVoucher>[] nextChosen = Arrays.copyOf(chosenAt, chosenAt.length);

            for (int w = 0; w <= capacityUnits; w++) {
                for (ScoredVoucher sv : group) {
                    int weight = (int) Math.min(capacityUnits, Math.max(1L,
                            sv.discount.divide(BigDecimal.valueOf(UNIT_VND), 0, RoundingMode.CEILING).longValue()));
                    if (weight <= w) {
                        BigDecimal candidateVal = dp[w - weight].add(sv.discount).min(maxBudget);
                        if (candidateVal.compareTo(nextDp[w]) > 0) {
                            nextDp[w] = candidateVal;
                            List<ScoredVoucher> merged = new ArrayList<>(chosenAt[w - weight]);
                            merged.add(sv);
                            nextChosen[w] = merged;
                        }
                    } else if (w == capacityUnits) {
                        // Even if a single fixed voucher equals/caps at subtotal
                        BigDecimal cappedVal = sv.discount.min(maxBudget);
                        if (cappedVal.compareTo(nextDp[w]) > 0) {
                            nextDp[w] = cappedVal;
                            nextChosen[w] = List.of(sv);
                        }
                    }
                }
            }
            dp = nextDp;
            chosenAt = nextChosen;
        }

        BigDecimal maxDiscount = dp[capacityUnits].min(safeSubtotal.add(safeShipping));
        List<ScoredVoucher> winningSet = chosenAt[capacityUnits];

        // Cap net order payment cleanly
        BigDecimal finalPayment = safeSubtotal.add(safeShipping).subtract(maxDiscount).max(BigDecimal.ZERO);
        double savingsPct = safeSubtotal.signum() > 0
                ? (maxDiscount.divide(safeSubtotal, 4, RoundingMode.HALF_UP).doubleValue() * 100.0)
                : 0.0;

        List<String> codes = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        for (ScoredVoucher sv : winningSet) {
            codes.add(sv.coupon.getCode());
            titles.add(sv.coupon.getTitle());
        }

        String explanation = codes.size() > 1
                ? "Multiple-Choice 0/1 Knapsack DP: Kết hợp tối ưu đa tầng voucher (" + String.join(" + ", codes) + ")"
                : "0/1 Knapsack DP: Áp dụng voucher tối ưu mức tiết kiệm cao nhất (" + (codes.isEmpty() ? "" : codes.get(0)) + ")";

        return new CouponKnapsackResultDto(
                safeSubtotal,
                maxDiscount,
                finalPayment,
                codes,
                titles,
                explanation,
                Math.round(savingsPct * 100.0) / 100.0
        );
    }

    private int classifyVoucherGroup(String upperCode) {
        if (upperCode.startsWith("FREESHIP") || upperCode.startsWith("SHIP_")) {
            return 1;
        }
        if (upperCode.startsWith("BONUS_") || upperCode.startsWith("TOPPING_")) {
            return 2;
        }
        return 0;
    }

    private List<Coupon> preloadCouponsByCodes(Set<String> deduplicatedCodes) {
        if (deduplicatedCodes == null || deduplicatedCodes.isEmpty()) {
            return Collections.emptyList();
        }
        List<Coupon> batch = couponRepository.findByCodeIn(deduplicatedCodes);
        if (batch != null && !batch.isEmpty()) {
            return batch;
        }
        List<Coupon> fallback = new ArrayList<>();
        for (String code : deduplicatedCodes) {
            couponRepository.findByCode(code).ifPresent(fallback::add);
        }
        return fallback;
    }

    private boolean isEligibleForUser(Coupon c, BigDecimal subtotal, LocalDateTime now, Long userId, LoyaltyTier cachedTier) {
        if (c == null || !Boolean.TRUE.equals(c.getIsActive())) return false;
        if (c.getStartDate() != null && now.isBefore(c.getStartDate())) return false;
        if (c.getEndDate() != null && now.isAfter(c.getEndDate())) return false;
        if (c.getUsageLimit() != null && c.getUsedCount() != null && c.getUsedCount() >= c.getUsageLimit()) return false;

        BigDecimal minSpend = c.getMinOrderValue() != null ? c.getMinOrderValue() : BigDecimal.ZERO;
        if (subtotal.compareTo(minSpend) < 0) return false;

        String upper = c.getCode() != null ? c.getCode().toUpperCase(Locale.ROOT) : "";
        if (userId != null) {
            if ("UTE2026".equals(upper) && orderRepository != null) {
                List<Order> prior = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
                boolean hasRealOrder = prior != null && prior.stream()
                        .anyMatch(o -> o.getStatus() != OrderStatus.CANCELLED
                                && o.getSubtotal() != null && o.getSubtotal().signum() > 0);
                if (hasRealOrder) return false;
            }
            if (userCouponRepository != null && c.getId() != null) {
                if (userCouponRepository.countByUserIdAndCouponIdAndIsUsedTrue(userId, c.getId()) >= 1) {
                    return false;
                }
            }
            if (cachedTier != null
                    && (upper.startsWith("DIAMOND") || upper.startsWith("GOLD") || upper.startsWith("VIP_") || upper.startsWith("SILVER"))) {
                int rank = switch (cachedTier) {
                    case DIAMOND -> 4;
                    case GOLD -> 3;
                    case SILVER -> 2;
                    default -> 1;
                };
                if (upper.startsWith("DIAMOND") && rank < 4) return false;
                if ((upper.startsWith("GOLD") || upper.startsWith("VIP_")) && rank < 3) return false;
                if (upper.startsWith("SILVER") && rank < 2) return false;
            }
        }
        return true;
    }

    private record ScoredVoucher(Coupon coupon, BigDecimal discount) {}
}

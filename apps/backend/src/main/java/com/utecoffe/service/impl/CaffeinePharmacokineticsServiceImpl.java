package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CaffeinePharmacokineticsDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.CaffeinePharmacokineticsService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * Personalized Daily Caffeine Pharmacokinetics & Sleep-Safe Beverage Recommender.
 *
 * Models systemic caffeine kinetics via the 1-Compartment Oral First-Order Absorption & Elimination Bateman ODE:
 *   dA_gut/dt = -k_a * A_gut
 *   dM_sys/dt =  k_a * A_gut - k_e * M_sys
 * Closed-form solution for dose D_i ingested at t_i (bioavailability F = 0.99):
 *   M_i(t) = F * D_i * (k_a / (k_a - k_e)) * ( exp(-k_e * (t - t_i)) - exp(-k_a * (t - t_i)) ),  for t >= t_i.
 * Plasma concentration C(t) = M(t) / V_d (typical adult V_d ~ 42 L).
 *
 * Solves exact maximum safe additional dose D_max at current hour t_now such that
 *   M_existing(t_bed) + M_new(t_bed | D_max) <= M_sleep_threshold (50 mg adenosine A1/A2A clearance threshold).
 */
@Service
public class CaffeinePharmacokineticsServiceImpl implements CaffeinePharmacokineticsService {

    private static final double BIOAVAILABILITY_F = 0.99;
    private static final double ABSORPTION_KA_PER_HOUR = 2.77; // Gastric t_1/2_abs ~ 15 min -> ln(2)/0.25
    private static final double DEFAULT_HALF_LIFE_HOURS = 5.0; // Hepatic CYP1A2 adult mean half-life
    private static final double VOLUME_OF_DISTRIBUTION_L = 42.0; // 0.6 L/kg * 70 kg reference
    private static final double SLEEP_SAFE_BEDTIME_THRESHOLD_MG = 50.0;
    private static final double EFSA_DAILY_CEILING_MG = 400.0;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;

    public CaffeinePharmacokineticsServiceImpl(OrderRepository orderRepository,
                                               OrderItemRepository orderItemRepository,
                                               ProductRepository productRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
    }

    public record CaffeineDoseEvent(double hourOfDay, double doseMg) {}

    /**
     * Evaluates the Bateman oral absorption-elimination active systemic mass (mg) at elapsedDeltaHours >= 0.
     */
    public static double computeBatemanActiveMassMg(double doseMg, double elapsedDeltaHours, double ka, double ke) {
        if (doseMg <= 0.0 || elapsedDeltaHours <= 0.0) {
            return 0.0;
        }
        if (Math.abs(ka - ke) < 1e-6) {
            return BIOAVAILABILITY_F * doseMg * ka * elapsedDeltaHours * Math.exp(-ke * elapsedDeltaHours);
        }
        double factor = (BIOAVAILABILITY_F * doseMg * ka) / (ka - ke);
        double active = factor * (Math.exp(-ke * elapsedDeltaHours) - Math.exp(-ka * elapsedDeltaHours));
        return Math.max(0.0, active);
    }

    /**
     * Closed-form maximum additional oral caffeine dose (mg) at currentHour so bedtime active mass <= thresholdMg
     * AND cumulative daily intake <= EFSA 400 mg ceiling.
     */
    public static double computeMaxSleepSafeAdditionalDoseMg(double existingBedtimeResidualMg,
                                                             double consumedTodayMg,
                                                             double hoursUntilBedtime,
                                                             double ka,
                                                             double ke,
                                                             double bedtimeThresholdMg) {
        double efsaRemaining = Math.max(0.0, EFSA_DAILY_CEILING_MG - consumedTodayMg);
        if (existingBedtimeResidualMg >= bedtimeThresholdMg) {
            return 0.0;
        }
        double headroomAtBedtime = bedtimeThresholdMg - existingBedtimeResidualMg;
        double unitDoseResidual = computeBatemanActiveMassMg(1.0, Math.max(0.25, hoursUntilBedtime), ka, ke);
        if (unitDoseResidual <= 1e-6) {
            return efsaRemaining;
        }
        return Math.max(0.0, Math.min(efsaRemaining, headroomAtBedtime / unitDoseResidual));
    }

    @Override
    public CaffeinePharmacokineticsDto analyzeCaffeineProfileAndRecommend(Long userId,
                                                                          Integer currentHourOverride,
                                                                          Integer targetBedtimeHour,
                                                                          Double halfLifeHours) {
        double tHalf = (halfLifeHours != null && halfLifeHours >= 2.0 && halfLifeHours <= 12.0)
                ? halfLifeHours
                : DEFAULT_HALF_LIFE_HOURS;
        double ke = Math.log(2.0) / tHalf;
        int nowHour = currentHourOverride != null
                ? Math.max(0, Math.min(23, currentHourOverride))
                : LocalTime.now().getHour();
        int bedHour = targetBedtimeHour != null
                ? Math.max(19, Math.min(26, targetBedtimeHour))
                : 23;
        double effectiveBedHour = bedHour <= nowHour ? bedHour + 24.0 : bedHour;

        List<CaffeineDoseEvent> dosesToday = extractTodayCaffeineDoses(userId, nowHour);
        double totalConsumedMg = dosesToday.stream().mapToDouble(CaffeineDoseEvent::doseMg).sum();

        List<CaffeinePharmacokineticsDto.HourlyPlasmaPoint> curve = new ArrayList<>();
        for (int h = 6; h <= 24; h++) {
            double activeMg = 0.0;
            for (CaffeineDoseEvent ev : dosesToday) {
                if (h >= ev.hourOfDay()) {
                    activeMg += computeBatemanActiveMassMg(ev.doseMg(), h - ev.hourOfDay(), ABSORPTION_KA_PER_HOUR, ke);
                }
            }
            double plasmaMgL = activeMg / VOLUME_OF_DISTRIBUTION_L;
            String zone = activeMg > 180 ? "PEAK_FOCUS (Tỉnh táo cao độ)"
                    : activeMg >= 50 ? "OPTIMAL_ALERTNESS (Tập trung êm dịu)"
                    : "SLEEP_READY (Sẵn sàng giấc ngủ sâu)";
            curve.add(CaffeinePharmacokineticsDto.HourlyPlasmaPoint.builder()
                    .hourOfDay(h % 24)
                    .timeLabel(String.format("%02d:00", h % 24))
                    .activeSystemicMg(round1(activeMg))
                    .plasmaConcentrationMgPerL(round2(plasmaMgL))
                    .zone(zone)
                    .build());
        }

        double currentActiveMg = 0.0;
        double bedtimeResidualMg = 0.0;
        for (CaffeineDoseEvent ev : dosesToday) {
            if (nowHour >= ev.hourOfDay()) {
                currentActiveMg += computeBatemanActiveMassMg(ev.doseMg(), Math.max(0.25, nowHour - ev.hourOfDay()), ABSORPTION_KA_PER_HOUR, ke);
            }
            bedtimeResidualMg += computeBatemanActiveMassMg(ev.doseMg(), Math.max(0.25, effectiveBedHour - ev.hourOfDay()), ABSORPTION_KA_PER_HOUR, ke);
        }

        double hoursUntilBed = Math.max(0.5, effectiveBedHour - nowHour);
        double safeBudgetMg = computeMaxSleepSafeAdditionalDoseMg(
                bedtimeResidualMg, totalConsumedMg, hoursUntilBed,
                ABSORPTION_KA_PER_HOUR, ke, SLEEP_SAFE_BEDTIME_THRESHOLD_MG);

        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        List<CaffeinePharmacokineticsDto.SleepSafeBeverageOption> options = new ArrayList<>();
        if (products != null) {
            for (Product p : products) {
                if (p == null) continue;
                double estCaf = estimateBeverageCaffeineMg(p, null);
                double addedAtBed = computeBatemanActiveMassMg(estCaf, hoursUntilBed, ABSORPTION_KA_PER_HOUR, ke);
                double projBedMg = bedtimeResidualMg + addedAtBed;
                boolean sleepSafe = projBedMg <= SLEEP_SAFE_BEDTIME_THRESHOLD_MG
                        && (totalConsumedMg + estCaf) <= EFSA_DAILY_CEILING_MG;

                // Prefer energizing drinks in morning when budget is high, low/zero-caffeine herbal/pastry near bedtime
                double targetIdealCaf = Math.min(160.0, safeBudgetMg * 0.75);
                double fit = 100.0 - Math.min(80.0, Math.abs(estCaf - targetIdealCaf) * 0.40);
                if (!sleepSafe) fit -= 45.0;
                if (Boolean.TRUE.equals(p.getIsFeatured())) fit += 5.0;

                String badge = sleepSafe
                        ? (estCaf <= 15.0 ? "🌿 Zero/Low-Caf An Giấc" : "✅ Đạt Chuẩn Dược Động Học Giấc Ngủ")
                        : "⚠️ Có thể gây khó ngủ lúc " + String.format("%02d:00", bedHour % 24);

                options.add(CaffeinePharmacokineticsDto.SleepSafeBeverageOption.builder()
                        .productId(p.getId())
                        .productName(p.getName())
                        .basePriceVnd(p.getBasePrice())
                        .estimatedCaffeineMg(round1(estCaf))
                        .projectedBedtimeMgIfConsumedNow(round1(projBedMg))
                        .sleepSafeVerified(sleepSafe)
                        .compositeScore(round1(Math.max(0.0, Math.min(100.0, fit))))
                        .recommendationBadge(badge)
                        .build());
            }
        }
        options.sort(Comparator.comparing(CaffeinePharmacokineticsDto.SleepSafeBeverageOption::isSleepSafeVerified).reversed()
                .thenComparing(Comparator.comparingDouble(CaffeinePharmacokineticsDto.SleepSafeBeverageOption::getCompositeScore).reversed()));
        if (options.size() > 6) {
            options = new ArrayList<>(options.subList(0, 6));
        }

        String state = currentActiveMg >= 160 ? "HIGH_ADENOSINE_BLOCKADE"
                : currentActiveMg >= 50 ? "THERAPEUTIC_FOCUS_WINDOW"
                : "LOW_BASELINE_CLEARANCE";
        String advisory = safeBudgetMg >= 100
                ? String.format("Ngân sách Caffeine an toàn còn %.0f mg — Quý khách có thể thưởng thức trọn vẹn Espresso, Pour-Over hoặc Cold Brew mà vẫn ngủ sâu lúc %02d:00.", safeBudgetMg, bedHour % 24)
                : (safeBudgetMg >= 25
                ? String.format("Ngân sách Caffeine tối ưu trước giờ ngủ còn %.0f mg — Khuyến nghị chọn Trà Oolong thanh nhẹ, Matcha hoặc Cacao.", safeBudgetMg)
                : String.format("Lượng Caffeine dự kiến lúc %02d:00 đã chạm %.0f mg — Khuyến nghị dùng Trà Thảo Mộc Hoa Cúc/Sen Vàng hoặc Bánh Nghệ Nhân không Caffeine.", bedHour % 24, bedtimeResidualMg));

        return CaffeinePharmacokineticsDto.builder()
                .algorithm("Bateman 1-Compartment Oral Absorption-Elimination ODE + CYP1A2 Half-Life Sleep-Safe Optimizer")
                .userId(userId)
                .cyp1a2HalfLifeHours(tHalf)
                .absorptionRateKaPerHour(ABSORPTION_KA_PER_HOUR)
                .eliminationRateKePerHour(round2(ke))
                .targetBedtimeHour(bedHour % 24)
                .maxSleepSafeBedtimeThresholdMg(SLEEP_SAFE_BEDTIME_THRESHOLD_MG)
                .totalConsumedTodayMg(round1(totalConsumedMg))
                .currentActiveSystemicCaffeineMg(round1(currentActiveMg))
                .projectedBedtimeResidualMg(round1(bedtimeResidualMg))
                .remainingSleepSafeCaffeineBudgetMg(round1(safeBudgetMg))
                .physiologicalState(state)
                .sleepHygieneAdvisory(advisory)
                .circadianCurve(curve)
                .recommendedBeverages(options)
                .build();
    }

    private List<CaffeineDoseEvent> extractTodayCaffeineDoses(Long userId, int nowHour) {
        List<CaffeineDoseEvent> events = new ArrayList<>();
        if (userId != null && orderRepository != null && orderItemRepository != null) {
            LocalDate today = LocalDate.now();
            List<Order> userOrders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
            if (userOrders != null) {
                for (Order o : userOrders) {
                    if (o == null || o.getStatus() == OrderStatus.CANCELLED || o.getCreatedAt() == null) continue;
                    if (!o.getCreatedAt().toLocalDate().equals(today)) continue;
                    double orderHour = o.getCreatedAt().getHour() + (o.getCreatedAt().getMinute() / 60.0);
                    List<OrderItem> items = orderItemRepository.findByOrderId(o.getId());
                    if (items != null) {
                        for (OrderItem oi : items) {
                            if (oi == null || oi.getProduct() == null) continue;
                            int qty = oi.getQuantity() != null ? Math.max(1, oi.getQuantity()) : 1;
                            double mg = estimateBeverageCaffeineMg(oi.getProduct(), oi.getProductSize()) * qty;
                            if (mg > 0) {
                                events.add(new CaffeineDoseEvent(Math.min(nowHour, orderHour), mg));
                            }
                        }
                    }
                }
            }
        }
        // Demo morning espresso baseline if guest or no orders placed yet today and past 8:30 AM
        if (events.isEmpty() && userId == null && nowHour >= 9) {
            events.add(new CaffeineDoseEvent(8.5, 115.0));
        }
        return events;
    }

    public static double estimateBeverageCaffeineMg(Product p, com.utecoffe.entity.ProductSize productSize) {
        String name = p != null && p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";
        String cat = (p != null && p.getCategory() != null && p.getCategory().getSlug() != null)
                ? p.getCategory().getSlug().toLowerCase(Locale.ROOT) : "";

        double baseMg;
        if (cat.contains("banh") || name.contains("croissant") || name.contains("cheesecake") || name.contains("bánh")) {
            baseMg = 0.0;
        } else if (name.contains("hoa cúc") || name.contains("thảo mộc") || name.contains("trái cây") || name.contains("sen vàng")) {
            baseMg = 12.0;
        } else if (name.contains("cold brew")) {
            baseMg = 185.0;
        } else if (name.contains("phin") || name.contains("đen đá") || name.contains("bạc xỉu")) {
            baseMg = 145.0;
        } else if (name.contains("pour over") || name.contains("v60") || name.contains("geisha") || name.contains("ethiopia")) {
            baseMg = 135.0;
        } else if (name.contains("espresso") || name.contains("americano") || name.contains("latte") || name.contains("cappuccino")) {
            baseMg = 125.0;
        } else if (name.contains("matcha") || name.contains("oolong") || cat.contains("tra")) {
            baseMg = 48.0;
        } else {
            baseMg = 95.0;
        }

        double sizeMult = InventoryServiceImpl.resolveSizeVolumeMultiplier(productSize).doubleValue();
        return baseMg * sizeMult;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

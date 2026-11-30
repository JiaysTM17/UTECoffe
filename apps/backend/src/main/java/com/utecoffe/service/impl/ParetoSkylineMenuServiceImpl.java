package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ParetoSkylineMenuDto;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.ParetoSkylineMenuService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Multi-Objective Pareto Dominance Skyline Frontier & NSGA-II Crowding Distance Evaluator.
 *
 * Identifies strictly non-dominated menu items across 3 maximizing objectives:
 *   f_1 = Unit Contribution Margin (VND)
 *   f_2 = Order Demand Velocity Score
 *   f_3 = Barista Prep Speed Score
 * ranking Skyline champions by boundary spread & crowding diversity.
 */
@Service
public class ParetoSkylineMenuServiceImpl implements ParetoSkylineMenuService {

    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;

    public ParetoSkylineMenuServiceImpl(ProductRepository productRepository,
                                        OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public record ObjectivePoint(Long id, String name, double f1Margin, double f2Velocity, double f3Speed) {}

    public record SkylineOutcome(boolean[] nonDominated, double[] crowdingDistance) {}

    public static SkylineOutcome solveParetoSkylineAndCrowding(List<ObjectivePoint> points) {
        int n = points != null ? points.size() : 0;
        boolean[] nd = new boolean[n];
        double[] crowd = new double[n];
        if (n == 0) return new SkylineOutcome(nd, crowd);

        Arrays.fill(nd, true);
        for (int i = 0; i < n; i++) {
            ObjectivePoint a = points.get(i);
            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                ObjectivePoint b = points.get(j);
                boolean geAll = b.f1Margin() >= a.f1Margin() - 1e-9
                        && b.f2Velocity() >= a.f2Velocity() - 1e-9
                        && b.f3Speed() >= a.f3Speed() - 1e-9;
                boolean gtOne = b.f1Margin() > a.f1Margin() + 1e-9
                        || b.f2Velocity() > a.f2Velocity() + 1e-9
                        || b.f3Speed() > a.f3Speed() + 1e-9;
                if (geAll && gtOne) {
                    nd[i] = false;
                    break;
                }
            }
        }

        List<Integer> frontIndices = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (nd[i]) frontIndices.add(i);
        }

        int m = frontIndices.size();
        if (m <= 2) {
            for (int idx : frontIndices) crowd[idx] = 10.0; // extreme boundary anchors
            return new SkylineOutcome(nd, crowd);
        }

        // Compute normalized crowding distance across 3 objectives
        for (int obj = 0; obj < 3; obj++) {
            final int dim = obj;
            frontIndices.sort(Comparator.comparingDouble(idx -> getObj(points.get(idx), dim)));
            double minVal = getObj(points.get(frontIndices.get(0)), dim);
            double maxVal = getObj(points.get(frontIndices.get(m - 1)), dim);
            crowd[frontIndices.get(0)] += 5.0;
            crowd[frontIndices.get(m - 1)] += 5.0;
            double span = Math.max(1e-6, maxVal - minVal);
            for (int k = 1; k < m - 1; k++) {
                double prev = getObj(points.get(frontIndices.get(k - 1)), dim);
                double next = getObj(points.get(frontIndices.get(k + 1)), dim);
                crowd[frontIndices.get(k)] += (next - prev) / span;
            }
        }
        return new SkylineOutcome(nd, crowd);
    }

    private static double getObj(ObjectivePoint p, int dim) {
        return switch (dim) {
            case 0 -> p.f1Margin();
            case 1 -> p.f2Velocity();
            default -> p.f3Speed();
        };
    }

    @Override
    public ParetoSkylineMenuDto computeParetoMenuFrontier() {
        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        if (products == null || products.size() < 3) {
            products = List.of(
                    Product.builder().id(1L).name("Cà Phê Muối Hoàng Gia").basePrice(BigDecimal.valueOf(55_000)).isFeatured(true).build(),
                    Product.builder().id(2L).name("Cold Brew Cam Vàng").basePrice(BigDecimal.valueOf(59_000)).isFeatured(true).build(),
                    Product.builder().id(3L).name("Americano Đá Express").basePrice(BigDecimal.valueOf(42_000)).isFeatured(false).build(),
                    Product.builder().id(4L).name("Matcha Ceremonial Latte").basePrice(BigDecimal.valueOf(65_000)).isFeatured(false).build()
            );
        }

        Map<Long, Integer> volMap = new HashMap<>();
        if (orderItemRepository != null) {
            List<OrderItem> items = orderItemRepository.findAll();
            if (items != null) {
                for (OrderItem oi : items) {
                    if (oi == null || oi.getProduct() == null || oi.getProduct().getId() == null) continue;
                    if (oi.getOrder() != null && oi.getOrder().getStatus() == OrderStatus.CANCELLED) continue;
                    volMap.merge(oi.getProduct().getId(), oi.getQuantity() != null ? oi.getQuantity() : 1, Integer::sum);
                }
            }
        }

        List<ObjectivePoint> pts = new ArrayList<>();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            double margin = (p.getBasePrice() != null ? p.getBasePrice().doubleValue() : 50_000.0) * 0.60;
            int vel = volMap.getOrDefault(p.getId(), Boolean.TRUE.equals(p.getIsFeatured()) ? 85 : 42 + (i * 7 % 35));
            String nm = p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";
            int speed = nm.contains("americano") || nm.contains("cold brew") || nm.contains("trà") ? 92
                    : (nm.contains("pour") ? 45 : 74);
            pts.add(new ObjectivePoint(p.getId(), p.getName(), margin, vel, speed));
        }

        SkylineOutcome res = solveParetoSkylineAndCrowding(pts);
        List<ParetoSkylineMenuDto.SkylineMenuItem> items = new ArrayList<>();
        int paretoCount = 0;
        for (int i = 0; i < pts.size(); i++) {
            boolean nd = res.nonDominated()[i];
            if (nd) paretoCount++;
            ObjectivePoint pt = pts.get(i);
            String verdict = nd
                    ? "PARETO_SKYLINE_CHAMPION (Không bị món nào trội hơn đồng thời về biên lãi, tốc độ bán & thời gian ra ly)"
                    : "DOMINATED_CANDIDATE (Cần tối ưu giá vốn hoặc rút gọn thao tác pha chế)";
            items.add(ParetoSkylineMenuDto.SkylineMenuItem.builder()
                    .productId(pt.id())
                    .productName(pt.name())
                    .unitMarginVnd(BigDecimal.valueOf(Math.round(pt.f1Margin())))
                    .demandVelocityScore((int) pt.f2Velocity())
                    .prepSpeedScore((int) pt.f3Speed())
                    .crowdingDistance(Math.round(res.crowdingDistance()[i] * 100.0) / 100.0)
                    .paretoNonDominated(nd)
                    .merchandisingVerdict(verdict)
                    .build());
        }

        items.sort(Comparator.comparing(ParetoSkylineMenuDto.SkylineMenuItem::isParetoNonDominated).reversed()
                .thenComparing(Comparator.comparingDouble(ParetoSkylineMenuDto.SkylineMenuItem::getCrowdingDistance).reversed()));

        return ParetoSkylineMenuDto.builder()
                .algorithm("3D Multi-Objective Pareto Skyline Frontier & NSGA-II Crowding Distance")
                .itemsEvaluated(pts.size())
                .paretoOptimalCount(paretoCount)
                .dominatedItemsCount(pts.size() - paretoCount)
                .paretoFrontier(items)
                .build();
    }
}

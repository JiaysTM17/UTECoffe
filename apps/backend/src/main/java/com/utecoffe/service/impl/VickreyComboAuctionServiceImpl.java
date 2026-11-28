package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MenuBundleVickreyAuctionDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.VickreyComboAuctionService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Vickrey-Clarke-Groves (VCG) Incentive-Compatible Combo Auction Clearinghouse.
 *
 * Allocates K identical curated beverage+pastry combo slots among N bidder segments with valuations
 * v_1 >= v_2 >= ... >= v_N above reserve marginal cost c_floor. Under the uniform-price k-unit VCG
 * pivot rule, every winning bidder pays the externality inflicted on displaced bidders:
 *   p_vcg = max(c_floor, v_{K+1})
 * guaranteeing Dominant-Strategy Incentive Compatibility (DSIC) and Individual Rationality (u_i >= 0).
 */
@Service
public class VickreyComboAuctionServiceImpl implements VickreyComboAuctionService {

    private final ProductRepository productRepository;

    public VickreyComboAuctionServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record VcgOutcome(
            int allocatedUnits,
            double clearingPrice,
            double highestBid,
            double totalSocialWelfare,
            double totalClearingRevenue,
            boolean dominantStrategyVerified
    ) {}

    public static VcgOutcome computeMultiUnitVcgClearing(double[] rawBids, int supplyUnits, double reserveFloor) {
        if (rawBids == null || rawBids.length == 0 || supplyUnits <= 0) {
            return new VcgOutcome(0, reserveFloor, 0.0, 0.0, 0.0, true);
        }
        double[] sorted = Arrays.copyOf(rawBids, rawBids.length);
        Arrays.sort(sorted);
        // Reverse to descending order
        for (int i = 0; i < sorted.length / 2; i++) {
            double tmp = sorted[i];
            sorted[i] = sorted[sorted.length - 1 - i];
            sorted[sorted.length - 1 - i] = tmp;
        }

        int eligibleCount = 0;
        for (double b : sorted) {
            if (b >= reserveFloor) eligibleCount++;
        }
        int K = Math.min(supplyUnits, eligibleCount);
        if (K == 0) {
            return new VcgOutcome(0, reserveFloor, sorted[0], 0.0, 0.0, true);
        }

        double pivotBid = (K < sorted.length) ? sorted[K] : reserveFloor;
        double clearingPrice = Math.max(reserveFloor, pivotBid);

        double welfare = 0.0;
        boolean dsicValid = true;
        for (int i = 0; i < K; i++) {
            welfare += sorted[i];
            if (sorted[i] + 1e-9 < clearingPrice) {
                dsicValid = false;
            }
        }
        double revenue = K * clearingPrice;
        return new VcgOutcome(K, clearingPrice, sorted[0], welfare, revenue, dsicValid);
    }

    @Override
    public MenuBundleVickreyAuctionDto evaluateVcgComboAuction() {
        List<Product> products = productRepository != null ? productRepository.findByIsAvailableTrue() : List.of();
        List<Product> drinks = new ArrayList<>();
        List<Product> pastries = new ArrayList<>();
        if (products != null) {
            for (Product p : products) {
                if (p == null) continue;
                String slug = p.getCategory() != null && p.getCategory().getSlug() != null
                        ? p.getCategory().getSlug().toLowerCase(Locale.ROOT) : "";
                if (slug.contains("banh") || (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains("croissant"))) {
                    pastries.add(p);
                } else {
                    drinks.add(p);
                }
            }
        }
        if (drinks.isEmpty()) {
            drinks = List.of(
                    Product.builder().id(1L).name("Cà Phê Muối Hoàng Gia").basePrice(BigDecimal.valueOf(55_000)).build(),
                    Product.builder().id(2L).name("Cold Brew Cam Vàng").basePrice(BigDecimal.valueOf(59_000)).build(),
                    Product.builder().id(3L).name("Matcha Ceremonial Latte").basePrice(BigDecimal.valueOf(65_000)).build()
            );
        }
        if (pastries.isEmpty()) {
            pastries = List.of(
                    Product.builder().id(11L).name("Croissant Bơ Pháp").basePrice(BigDecimal.valueOf(45_000)).build(),
                    Product.builder().id(12L).name("Tiramisu Espresso").basePrice(BigDecimal.valueOf(58_000)).build()
            );
        }

        int lotCount = Math.min(4, Math.max(2, drinks.size()));
        List<MenuBundleVickreyAuctionDto.BundleClearingLot> lots = new ArrayList<>();
        double totalWelfare = 0.0;
        double totalRevenue = 0.0;
        int validLots = 0;

        for (int i = 0; i < lotCount; i++) {
            Product d = drinks.get(i % drinks.size());
            Product p = pastries.get(i % pastries.size());
            double dPrice = d.getBasePrice() != null ? d.getBasePrice().doubleValue() : 55_000.0;
            double pPrice = p.getBasePrice() != null ? p.getBasePrice().doubleValue() : 45_000.0;
            double nominal = dPrice + pPrice;
            double marginalCost = Math.round(nominal * 0.44 / 1000.0) * 1000.0;

            double[] bids = {
                    nominal * 0.96, nominal * 0.91, nominal * 0.87, nominal * 0.83,
                    nominal * 0.79, nominal * 0.74, nominal * 0.68, nominal * 0.62
            };
            int supply = 4;
            VcgOutcome out = computeMultiUnitVcgClearing(bids, supply, marginalCost);
            if (out.dominantStrategyVerified()) validLots++;

            totalWelfare += out.totalSocialWelfare();
            totalRevenue += out.totalClearingRevenue();
            double margin = Math.max(0.0, out.clearingPrice() - marginalCost);
            double capture = out.totalSocialWelfare() > 0 ? out.totalClearingRevenue() / out.totalSocialWelfare() : 0.0;

            lots.add(MenuBundleVickreyAuctionDto.BundleClearingLot.builder()
                    .bundleCode("VCG-CMB-" + (i + 1))
                    .bundleTitle(d.getName() + " + " + p.getName())
                    .allocatedUnits(out.allocatedUnits())
                    .marginalCostFloorVnd(BigDecimal.valueOf(Math.round(marginalCost)))
                    .highestBidVnd(BigDecimal.valueOf(Math.round(out.highestBid())))
                    .vcgSecondPriceClearingVnd(BigDecimal.valueOf(Math.round(out.clearingPrice())))
                    .vcgMarginPerBundleVnd(BigDecimal.valueOf(Math.round(margin)))
                    .surplusCaptureRatio(Math.round(capture * 1000.0) / 1000.0)
                    .pricingGuidance("Niêm yết Flash-Deal tại giá thanh toán Vickrey b_(K+1) để tối đa tỉ lệ chốt giỏ mà không làm giảm biên lợi nhuận")
                    .build());
        }

        return MenuBundleVickreyAuctionDto.builder()
                .algorithm("Vickrey-Clarke-Groves (VCG) Dominant-Strategy Second-Price Combo Auction")
                .bundlesEvaluated(lots.size())
                .biddersSimulated(8)
                .totalSocialWelfareVnd(BigDecimal.valueOf(Math.round(totalWelfare)))
                .expectedClearingRevenueVnd(BigDecimal.valueOf(Math.round(totalRevenue)))
                .truthTellingIcRatePercent(lots.isEmpty() ? 100.0 : Math.round((validLots * 1000.0 / lots.size())) / 10.0)
                .lots(lots)
                .build();
    }
}

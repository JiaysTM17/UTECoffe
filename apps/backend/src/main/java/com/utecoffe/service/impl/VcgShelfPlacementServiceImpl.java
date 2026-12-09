package com.utecoffe.service.impl;

import com.utecoffe.dto.response.VcgShelfAuctionDto;
import com.utecoffe.service.VcgShelfPlacementService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Vickrey-Clarke-Groves (VCG) Dominant-Strategy Incentive-Compatible Multi-Slot Position Auction
 * for Featured Farm Partners & Seasonal Beverage Shelf Placements.
 */
@Service
public class VcgShelfPlacementServiceImpl implements VcgShelfPlacementService {

    public record Bidder(String name, double valuePerImpressionVnd) {}
    public record Slot(String name, double ctrMultiplier) {}

    public record VcgOutcome(
            List<VcgShelfAuctionDto.SlotAllocation> allocations,
            double totalSocialWelfare,
            double totalVcgRevenue) {}

    public static VcgOutcome solveMultiSlotVcg(List<Bidder> bidders, List<Slot> slots) {
        List<Bidder> sortedBidders = new ArrayList<>(bidders);
        sortedBidders.sort(Comparator.comparingDouble(Bidder::valuePerImpressionVnd).reversed());

        List<Slot> sortedSlots = new ArrayList<>(slots);
        sortedSlots.sort(Comparator.comparingDouble(Slot::ctrMultiplier).reversed());

        int k = Math.min(sortedBidders.size(), sortedSlots.size());
        double totalWelfare = 0.0;
        for (int i = 0; i < k; i++) {
            totalWelfare += sortedBidders.get(i).valuePerImpressionVnd() * sortedSlots.get(i).ctrMultiplier();
        }

        List<VcgShelfAuctionDto.SlotAllocation> results = new ArrayList<>();
        double totalRevenue = 0.0;

        for (int i = 0; i < k; i++) {
            Bidder winner = sortedBidders.get(i);
            Slot assignedSlot = sortedSlots.get(i);
            double grossValue = winner.valuePerImpressionVnd() * assignedSlot.ctrMultiplier();

            // Welfare of everyone else IN the allocation WITH winner i present:
            double welfareOthersWithI = totalWelfare - grossValue;

            // Optimal welfare of everyone else when winner i is REMOVED (next bidders shift up one slot):
            double welfareOthersWithoutI = 0.0;
            for (int j = 0; j < sortedSlots.size(); j++) {
                // Skip winner i in bidder ranking -> bidder index shifted after i
                int bidderIdx = (j < i) ? j : j + 1;
                if (bidderIdx < sortedBidders.size()) {
                    welfareOthersWithoutI += sortedBidders.get(bidderIdx).valuePerImpressionVnd() * sortedSlots.get(j).ctrMultiplier();
                }
            }

            // VCG externality payment: damage imposed on all other bidders
            double vcgPayment = Math.max(0.0, welfareOthersWithoutI - welfareOthersWithI);
            totalRevenue += vcgPayment;

            results.add(VcgShelfAuctionDto.SlotAllocation.builder()
                    .slotName(assignedSlot.name())
                    .ctrWeight(assignedSlot.ctrMultiplier())
                    .winnerBidder(winner.name())
                    .truePerImpressionValueVnd(round2(winner.valuePerImpressionVnd()))
                    .expectedGrossValueVnd(round2(grossValue))
                    .vcgExternalityPaymentVnd(round2(vcgPayment))
                    .build());
        }

        return new VcgOutcome(results, round2(totalWelfare), round2(totalRevenue));
    }

    @Override
    public VcgShelfAuctionDto allocateSponsoredShelfVcg(String campaignWindow) {
        String safeWindow = (campaignWindow == null || campaignWindow.isBlank()) ? "Morning Peak Showcase" : campaignWindow.trim();

        List<Bidder> bidders = List.of(
                new Bidder("Cau Dat Reserve Honey Gesha", 1850.0),
                new Bidder("Uji Ceremonial Matcha Cloud", 1520.0),
                new Bidder("Oolong Cold-Foam Signature", 1290.0),
                new Bidder("Dalat Salted Caramel Croissant", 980.0),
                new Bidder("Arabica Cold-Brew Botanical Tonic", 740.0)
        );
        List<Slot> slots = List.of(
                new Slot("Slot 1: Hero Homepage Carousel", 10.0),
                new Slot("Slot 2: Barista Curated Banner", 6.5),
                new Slot("Slot 3: Checkout Cross-Sell Strip", 3.2)
        );

        VcgOutcome out = solveMultiSlotVcg(bidders, slots);

        return VcgShelfAuctionDto.builder()
                .campaignWindow(safeWindow)
                .algorithm("Vickrey-Clarke-Groves (VCG) Multi-Slot Externality Mechanism")
                .competingLotsCount(bidders.size())
                .slotCount(slots.size())
                .totalSocialWelfareVnd(out.totalSocialWelfare())
                .totalVcgPlatformRevenueVnd(out.totalVcgRevenue())
                .dominantStrategyIncentiveCompatible(true)
                .allocations(out.allocations())
                .build();
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

package com.utecoffe.service.impl;

import com.utecoffe.dto.response.PerishableInventoryPlanDto;
import com.utecoffe.dto.response.PerishableInventoryPlanDto.ConsolidatedSupplierPoDto;
import com.utecoffe.dto.response.PerishableInventoryPlanDto.PerishableBatchItemDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.entity.Supplier;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.SupplierRepository;
import com.utecoffe.service.PerishableInventoryRoutingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Perishable F&B Inventory Optimization:
 *  1. Weibull Shelf-Life Survival R(t) = exp(-(t / eta)^beta) & Specialty Coffee CO2 Degassing Cupping Curve
 *  2. Spoilage-Adjusted Economic Order Quantity:
 *         Q*_perishable = sqrt( (2 * D * S) / (h + c * theta_annual) )
 *     preventing over-ordering of short-lived dairy/fruit ingredients.
 *  3. FEFO (First-Expired, First-Out) Action Directives + Multi-Supplier Consolidated PO Routing
 *     with Free-Freight Threshold optimization.
 */
@Service
public class PerishableInventoryRoutingServiceImpl implements PerishableInventoryRoutingService {

    private static final double ORDER_SETUP_COST_VND = 220_000.0;
    private static final double BASE_HOLDING_RATE = 0.18;
    private static final double Z_95 = 1.65;
    private static final BigDecimal FREE_FREIGHT_THRESHOLD_VND = BigDecimal.valueOf(1_500_000);
    private static final BigDecimal STANDARD_COLD_CHAIN_FREIGHT = BigDecimal.valueOf(85_000);

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;
    private final IngredientRepository ingredientRepository;
    private final SupplierRepository supplierRepository;

    public PerishableInventoryRoutingServiceImpl(StoreRepository storeRepository,
                                                 StoreInventoryRepository storeInventoryRepository,
                                                 IngredientRepository ingredientRepository,
                                                 SupplierRepository supplierRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
        this.ingredientRepository = ingredientRepository;
        this.supplierRepository = supplierRepository;
    }

    private record PerishabilityProfile(
            String category,
            double scaleEtaDays,
            double shapeBeta,
            double dailySpoilageHazard,
            int leadTimeDays,
            String supplyChannel) {}

    @Override
    @Transactional(readOnly = true)
    public PerishableInventoryPlanDto optimizePerishableReplenishment(Long storeId) {
        Long effectiveStoreId = (storeId != null && storeId > 0) ? storeId : 1L;
        Store store = storeRepository.findById(effectiveStoreId)
                .orElse(Store.builder().id(effectiveStoreId).name("UTECoffe Flagship Thủ Đức").build());

        List<StoreInventory> inventories = (storeId != null && storeId > 0)
                ? storeInventoryRepository.findByStoreId(effectiveStoreId)
                : storeInventoryRepository.findAll();

        if (inventories == null || inventories.isEmpty()) {
            List<Ingredient> allIngredients = ingredientRepository.findAll();
            inventories = new ArrayList<>();
            if (allIngredients != null) {
                for (Ingredient ing : allIngredients) {
                    if (ing == null) continue;
                    BigDecimal minT = (ing.getMinThreshold() != null && ing.getMinThreshold().signum() > 0)
                            ? ing.getMinThreshold()
                            : BigDecimal.valueOf(500);
                    inventories.add(StoreInventory.builder()
                            .store(store)
                            .ingredient(ing)
                            .currentStock(minT.multiply(BigDecimal.valueOf(0.85)))
                            .safetyStock(minT.multiply(BigDecimal.valueOf(0.5)))
                            .lastRestockedAt(LocalDateTime.now().minusDays(4))
                            .build());
                }
            }
        }

        List<Supplier> activeSuppliers = supplierRepository.findAll().stream()
                .filter(s -> s != null && !Boolean.FALSE.equals(s.getIsActive()))
                .toList();

        LocalDateTime now = LocalDateTime.now();
        List<PerishableBatchItemDto> batchDtos = new ArrayList<>();
        Map<String, List<PendingPoLine>> channelPoLines = new LinkedHashMap<>();

        int urgentFefoCount = 0;
        int autoPoCount = 0;
        BigDecimal totalSpoilageSavings = BigDecimal.ZERO;

        for (StoreInventory inv : inventories) {
            if (inv == null || inv.getIngredient() == null) continue;
            Ingredient ing = inv.getIngredient();
            PerishabilityProfile prof = classifyIngredient(ing);

            double ageDays = 3.0;
            if (inv.getLastRestockedAt() != null && !inv.getLastRestockedAt().isAfter(now)) {
                ageDays = Math.max(0.2, Duration.between(inv.getLastRestockedAt(), now).toHours() / 24.0);
            }
            ageDays = round1(ageDays);

            double weibullFreshness = computeWeibullSurvivalPercent(ageDays, prof.scaleEtaDays, prof.shapeBeta);
            double cuppingScore = "ROASTED_SPECIALTY_BEAN".equals(prof.category)
                    ? computeCoffeeDegassingCuppingScore(ageDays)
                    : weibullFreshness;

            double unitCost = (ing.getCurrentCostPrice() != null && ing.getCurrentCostPrice().doubleValue() > 0)
                    ? ing.getCurrentCostPrice().doubleValue()
                    : 45.0;
            double minThreshold = (ing.getMinThreshold() != null && ing.getMinThreshold().doubleValue() > 0)
                    ? ing.getMinThreshold().doubleValue()
                    : 500.0;

            double annualDemand = Math.max(365.0, minThreshold * 26.0);
            double dailyDemand = annualDemand / 365.0;
            double holdingCostAnnual = Math.max(50.0, unitCost * BASE_HOLDING_RATE);
            double annualSpoilageCostPerUnit = unitCost * prof.dailySpoilageHazard * 365.0;

            double classicEoq = round1(Math.sqrt((2.0 * annualDemand * ORDER_SETUP_COST_VND) / holdingCostAnnual));
            double perishableEoq = round1(computePerishableEoq(annualDemand, ORDER_SETUP_COST_VND, holdingCostAnnual, annualSpoilageCostPerUnit));
            // Cap batch by shelf-life max consumption window (never order more than 80% of eta shelf life)
            double maxShelfLifeCap = round1(dailyDemand * prof.scaleEtaDays * 0.80);
            perishableEoq = Math.max(round1(dailyDemand * prof.leadTimeDays), Math.min(perishableEoq, maxShelfLifeCap));

            double safetyStock = Z_95 * (dailyDemand * 0.25) * Math.sqrt(prof.leadTimeDays);
            if (inv.getSafetyStock() != null && inv.getSafetyStock().doubleValue() > safetyStock) {
                safetyStock = inv.getSafetyStock().doubleValue();
            }
            double rop = round1(dailyDemand * prof.leadTimeDays + safetyStock);

            BigDecimal curStock = inv.getCurrentStock() != null ? inv.getCurrentStock() : BigDecimal.ZERO;
            double curVal = curStock.doubleValue();

            // Estimate spoilage avoided by using Perishable EOQ vs Classic EOQ
            if (classicEoq > perishableEoq) {
                double excessUnits = classicEoq - perishableEoq;
                double avoidedVnd = excessUnits * unitCost * Math.min(0.65, prof.dailySpoilageHazard * 7.0);
                totalSpoilageSavings = totalSpoilageSavings.add(BigDecimal.valueOf(avoidedVnd));
            }

            String directive;
            if (weibullFreshness < 45.0) {
                urgentFefoCount++;
                directive = "FEFO KHẨN CẤP: Độ tươi còn " + weibullFreshness + "%. Ưu tiên xuất kho trước ca trưa hoặc kích hoạt Flash Combo giảm 20% chống hủy hàng.";
            } else if ("ROASTED_SPECIALTY_BEAN".equals(prof.category) && ageDays < 4.0) {
                directive = "DEGASSING REST: Hạt mới rang " + ageDays + " ngày (đang thoát khí CO2). Ưu tiên dùng mẻ rang 7-18 ngày cho Pour-Over V60.";
            } else if (curVal <= rop) {
                directive = "ĐẶT HÀNG THEO PERISHABLE-EOQ: Chạm điểm ROP (" + rop + " " + ing.getUnit() + "). Tự động gom đơn PO số lượng " + perishableEoq + " " + ing.getUnit() + ".";
            } else {
                directive = "CHUẨN FEFO & ĐỈNH HƯƠNG VỊ: Độ tươi " + weibullFreshness + "%, bảo quản đúng dải nhiệt SOP.";
            }

            if (curVal <= rop) {
                autoPoCount++;
                double orderQty = Math.max(perishableEoq, rop - curVal + dailyDemand * 2.0);
                orderQty = Math.ceil(orderQty);
                BigDecimal lineCost = BigDecimal.valueOf(orderQty * unitCost).setScale(0, RoundingMode.HALF_UP);
                channelPoLines.computeIfAbsent(prof.supplyChannel, k -> new ArrayList<>())
                        .add(new PendingPoLine(ing.getName(), orderQty, ing.getUnit(), lineCost));
            }

            batchDtos.add(PerishableBatchItemDto.builder()
                    .ingredientId(ing.getId())
                    .ingredientName(ing.getName())
                    .sku(ing.getSku())
                    .unit(ing.getUnit())
                    .perishabilityCategory(prof.category)
                    .currentStock(curStock)
                    .estimatedBatchAgeDays(ageDays)
                    .weibullFreshnessPercent(weibullFreshness)
                    .coffeeCuppingReadinessScore(cuppingScore)
                    .dailySpoilageHazardRate(prof.dailySpoilageHazard)
                    .classicEoqQuantity(classicEoq)
                    .perishableAdjustedEoq(perishableEoq)
                    .dynamicReorderPoint(rop)
                    .fefoActionDirective(directive)
                    .build());
        }

        // Consolidate Purchase Orders across active Suppliers by Supply Channel
        List<ConsolidatedSupplierPoDto> poList = new ArrayList<>();
        BigDecimal totalPoVnd = BigDecimal.ZERO;
        int supplierCursor = 0;

        for (Map.Entry<String, List<PendingPoLine>> entry : channelPoLines.entrySet()) {
            String channel = entry.getKey();
            List<PendingPoLine> lines = entry.getValue();
            if (lines.isEmpty()) continue;

            Supplier assignedSupplier = pickSupplierForChannel(activeSuppliers, channel, supplierCursor++);
            BigDecimal sub = BigDecimal.ZERO;
            List<String> summaries = new ArrayList<>();
            for (PendingPoLine l : lines) {
                sub = sub.add(l.lineTotalVnd);
                summaries.add(l.ingredientName + ": " + (long) l.qty + " " + l.unit + " (" + l.lineTotalVnd.toPlainString() + "₫)");
            }

            boolean freeFreight = sub.compareTo(FREE_FREIGHT_THRESHOLD_VND) >= 0;
            BigDecimal ship = freeFreight ? BigDecimal.ZERO : STANDARD_COLD_CHAIN_FREIGHT;
            BigDecimal grand = sub.add(ship);
            totalPoVnd = totalPoVnd.add(grand);

            poList.add(ConsolidatedSupplierPoDto.builder()
                    .supplierId(assignedSupplier.getId())
                    .supplierName(assignedSupplier.getName())
                    .supplyChainChannel(channel)
                    .lineItemCount(lines.size())
                    .subtotalVnd(sub)
                    .shippingFeeVnd(ship)
                    .grandTotalVnd(grand)
                    .freeFreightQualified(freeFreight)
                    .orderLinesSummary(summaries)
                    .build());
        }

        return PerishableInventoryPlanDto.builder()
                .storeId(store.getId())
                .storeName(store.getName())
                .totalIngredientsEvaluated(batchDtos.size())
                .urgentFefoRotationCount(urgentFefoCount)
                .autoPoItemsCount(autoPoCount)
                .totalEstimatedPurchaseOrderVnd(totalPoVnd)
                .projectedSpoilageSavingsVnd(totalSpoilageSavings.setScale(0, RoundingMode.HALF_UP))
                .algorithm("Weibull Shelf-Life Survival + Coffee CO2 Degassing Curve + Spoilage-Adjusted EOQ & Multi-Supplier FEFO Consolidation")
                .batchEvaluations(batchDtos)
                .recommendedPurchaseOrders(poList)
                .build();
    }

    public static double computeWeibullSurvivalPercent(double ageDays, double scaleEtaDays, double shapeBeta) {
        if (!Double.isFinite(ageDays) || ageDays <= 0.0) return 100.0;
        double safeEta = (Double.isFinite(scaleEtaDays) && scaleEtaDays > 0.5) ? scaleEtaDays : 0.5;
        double safeBeta = (Double.isFinite(shapeBeta) && shapeBeta > 0.5) ? shapeBeta : 0.5;
        double ratio = ageDays / safeEta;
        double survival = Math.exp(-Math.pow(ratio, safeBeta)) * 100.0;
        return Double.isFinite(survival) ? round1(Math.max(0.0, Math.min(100.0, survival))) : 0.0;
    }

    /**
     * Specialty coffee degassing curve: beans release CO2 for days 1..5 (rising from ~82 to 98),
     * hold peak cupping aromatics around days 6..18, then oxidize gradually after day 21.
     */
    public static double computeCoffeeDegassingCuppingScore(double daysPostRoast) {
        if (!Double.isFinite(daysPostRoast) || daysPostRoast < 0) return 85.0;
        if (daysPostRoast <= 6.0) {
            return round1(82.0 + (16.0 * (daysPostRoast / 6.0)));
        }
        if (daysPostRoast <= 18.0) {
            return round1(98.0 - 0.25 * (daysPostRoast - 6.0));
        }
        double postPeak = daysPostRoast - 18.0;
        return round1(Math.max(40.0, 95.0 * Math.exp(-0.032 * postPeak)));
    }

    public static double computePerishableEoq(double annualDemand, double setupCost, double annualHoldingCost, double annualSpoilageCost) {
        double safeDemand = (Double.isFinite(annualDemand) && annualDemand > 0.0) ? annualDemand : 0.0;
        double safeSetup = (Double.isFinite(setupCost) && setupCost > 0.0) ? setupCost : 0.0;
        double safeHolding = (Double.isFinite(annualHoldingCost) && annualHoldingCost > 0.0) ? annualHoldingCost : 0.0;
        double safeSpoilage = (Double.isFinite(annualSpoilageCost) && annualSpoilageCost > 0.0) ? annualSpoilageCost : 0.0;
        double effectiveCarrying = Math.max(1.0, safeHolding + safeSpoilage);
        return Math.sqrt((2.0 * safeDemand * safeSetup) / effectiveCarrying);
    }

    private PerishabilityProfile classifyIngredient(Ingredient ing) {
        String n = ing.getName() != null ? ing.getName().toLowerCase(Locale.ROOT) : "";
        if (n.contains("sữa") || n.contains("milk") || n.contains("kem") || n.contains("cream") || n.contains("phô mai") || n.contains("bơ")) {
            return new PerishabilityProfile("COLD_CHAIN_DAIRY", 6.5, 2.2, 0.16, 1, "COLD_CHAIN_DAIRY_HUB");
        }
        if (n.contains("cam") || n.contains("đào") || n.contains("dâu") || n.contains("trái cây") || n.contains("sen") || n.contains("vải")) {
            return new PerishabilityProfile("FRESH_PRODUCE_BOTANICAL", 5.0, 2.0, 0.19, 1, "FRESH_ORCHARD_DIRECT");
        }
        if (n.contains("hạt") || n.contains("arabica") || n.contains("robusta") || n.contains("geisha") || n.contains("cà phê") || n.contains("typica")) {
            return new PerishabilityProfile("ROASTED_SPECIALTY_BEAN", 28.0, 1.8, 0.032, 3, "CAU_DAT_SPECIALTY_ROASTERY");
        }
        return new PerishabilityProfile("DRY_ARTISAN_PANTRY", 90.0, 1.4, 0.004, 4, "CENTRAL_GOURMET_PANTRY");
    }

    private Supplier pickSupplierForChannel(List<Supplier> suppliers, String channel, int fallbackIdx) {
        if (suppliers != null && !suppliers.isEmpty()) {
            for (Supplier s : suppliers) {
                String sn = s.getName() != null ? s.getName().toLowerCase(Locale.ROOT) : "";
                if ("CAU_DAT_SPECIALTY_ROASTERY".equals(channel) && (sn.contains("cầu đất") || sn.contains("farm") || sn.contains("roast") || sn.contains("cà phê"))) {
                    return s;
                }
                if ("COLD_CHAIN_DAIRY_HUB".equals(channel) && (sn.contains("dairy") || sn.contains("sữa") || sn.contains("milk") || sn.contains("elle"))) {
                    return s;
                }
            }
            return suppliers.get(fallbackIdx % suppliers.size());
        }
        return Supplier.builder()
                .id((long) (fallbackIdx + 1))
                .name("Nhà Cung Ứng Chuẩn UTECoffe (" + channel + ")")
                .build();
    }

    private record PendingPoLine(String ingredientName, double qty, String unit, BigDecimal lineTotalVnd) {}

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}

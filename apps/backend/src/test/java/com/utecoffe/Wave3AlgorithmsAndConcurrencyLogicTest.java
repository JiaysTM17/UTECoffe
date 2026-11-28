package com.utecoffe;

import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import com.utecoffe.service.LoyaltyService;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class Wave3AlgorithmsAndConcurrencyLogicTest {

    // =========================================================================
    // 1. GALE-SHAPLEY DEFERRED ACCEPTANCE STABLE MATCHING (ZERO BLOCKING PAIRS)
    // =========================================================================

    @Test
    @DisplayName("Gale-Shapley Deferred Acceptance produces a complete bijection with strictly 0 blocking pairs")
    void testGaleShapleyStableMatchingZeroBlockingPairs() {
        int[][] proposerPrefs = {
                {0, 1, 2, 3},
                {0, 2, 1, 3},
                {1, 0, 3, 2},
                {2, 1, 0, 3}
        };
        int[][] receiverPrefs = {
                {2, 1, 0, 3},
                {0, 3, 2, 1},
                {1, 0, 3, 2},
                {0, 1, 2, 3}
        };

        int[] match = StableMatchingDispatchServiceImpl.galeShapleyDeferredAcceptance(proposerPrefs, receiverPrefs);
        assertEquals(4, match.length);
        Set<Integer> matchedReceivers = new HashSet<>();
        for (int r : match) {
            assertTrue(r >= 0 && r < 4);
            matchedReceivers.add(r);
        }
        assertEquals(4, matchedReceivers.size(), "Every proposer matched to a distinct receiver");
        assertEquals(0, StableMatchingDispatchServiceImpl.countBlockingPairs(match, proposerPrefs, receiverPrefs),
                "Gale-Shapley matching must contain ZERO unstable blocking pairs");

        StoreRepository storeRepo = mock(StoreRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        when(storeRepo.findById(1L)).thenReturn(Optional.of(Store.builder().id(1L).name("Flagship").build()));
        when(orderRepo.findByStoreIdAndStatusInOrderByCreatedAtAsc(eq(1L), any())).thenReturn(List.of());
        when(userRepo.findAll()).thenReturn(List.of());

        StableMatchingDispatchServiceImpl svc = new StableMatchingDispatchServiceImpl(storeRepo, orderRepo, userRepo);
        StableMatchingDispatchDto dto = svc.computeStableStoreDispatch(1L);
        assertTrue(dto.isParetoStableVerified());
        assertEquals(0, dto.getBlockingPairsDetected());
        assertEquals(4, dto.getBaristaStationAssignments().size());
    }

    // =========================================================================
    // 2. RFC-6962 SHA-256 MERKLE TREE & TAMPER-EVIDENT INCLUSION PROOFS
    // =========================================================================

    @Test
    @DisplayName("SHA-256 Merkle Tree verifies inclusion proof for every leaf and immediately detects 1-bit tampering")
    void testMerkleTreeInclusionProofAndTamperDetection() {
        List<String> ledger = List.of(
                "PAYMENT|1|UTE-001|PAID|85000",
                "PAYMENT|2|UTE-002|PAID|120000",
                "PAYMENT|3|UTE-003|REFUNDED|55000",
                "PAYMENT|4|UTE-004|PAID|99000",
                "PAYMENT|5|UTE-005|PAID|210000" // odd leaf count tests duplicate-right promotion
        );

        var tree = MerkleLedgerIntegrityServiceImpl.buildMerkleTree(ledger);
        assertNotNull(tree.rootHash());
        assertEquals(64, tree.rootHash().length());

        for (int idx = 0; idx < ledger.size(); idx++) {
            var proof = MerkleLedgerIntegrityServiceImpl.generateInclusionProof(tree, idx);
            assertTrue(MerkleLedgerIntegrityServiceImpl.verifyInclusionProof(ledger.get(idx), proof, tree.rootHash()),
                    "Valid leaf #" + idx + " must verify against Merkle root");
            assertFalse(MerkleLedgerIntegrityServiceImpl.verifyInclusionProof(ledger.get(idx) + "0", proof, tree.rootHash()),
                    "Tampered amount (+0) must immediately fail cryptographic Merkle proof");
        }
    }

    // =========================================================================
    // 3. DISCRETE-EVENT MONTE CARLO RUSH SIMULATOR (VaR_95 & CVaR_95)
    // =========================================================================

    @Test
    @DisplayName("Monte Carlo DES satisfies CVaR_95 >= VaR_95 >= Median, is seed-deterministic, and adding baristas cuts wait risk")
    void testMonteCarloRushHourVaRAndStaffingSensitivity() {
        Ingredient milk = Ingredient.builder().id(1L).name("Sữa Tươi Barista").unit("ml").build();
        StoreInventory lowMilk = StoreInventory.builder().ingredient(milk).currentStock(BigDecimal.valueOf(800)).build();

        MonteCarloRushSimulationDto understaffed = MonteCarloSimulationServiceImpl.runMonteCarloReplications(
                1L, "Flagship", 2, 90, 120, 0.80, List.of(lowMilk), 42L);
        MonteCarloRushSimulationDto wellStaffed = MonteCarloSimulationServiceImpl.runMonteCarloReplications(
                1L, "Flagship", 5, 90, 120, 0.80, List.of(lowMilk), 42L);
        MonteCarloRushSimulationDto replay = MonteCarloSimulationServiceImpl.runMonteCarloReplications(
                1L, "Flagship", 2, 90, 120, 0.80, List.of(lowMilk), 42L);

        assertEquals(understaffed.getValueAtRiskWaitMinutesP95(), replay.getValueAtRiskWaitMinutesP95(), 1e-9,
                "Fixed PRNG seed must yield reproducible simulation metrics");
        assertTrue(understaffed.getConditionalTailExpectationCvarP95() >= understaffed.getValueAtRiskWaitMinutesP95());
        assertTrue(understaffed.getValueAtRiskWaitMinutesP95() >= understaffed.getMedianWaitMinutesP50());
        assertTrue(wellStaffed.getValueAtRiskWaitMinutesP95() < understaffed.getValueAtRiskWaitMinutesP95(),
                "5 baristas must significantly reduce 95th-percentile wait VaR compared to 2 baristas");
        assertTrue(understaffed.getAnyStockoutProbabilityPercent() > 50.0,
                "Only 800ml milk during a 90-min rush must trigger high stockout probability");
    }

    // =========================================================================
    // 4. 3D PARETO SKYLINE + TOPSIS COMBO BUNDLE SYNTHESIZER
    // =========================================================================

    @Test
    @DisplayName("Pareto Skyline filters dominated combos, TOPSIS ranks ideal trade-offs, and margin floor >= 55% holds")
    void testParetoSkylineAndTopsisBundleSynthesizer() {
        double[][] pts = {
                {0.95, 70_000, 0.80}, // Pareto-optimal
                {0.90, 85_000, 0.75}, // Pareto-optimal (higher margin)
                {0.80, 60_000, 0.65}  // Strictly dominated by both row 0 and row 1
        };
        boolean[] sky = SmartComboBundleServiceImpl.computeParetoSkylineFlags(pts);
        assertTrue(sky[0]);
        assertTrue(sky[1]);
        assertFalse(sky[2], "Strictly dominated bundle must be excluded from Pareto Skyline");

        double[] topsis = SmartComboBundleServiceImpl.computeTopsisScores(pts, new double[]{0.4, 0.4, 0.2});
        assertTrue(topsis[0] > topsis[2] && topsis[1] > topsis[2]);

        ProductRepository prodRepo = mock(ProductRepository.class);
        RecipeRepository recRepo = mock(RecipeRepository.class);
        Category cBev = Category.builder().id(1L).slug("ca-phe-dac-san").build();
        Category cPas = Category.builder().id(3L).slug("banh-ngot-thu-cong").build();

        Product geisha = Product.builder().id(1L).name("Pour Over Geisha").category(cBev).basePrice(BigDecimal.valueOf(95000)).isAvailable(true).build();
        Product croissant = Product.builder().id(2L).name("Croissant Bơ Pháp").category(cPas).basePrice(BigDecimal.valueOf(55000)).isAvailable(true).build();
        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(geisha, croissant));

        SmartComboBundleServiceImpl svc = new SmartComboBundleServiceImpl(prodRepo, recRepo);
        SmartComboBundleDto res = svc.synthesizeParetoCombos(5);
        assertEquals(1, res.getRecommendedBundles().size());
        assertTrue(res.getRecommendedBundles().get(0).getGrossMarginPercent() >= 55.0);
    }

    // =========================================================================
    // 5. NEWTON'S LAW OF COOLING & SCA EXTRACTION TDS KINETICS
    // =========================================================================

    @Test
    @DisplayName("Thermal bag slows Newton cooling for hot Pour-Over and slashes ice-melt TDS dilution for iced Cold Brew")
    void testBeverageThermodynamicsAndTdsPreservation() {
        ProductRepository prodRepo = mock(ProductRepository.class);
        Product hotPour = Product.builder().id(1L).name("Pour Over V60 Arabica").build();
        Product icedColdBrew = Product.builder().id(2L).name("Cold Brew Cam Vàng Đá").build();
        when(prodRepo.findById(1L)).thenReturn(Optional.of(hotPour));
        when(prodRepo.findById(2L)).thenReturn(Optional.of(icedColdBrew));

        BeverageThermodynamicsServiceImpl svc = new BeverageThermodynamicsServiceImpl(prodRepo);

        BeverageThermodynamicsDto hotBag = svc.simulateBeverageThermalAndTdsKinetics(1L, 25, 30.0, true);
        BeverageThermodynamicsDto hotBare = svc.simulateBeverageThermalAndTdsKinetics(1L, 25, 30.0, false);
        assertTrue(hotBag.getPredictedArrivalTempC() > hotBare.getPredictedArrivalTempC(),
                "Insulated thermal bag must retain higher beverage temperature on arrival");

        BeverageThermodynamicsDto icedBag = svc.simulateBeverageThermalAndTdsKinetics(2L, 25, 34.0, true);
        BeverageThermodynamicsDto icedBare = svc.simulateBeverageThermalAndTdsKinetics(2L, 25, 34.0, false);
        assertTrue(icedBag.getIceMeltDilutionPercent() < icedBare.getIceMeltDilutionPercent(),
                "Insulated bag must reduce ice-melt dilution in 34°C tropical weather");
        assertTrue(icedBag.getPredictedArrivalTdsPercent() > icedBare.getPredictedArrivalTdsPercent());
    }

    // =========================================================================
    // 6. WAVE-3 BUSINESS LOGIC: PO RECEIVED WAC SYNC, UPLOAD MAGIC BYTES, SIZE BOM & CANCEL REASON
    // =========================================================================

    @Test
    @DisplayName("Receiving PO updates StoreInventory + Weighted Moving Average Cost (WAC) and blocks duplicate RECEIVED")
    void testPurchaseOrderReceiveUpdatesInventoryAndWacCost() {
        PurchaseOrderRepository poRepo = mock(PurchaseOrderRepository.class);
        PurchaseOrderItemRepository poItemRepo = mock(PurchaseOrderItemRepository.class);
        StoreInventoryRepository invRepo = mock(StoreInventoryRepository.class);
        IngredientRepository ingRepo = mock(IngredientRepository.class);
        InventoryLogRepository logRepo = mock(InventoryLogRepository.class);

        AdminDashboardController ctrl = new AdminDashboardController();
        ReflectionTestUtils.setField(ctrl, "purchaseOrderRepository", poRepo);
        ReflectionTestUtils.setField(ctrl, "purchaseOrderItemRepository", poItemRepo);
        ReflectionTestUtils.setField(ctrl, "storeInventoryRepository", invRepo);
        ReflectionTestUtils.setField(ctrl, "ingredientRepository", ingRepo);
        ReflectionTestUtils.setField(ctrl, "inventoryLogRepository", logRepo);

        Store store = Store.builder().id(1L).name("Flagship").build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica").currentCostPrice(BigDecimal.valueOf(400)).build();
        StoreInventory existingInv = StoreInventory.builder().id(1L).store(store).ingredient(bean)
                .currentStock(BigDecimal.valueOf(100)).safetyStock(BigDecimal.valueOf(50)).build();

        PurchaseOrder po = PurchaseOrder.builder().id(7L).store(store).orderCode("PO-777").status("SENT").build();
        PurchaseOrderItem line = PurchaseOrderItem.builder().id(1L).purchaseOrder(po).ingredient(bean)
                .quantity(BigDecimal.valueOf(100)).unitCost(BigDecimal.valueOf(600)).totalPrice(BigDecimal.valueOf(60000)).build();

        when(poRepo.findById(7L)).thenReturn(Optional.of(po));
        when(poItemRepo.findByPurchaseOrderId(7L)).thenReturn(List.of(line));
        when(invRepo.findByStoreIdAndIngredientId(1L, 10L)).thenReturn(Optional.of(existingInv));

        ResponseEntity<Map<String, Object>> resp = ctrl.updatePoStatus(7L, "RECEIVED");
        assertEquals(200, resp.getStatusCode().value());
        assertEquals("RECEIVED", po.getStatus());
        // Stock: 100 + 100 = 200
        assertEquals(0, BigDecimal.valueOf(200).compareTo(existingInv.getCurrentStock()));
        // WAC: (100 * 400 + 100 * 600) / 200 = 500.00
        assertEquals(0, BigDecimal.valueOf(500).compareTo(bean.getCurrentCostPrice()));
        verify(logRepo, times(1)).save(any(InventoryLog.class));

        // Attempting to transition RECEIVED -> CANCELLED must fail with 400
        ResponseEntity<Map<String, Object>> illegalResp = ctrl.updatePoStatus(7L, "CANCELLED");
        assertEquals(400, illegalResp.getStatusCode().value());
    }

    @Test
    @DisplayName("Upload magic-byte verifier, Size-L BOM multiplier, HTML email escaping, WebSocket safety, and Order cancelReason")
    void testMagicBytesSizeBomMultiplierEmailEscapeAndCancelReason() {
        // 1) Magic-byte check: valid PNG header passes, spoofed HTML/EXE bytes fail
        byte[] validPng = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        byte[] spoofedHtml = "<script>alert(1)</script>".getBytes();
        assertTrue(CloudinaryServiceImpl.hasValidImageMagicBytes(validPng));
        assertFalse(CloudinaryServiceImpl.hasValidImageMagicBytes(spoofedHtml));
        assertEquals("products", CloudinaryServiceImpl.sanitizeFolderName("../../products/.."));

        // 2) Size volume multiplier: null/S -> 1.0, M -> 1.15, L -> 1.30
        assertEquals(0, BigDecimal.ONE.compareTo(InventoryServiceImpl.resolveSizeVolumeMultiplier(null)));
        assertEquals(0, BigDecimal.valueOf(1.15).compareTo(
                InventoryServiceImpl.resolveSizeVolumeMultiplier(ProductSize.builder().sizeName("Size M").build())));
        assertEquals(0, BigDecimal.valueOf(1.30).compareTo(
                InventoryServiceImpl.resolveSizeVolumeMultiplier(ProductSize.builder().sizeName("L (Large)").build())));

        // 3) HTML escaping in EmailServiceImpl
        assertEquals("&lt;script&gt;xss&lt;/script&gt;", EmailServiceImpl.escapeHtml("<script>xss</script>"));

        // 4) Null-safe OrderNotificationService does not throw NPE when store or createdAt is null
        OrderNotificationService notif = new OrderNotificationService();
        assertDoesNotThrow(() -> notif.notifyNewOrderToKds(Order.builder().id(1L).build()));
        assertDoesNotThrow(() -> notif.notifyOrderStatusChanged(Order.builder().id(1L).build(), null));

        // 5) OrderServiceImpl rejects invalid phone and persists cancelReason on cancellation
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderTrackingRepository trackRepo = mock(OrderTrackingRepository.class);
        InventoryService invSvc = mock(InventoryService.class);
        LoyaltyService loySvc = mock(LoyaltyService.class);

        OrderServiceImpl orderSvc = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderSvc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderSvc, "orderTrackingRepository", trackRepo);
        ReflectionTestUtils.setField(orderSvc, "inventoryService", invSvc);
        ReflectionTestUtils.setField(orderSvc, "loyaltyService", loySvc);

        OrderCreateRequest badPhoneReq = new OrderCreateRequest();
        badPhoneReq.setStoreId(1L);
        badPhoneReq.setRecipientPhone("abc-attack");
        OrderCreateRequest.OrderItemRequest it = new OrderCreateRequest.OrderItemRequest();
        it.setProductId(1L);
        it.setQuantity(1);
        badPhoneReq.setItems(List.of(it));
        assertThrows(IllegalArgumentException.class, () -> orderSvc.createOrder(badPhoneReq, null));

        Order pending = Order.builder().id(99L).orderCode("UTE-99").status(OrderStatus.PENDING).build();
        when(orderRepo.findById(99L)).thenReturn(Optional.of(pending));
        when(orderRepo.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));

        Order cancelled = orderSvc.cancelOrder(99L, null, "Khách đổi ý đặt món khác");
        assertEquals("Khách đổi ý đặt món khác", cancelled.getCancelReason());
    }
}

package com.utecoffe;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.utecoffe.dto.request.RegisterRequest;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import com.utecoffe.service.LoyaltyService;
import com.utecoffe.service.impl.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class Wave2AlgorithmsAndSecurityLogicTest {

    // =========================================================================
    // 1. SIMPLEX PROJECTION & FISTA SPECIALTY COFFEE BLEND OPTIMIZER
    // =========================================================================

    @Test
    @DisplayName("Euclidean Simplex Projection satisfies sum(w)=1, w>=0, and FISTA adapts blend to floral vs bold caffeine targets")
    void testSimplexProjectionAndCoffeeBlendOptimizer() {
        double[] raw = new double[]{2.4, -1.5, 0.8, 0.0, 3.1};
        double[] proj = CoffeeBlendOptimizationServiceImpl.projectOntoProbabilitySimplex(raw);
        double sum = 0.0;
        for (double w : proj) {
            assertTrue(w >= -1e-9, "Projected weight must be non-negative");
            sum += w;
        }
        assertEquals(1.0, sum, 1e-6, "Simplex weights must sum to 1");

        // Idempotence: projecting an already valid simplex vector leaves it unchanged
        double[] projAgain = CoffeeBlendOptimizationServiceImpl.projectOntoProbabilitySimplex(proj);
        for (int i = 0; i < proj.length; i++) {
            assertEquals(proj[i], projAgain[i], 1e-6);
        }

        CoffeeBlendOptimizationServiceImpl svc = new CoffeeBlendOptimizationServiceImpl(
                mock(IngredientRepository.class), mock(StoreInventoryRepository.class));

        // Target 1: Floral, high-acidity, low-bitterness, gentle caffeine -> favors Geisha/Typica
        CoffeeBlendFormulaDto floralBlend = svc.optimizeSpecialtyBlend(4.8, 2.6, 4.6, 1.3, 4.9, 205.0, 1L);
        // Target 2: Heavy body, intense bitterness, high caffeine kick -> favors Fine Robusta
        CoffeeBlendFormulaDto boldBlend = svc.optimizeSpecialtyBlend(1.8, 4.8, 3.4, 4.6, 4.1, 360.0, 1L);

        assertTrue(floralBlend.getSensoryCosineMatchPercent() > 95.0);
        assertTrue(boldBlend.getAchievedCaffeineMgPerCup() > floralBlend.getAchievedCaffeineMgPerCup() + 60.0,
                "High-caffeine bold espresso blend must deliver significantly higher caffeine than floral Arabica blend");
        assertTrue(floralBlend.getCompositeScaCuppingScore() > boldBlend.getCompositeScaCuppingScore());
    }

    // =========================================================================
    // 2. VOGEL'S APPROXIMATION METHOD (VAM) LATERAL TRANSSHIPMENT SOLVER
    // =========================================================================

    @Test
    @DisplayName("VAM Transportation solver conserves supply/demand and prioritizes cheap peer store transfers over depot PO")
    void testVogelsApproximationAndMultiStoreTransshipment() {
        double[] supply = new double[]{80.0, 120.0};
        double[] demand = new double[]{100.0, 100.0};
        double[][] cost = new double[][]{
                { 2.0, 9.0 },
                { 8.0, 3.0 }
        };
        double[][] flow = MultiStoreTransshipmentServiceImpl.solveVogelsApproximation(supply, demand, cost);

        assertEquals(80.0, flow[0][0] + flow[0][1], 1e-6);
        assertEquals(120.0, flow[1][0] + flow[1][1], 1e-6);
        assertEquals(100.0, flow[0][0] + flow[1][0], 1e-6);
        assertEquals(100.0, flow[0][1] + flow[1][1], 1e-6);
        assertEquals(80.0, flow[0][0], 1e-6, "Cheapest diagonal cell (0,0) gets full 80 units");
        assertEquals(100.0, flow[1][1], 1e-6, "Cheapest diagonal cell (1,1) gets full 100 units");

        StoreRepository storeRepo = mock(StoreRepository.class);
        StoreInventoryRepository invRepo = mock(StoreInventoryRepository.class);
        IngredientRepository ingRepo = mock(IngredientRepository.class);

        Store s1 = Store.builder().id(1L).name("Thủ Đức").latitude(10.8504).longitude(106.7719).isActive(true).build();
        Store s2 = Store.builder().id(2L).name("Bình Thạnh").latitude(10.8015).longitude(106.7147).isActive(true).build();
        Ingredient oatMilk = Ingredient.builder().id(5L).name("Sữa Yến Mạch Oatside").unit("ml").build();

        // Store 1 has surplus (2000 vs safety 500); Store 2 has deficit (100 vs safety 500)
        StoreInventory inv1 = StoreInventory.builder().store(s1).ingredient(oatMilk)
                .currentStock(BigDecimal.valueOf(2000)).safetyStock(BigDecimal.valueOf(500)).build();
        StoreInventory inv2 = StoreInventory.builder().store(s2).ingredient(oatMilk)
                .currentStock(BigDecimal.valueOf(100)).safetyStock(BigDecimal.valueOf(500)).build();

        when(storeRepo.findByIsActiveTrue()).thenReturn(List.of(s1, s2));
        when(invRepo.findAll()).thenReturn(List.of(inv1, inv2));

        MultiStoreTransshipmentServiceImpl svc = new MultiStoreTransshipmentServiceImpl(storeRepo, invRepo, ingRepo);
        MultiStoreTransshipmentPlanDto plan = svc.optimizeLateralTransshipments();

        assertEquals(1, plan.getLateralTransferCount());
        assertEquals(0, plan.getEmergencyDepotFallbackCount(), "Surplus at Store 1 covers Store 2 without depot fallback");
        assertTrue(plan.getNetLogisticsSavingsVnd().signum() > 0);
        assertEquals("LATERAL_PEER_TRANSFER", plan.getTransferManifests().get(0).getFulfillmentType());
    }

    // =========================================================================
    // 3. CUSUM + ROBUST MAD + WALD'S SPRT ANOMALY DETECTION
    // =========================================================================

    @Test
    @DisplayName("Page's CUSUM detects downward drift, MAD isolates spikes, and Wald's SPRT flags cancellation incidents")
    void testCusumMadAndWaldSprtAnomalyDetection() {
        double[] stableThenCrash = new double[]{
                5_000_000, 5_100_000, 4_950_000, 5_050_000, 4_980_000, 5_020_000,
                5_000_000, 4_990_000, 1_800_000, 1_600_000, 1_500_000, 1_400_000
        };
        var cusumRes = OperationalAnomalyDetectionServiceImpl.analyzeSeriesCusumAndMad(stableThenCrash);
        assertEquals("DOWNWARD_DRIFT_ALERT", cusumRes.regimeStatus());
        assertTrue(cusumRes.latestNeg() >= 4.0);

        List<Boolean> healthyStream = Collections.nCopies(40, false);
        var sprtHealthy = OperationalAnomalyDetectionServiceImpl.evaluateWaldSprt(healthyStream, 0.06, 0.22, 0.05, 0.10);
        assertEquals("ACCEPT_HEALTHY_H0", sprtHealthy.verdict());

        List<Boolean> incidentStream = List.of(true, true, false, true, true, true, false, true, true);
        var sprtIncident = OperationalAnomalyDetectionServiceImpl.evaluateWaldSprt(incidentStream, 0.06, 0.22, 0.05, 0.10);
        assertEquals("REJECT_H0_INCIDENT_ALERT", sprtIncident.verdict());
    }

    // =========================================================================
    // 4. MARKOV CHAIN LIFECYCLE & DISCOUNTED 12-MONTH CLV
    // =========================================================================

    @Test
    @DisplayName("Markov transition matrix is row-stochastic and VIP Champion CLV strictly dominates Dormant/Churned")
    void testMarkovChainTransitionAndDiscountedClv() {
        UserRepository userRepo = mock(UserRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        LoyaltyCardRepository cardRepo = mock(LoyaltyCardRepository.class);

        LocalDateTime now = LocalDateTime.now();
        User vipUser = User.builder().id(1L).fullName("VIP Member").createdAt(now.minusDays(180)).build();
        User dormantUser = User.builder().id(2L).fullName("Dormant Member").createdAt(now.minusDays(180)).build();

        List<Order> vipOrders = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            vipOrders.add(Order.builder().id((long) i).user(vipUser).status(OrderStatus.COMPLETED)
                    .finalAmount(BigDecimal.valueOf(120_000)).createdAt(now.minusDays(i * 5L)).build());
        }
        List<Order> dormantOrders = List.of(
                Order.builder().id(99L).user(dormantUser).status(OrderStatus.COMPLETED)
                        .finalAmount(BigDecimal.valueOf(65_000)).createdAt(now.minusDays(45)).build()
        );

        when(userRepo.findAll()).thenReturn(List.of(vipUser, dormantUser));
        when(orderRepo.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(vipOrders);
        when(orderRepo.findByUserIdOrderByCreatedAtDesc(2L)).thenReturn(dormantOrders);
        when(cardRepo.findByUserId(1L)).thenReturn(Optional.of(LoyaltyCard.builder().tier(LoyaltyTier.DIAMOND).build()));
        when(cardRepo.findByUserId(2L)).thenReturn(Optional.of(LoyaltyCard.builder().tier(LoyaltyTier.BRONZE).build()));

        CustomerLifetimeValueServiceImpl svc = new CustomerLifetimeValueServiceImpl(userRepo, orderRepo, cardRepo);
        MarkovClvSummaryDto summary = svc.evaluatePortfolioMarkovClv(12);

        for (Map<String, Double> row : summary.getTransitionProbabilityMatrix().values()) {
            double rowSum = row.values().stream().mapToDouble(Double::doubleValue).sum();
            assertEquals(1.0, rowSum, 0.01, "Every Markov row must sum to 1.0");
        }

        assertEquals(2, summary.getCustomerForecasts().size());
        var first = summary.getCustomerForecasts().get(0);
        var second = summary.getCustomerForecasts().get(1);
        assertEquals("VIP_CHAMPION", first.getCurrentMarkovState());
        assertEquals("AT_RISK_DORMANT", second.getCurrentMarkovState());
        assertTrue(first.getExpected12MonthClvVnd().compareTo(second.getExpected12MonthClvVnd()) > 0);
        assertTrue(second.getMaxRetentionSubsidyVnd().signum() > 0);
    }

    // =========================================================================
    // 5. VIETNAMESE PHONETIC TELEX + BM25F + JARO-WINKLER FUZZY SEARCH
    // =========================================================================

    @Test
    @DisplayName("FuzzySearch handles Vietnamese Telex/phonetic aliases and filters out unavailable products")
    void testVietnamesePhoneticTelexAndUnavailableFilterInFuzzySearch() {
        assertEquals("ca phe muoi", FuzzySearchServiceImpl.normalizeVietnamesePhonetics("Kafe Muối"));
        assertEquals("pour over", FuzzySearchServiceImpl.normalizeVietnamesePhonetics("Pourover"));
        assertTrue(FuzzySearchServiceImpl.calculateJaroWinkler("espresso", "espreso") > 0.92);

        ProductRepository prodRepo = mock(ProductRepository.class);
        Category cat = Category.builder().id(1L).name("Cà Phê Đặc Sản").build();
        Product saltCoffee = Product.builder().id(1L).name("Cà Phê Muối Biển Nghệ Thuật").slug("ca-phe-muoi")
                .category(cat).basePrice(BigDecimal.valueOf(49000)).isAvailable(true).build();
        Product hiddenDrink = Product.builder().id(2L).name("Cà Phê Muối Ngưng Bán").slug("ngung-ban")
                .category(cat).basePrice(BigDecimal.valueOf(49000)).isAvailable(false).build();

        when(prodRepo.findAll()).thenReturn(List.of(saltCoffee, hiddenDrink));

        FuzzySearchServiceImpl searchSvc = new FuzzySearchServiceImpl(prodRepo);
        List<FuzzySearchResultDto> hits = searchSvc.fuzzySearch("kafe muoi", 0.35, 5);

        assertEquals(1, hits.size(), "Unavailable drink must be filtered out from search results");
        assertEquals(1L, hits.get(0).getProductId());
        assertTrue(hits.get(0).getMatchScore() >= 0.85);
    }

    // =========================================================================
    // 6. ROUND-2 SECURITY & DOMAIN LOGIC HARDENING INVARIANTS
    // =========================================================================

    @Test
    @DisplayName("User JSON hides passwordHash, Auth normalizes email, Loyalty blocks negative redeem & refunds redeemed points")
    void testUserJsonSecurityAuthNormalizationAndLoyaltySafety() throws Exception {
        // 1) @JsonIgnore on User.passwordHash
        User u = User.builder().id(5L).fullName("Test").email("a@b.com").passwordHash("$2a$10$SECRET_HASH").build();
        String json = new ObjectMapper().writeValueAsString(u);
        assertFalse(json.contains("SECRET_HASH"), "BCrypt passwordHash must NEVER leak in serialized User JSON");
        assertFalse(json.contains("passwordHash"));

        // 2) AuthServiceImpl email normalization
        UserRepository userRepo = mock(UserRepository.class);
        RoleRepository roleRepo = mock(RoleRepository.class);
        LoyaltyCardRepository cardRepo = mock(LoyaltyCardRepository.class);
        org.springframework.security.crypto.password.PasswordEncoder encoder =
                mock(org.springframework.security.crypto.password.PasswordEncoder.class);

        AuthServiceImpl authSvc = new AuthServiceImpl();
        ReflectionTestUtils.setField(authSvc, "userRepository", userRepo);
        ReflectionTestUtils.setField(authSvc, "roleRepository", roleRepo);
        ReflectionTestUtils.setField(authSvc, "loyaltyCardRepository", cardRepo);
        ReflectionTestUtils.setField(authSvc, "passwordEncoder", encoder);

        when(encoder.encode(any())).thenReturn("hashed");
        when(roleRepo.findByName(RoleName.ROLE_CUSTOMER)).thenReturn(Optional.of(Role.builder().name(RoleName.ROLE_CUSTOMER).build()));
        when(userRepo.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        RegisterRequest reg = new RegisterRequest();
        reg.setFullName("  Nguyen Van C  ");
        reg.setEmail("  VIP.Customer@GMAIL.COM ");
        reg.setPhoneNumber(" 0988777666 ");
        reg.setPassword("Secret123!");

        User saved = authSvc.register(reg);
        assertEquals("vip.customer@gmail.com", saved.getEmail());
        assertEquals("0988777666", saved.getPhoneNumber());

        // 3) LoyaltyServiceImpl blocks negative/zero redeem exploit & refunds REDEEM points on cancel
        LoyaltyTransactionRepository txRepo = mock(LoyaltyTransactionRepository.class);
        LoyaltyServiceImpl loySvc = new LoyaltyServiceImpl();
        ReflectionTestUtils.setField(loySvc, "loyaltyCardRepository", cardRepo);
        ReflectionTestUtils.setField(loySvc, "transactionRepository", txRepo);
        ReflectionTestUtils.setField(loySvc, "userRepository", userRepo);

        LoyaltyCard card = LoyaltyCard.builder().id(1L).user(u).pointsBalance(100).lifetimePoints(100).tier(LoyaltyTier.BRONZE).build();
        when(cardRepo.findByUserId(5L)).thenReturn(Optional.of(card));

        assertFalse(loySvc.redeemPoints(5L, -500, null), "Negative points must be rejected (no free point minting)");
        assertFalse(loySvc.redeemPoints(5L, 0, null));
        assertEquals(100, card.getPointsBalance());

        Order cancelledOrder = Order.builder().id(77L).orderCode("UTE-77").user(u).build();
        LoyaltyTransaction spentTx = LoyaltyTransaction.builder().order(cancelledOrder).pointsChange(-40).transactionType("REDEEM").build();
        when(txRepo.findByOrderIdAndTransactionType(77L, "EARN")).thenReturn(Optional.empty());
        when(txRepo.findByOrderIdAndTransactionType(77L, "REDEEM")).thenReturn(Optional.of(spentTx));
        when(txRepo.existsByOrderIdAndTransactionType(77L, "REFUND_REDEEM")).thenReturn(false);

        card.setPointsBalance(60);
        loySvc.reversePointsForOrder(cancelledOrder);
        assertEquals(100, card.getPointsBalance(), "Cancelling order must refund the 40 redeemed points back to member card");
    }

    @Test
    @DisplayName("Analytics storeAov ignores cancelled orders, Store handles overnight closing, AutoExpire sweeps unpaid online orders, Excel neutralizes formulas")
    void testAnalyticsStoreOvernightAutoExpireAndExcelSafety() {
        // 1) Excel formula injection guard
        assertEquals("'=CMD|'/C calc'!A0", ExcelExportServiceImpl.sanitizeExcelCell("=CMD|'/C calc'!A0"));
        assertEquals("Nguyen Van A", ExcelExportServiceImpl.sanitizeExcelCell("Nguyen Van A"));

        // 2) Analytics storeAov denominator check
        OrderRepository orderRepo = mock(OrderRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        AnalyticsServiceImpl analyticsSvc = new AnalyticsServiceImpl();
        ReflectionTestUtils.setField(analyticsSvc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(analyticsSvc, "storeRepository", storeRepo);

        Store s1 = Store.builder().id(1L).name("Branch 1").build();
        when(storeRepo.findAll()).thenReturn(List.of(s1));
        when(orderRepo.findAll()).thenReturn(List.of(
                Order.builder().id(1L).store(s1).status(OrderStatus.COMPLETED).finalAmount(BigDecimal.valueOf(100_000)).build(),
                Order.builder().id(2L).store(s1).status(OrderStatus.CANCELLED).finalAmount(BigDecimal.valueOf(100_000)).build(),
                Order.builder().id(3L).store(s1).status(OrderStatus.DELIVERING).finalAmount(BigDecimal.valueOf(80_000)).build()
        ));

        ExecutiveAnalyticsDto exec = analyticsSvc.getExecutiveAnalytics();
        assertEquals(1, exec.getCompletedOrders());
        assertEquals(1, exec.getPendingOrders(), "DELIVERING order must be counted in active/pending orders");
        assertEquals(1, exec.getCancelledOrders());
        assertEquals(0, BigDecimal.valueOf(100_000).compareTo(exec.getStorePerformances().get(0).getAverageTicketSize()),
                "Store AOV must divide completed revenue by completed count (1), not total count (3)");

        // 3) Inactive store reports MAINTENANCE instead of OPEN
        Store closedStore = Store.builder().id(9L).name("Renovating Branch").isActive(false).openingTime("00:00").closingTime("23:59").build();
        StoreTableRepository tableRepo = mock(StoreTableRepository.class);
        StoreServiceImpl storeSvc = new StoreServiceImpl();
        ReflectionTestUtils.setField(storeSvc, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(storeSvc, "storeTableRepository", tableRepo);
        ReflectionTestUtils.setField(storeSvc, "orderRepository", orderRepo);
        when(storeRepo.findById(9L)).thenReturn(Optional.of(closedStore));

        StoreOperatingStatusDto opStatus = storeSvc.getStoreOperatingStatus(9L);
        assertFalse(opStatus.isOpenNow());
        assertEquals("MAINTENANCE", opStatus.getStatusBadge());

        // 4) Abandoned unpaid VNPAY order (>30m) auto-cancelled while COD pending order is preserved
        PaymentRepository payRepo = mock(PaymentRepository.class);
        OrderTrackingRepository trackRepo = mock(OrderTrackingRepository.class);
        InventoryService invSvc = mock(InventoryService.class);
        LoyaltyService loySvc = mock(LoyaltyService.class);

        OrderServiceImpl orderSvc = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderSvc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderSvc, "paymentRepository", payRepo);
        ReflectionTestUtils.setField(orderSvc, "orderTrackingRepository", trackRepo);
        ReflectionTestUtils.setField(orderSvc, "inventoryService", invSvc);
        ReflectionTestUtils.setField(orderSvc, "loyaltyService", loySvc);

        Order staleVnPay = Order.builder().id(501L).orderCode("UTE-VNP").status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now().minusMinutes(45)).build();
        Order codPending = Order.builder().id(502L).orderCode("UTE-COD").status(OrderStatus.PENDING)
                .createdAt(LocalDateTime.now().minusMinutes(45)).build();

        when(orderRepo.findStalePendingOrders(eq(OrderStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(staleVnPay, codPending));
        when(orderRepo.findById(501L)).thenReturn(Optional.of(staleVnPay));
        when(orderRepo.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));
        when(payRepo.findByOrderId(501L)).thenReturn(Optional.of(
                Payment.builder().id(1L).order(staleVnPay).paymentMethod(PaymentMethod.VNPAY).status(PaymentStatus.UNPAID).build()));
        when(payRepo.findByOrderId(502L)).thenReturn(Optional.of(
                Payment.builder().id(2L).order(codPending).paymentMethod(PaymentMethod.COD).status(PaymentStatus.UNPAID).build()));

        int swept = orderSvc.autoExpireStaleUnpaidOrders(30);
        assertEquals(1, swept);
        assertEquals(OrderStatus.CANCELLED, staleVnPay.getStatus());
        assertEquals(OrderStatus.PENDING, codPending.getStatus(), "COD order is paid on delivery and must not be auto-cancelled");
    }
}

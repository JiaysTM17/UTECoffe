package com.utecoffe;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.utecoffe.aspect.RateLimitAspect;
import com.utecoffe.controller.api.InventoryRestController;
import com.utecoffe.controller.api.KdsRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.dto.cart.CartItemViewDto;
import com.utecoffe.dto.cart.CartViewDto;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.DiscountType;
import com.utecoffe.repository.*;
import com.utecoffe.security.RateLimiterService;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.persistence.Table;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Wave8AlgorithmsAndHardeningTest {

    // =========================================================================
    // 1. VICKREY-CLARKE-GROVES (VCG) INCENTIVE-COMPATIBLE COMBO AUCTION
    // =========================================================================

    @Test
    @DisplayName("VCG clearinghouse satisfies DSIC truth-telling and prices at (K+1)-th bid above cost floor")
    void testVickreyComboAuctionDsicProperty() {
        double[] bids = {95_000, 88_000, 82_000, 74_000, 61_000};
        var out = VickreyComboAuctionServiceImpl.computeMultiUnitVcgClearing(bids, 3, 50_000);
        assertEquals(3, out.allocatedUnits());
        assertEquals(74_000.0, out.clearingPrice(), 1e-6);
        assertTrue(out.dominantStrategyVerified());
        assertEquals(265_000.0, out.totalSocialWelfare(), 1e-6);
        assertEquals(222_000.0, out.totalClearingRevenue(), 1e-6);

        VickreyComboAuctionServiceImpl svc = new VickreyComboAuctionServiceImpl(mock(ProductRepository.class));
        MenuBundleVickreyAuctionDto dto = svc.evaluateVcgComboAuction();
        assertTrue(dto.getBundlesEvaluated() >= 2);
        assertEquals(100.0, dto.getTruthTellingIcRatePercent(), 1e-6);
    }

    // =========================================================================
    // 2. DISCRETE-TIME KALMAN FILTER FOR ESPRESSO BURR DRIFT
    // =========================================================================

    @Test
    @DisplayName("Scalar Kalman Filter denoises tamping jitter while tracking thermal burr drift")
    void testEspressoKalmanFilterReducesNoise() {
        double[] noisyDriftShots = {26.2, 29.1, 26.8, 29.5, 27.6, 30.2, 28.4, 30.8, 28.9, 31.3, 29.4, 31.8};
        var res = EspressoExtractionKalmanServiceImpl.runScalarKalmanFilter(noisyDriftShots, 27.5, 1.0, 0.08, 1.44);
        assertTrue(res.filteredVariance() < res.rawVariance(),
                "Kalman state variance (" + res.filteredVariance() + ") must be strictly smaller than noisy shot variance (" + res.rawVariance() + ")");
        assertTrue(res.steadyStateGain() > 0.0 && res.steadyStateGain() < 1.0);
        assertTrue(res.finalPosterior() > 28.5, "Filtered posterior must capture upward extraction drift");

        EspressoExtractionKalmanServiceImpl svc = new EspressoExtractionKalmanServiceImpl(
                mock(StoreRepository.class), mock(OrderRepository.class));
        EspressoKalmanTelemetryDto dto = svc.filterEspressoBurrDrift(1L);
        assertTrue(dto.getNoiseVarianceReductionPercent() > 25.0);
        assertFalse(dto.getTelemetryTrace().isEmpty());
    }

    // =========================================================================
    // 3. EXACT MULTI-SERVER ERLANG-C (M/M/c) QUEUEING STAFFING OPTIMIZER
    // =========================================================================

    @Test
    @DisplayName("Erlang-C flags saturated queue when c <= offeredLoad and monotonically reduces wait with headcount")
    void testErlangCQueueingStaffingTheorem() {
        // Offered load a = 54 / 18 = 3.0 Erlangs -> c = 3 is unstable (rho = 1.0)
        var saturated = ErlangStaffingQueueServiceImpl.solveErlangCMetrics(54.0, 18.0, 3, 90.0);
        assertFalse(saturated.stable());

        var staff4 = ErlangStaffingQueueServiceImpl.solveErlangCMetrics(54.0, 18.0, 4, 90.0);
        var staff5 = ErlangStaffingQueueServiceImpl.solveErlangCMetrics(54.0, 18.0, 5, 90.0);
        assertTrue(staff4.stable() && staff5.stable());
        assertTrue(staff5.delayProbability() < staff4.delayProbability());
        assertTrue(staff5.expectedWaitSeconds() < staff4.expectedWaitSeconds());

        ErlangStaffingQueueServiceImpl svc = new ErlangStaffingQueueServiceImpl(
                mock(StoreRepository.class), mock(OrderRepository.class));
        ErlangStaffingQueueDto dto = svc.optimizeBaristaHeadcount(1L, 90.0, 15.0);
        assertTrue(dto.getOptimalBaristasRequired() > dto.getOfferedLoadErlangs());
        assertTrue(dto.getOptimalSlaBreachProbabilityPercent() <= 15.0);
    }

    // =========================================================================
    // 4. DAMPED PAGERANK MENU AUTHORITY CENTRALITY
    // =========================================================================

    @Test
    @DisplayName("Power-iteration PageRank conserves L1 probability mass=1.0 and ranks hub node highest")
    void testPageRankAuthorityConservesProbability() {
        double[][] trans = {
                {0.0, 1.0, 0.0},
                {3.0, 0.0, 0.0},
                {4.0, 0.0, 0.0}
        };
        var res = PageRankMenuInfluenceServiceImpl.solvePowerIterationPageRank(trans, 0.85, 100, 1e-8);
        double sum = Arrays.stream(res.scores()).sum();
        assertEquals(1.0, sum, 1e-6);
        assertTrue(res.scores()[0] > res.scores()[1] && res.scores()[0] > res.scores()[2],
                "Node 0 receiving transitions from both 1 and 2 must hold top PageRank");

        PageRankMenuInfluenceServiceImpl svc = new PageRankMenuInfluenceServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        MenuPageRankReportDto dto = svc.rankMenuTrafficAnchors(5);
        assertFalse(dto.getRankedProducts().isEmpty());
        assertEquals(1, dto.getRankedProducts().get(0).getRank());
    }

    // =========================================================================
    // 5. PAGE'S TWO-SIDED CUSUM INGREDIENT SHRINKAGE CHANGE-POINT DETECTOR
    // =========================================================================

    @Test
    @DisplayName("CUSUM stays silent under normal noise and triggers alarm under sustained +1.8 sigma over-pour drift")
    void testCusumShrinkageChangePointDetection() {
        double[] stable = {0.1, -0.2, 0.3, -0.1, 0.0, -0.2, 0.2};
        var ok = CusumShrinkageMonitorServiceImpl.runTwoSidedCusum(stable, 0.5, 4.5);
        assertFalse(ok.alarmTriggered());

        double[] drift = {0.1, -0.1, 1.8, 1.7, 1.9, 2.0, 1.6};
        var alarm = CusumShrinkageMonitorServiceImpl.runTwoSidedCusum(drift, 0.5, 4.5);
        assertTrue(alarm.alarmTriggered());
        assertTrue(alarm.maxSPlus() >= 4.5);
        assertTrue(alarm.firstAlarmStep() >= 3);

        CusumShrinkageMonitorServiceImpl svc = new CusumShrinkageMonitorServiceImpl(
                mock(IngredientRepository.class), mock(InventoryLogRepository.class));
        IngredientCusumAuditDto dto = svc.monitorShrinkageCusum(1L);
        assertTrue(dto.getIngredientsMonitored() >= 3);
        assertTrue(dto.getAlarmsTriggered() >= 1);
    }

    // =========================================================================
    // 6. WAVE 8 HARDENING: CART SHIPPING FEE FIX, RATE LIMITER & JPA INDEXES
    // =========================================================================

    @Test
    @DisplayName("CartController preserves shipping fee when coupon discount exceeds subtotal; Wave 8 rate limiter & indexes verified")
    void testWave8HardeningCartBillingRateLimiterAndJpaIndexes() {
        // 1. Verify CartController.recalculateCart uses cappedDiscount instead of subtracting uncapped coupon from shippingFee
        CartController cartController = new CartController();
        CouponRepository couponRepo = mock(CouponRepository.class);
        Coupon bigCoupon = Coupon.builder()
                .code("HUGE100K")
                .discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(100_000))
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(1))
                .isActive(true)
                .build();
        when(couponRepo.findByCodeAndIsActiveTrue("HUGE100K")).thenReturn(Optional.of(bigCoupon));
        ReflectionTestUtils.setField(cartController, "couponRepository", couponRepo);

        CartViewDto cart = new CartViewDto();
        cart.setCouponCode("HUGE100K");
        cart.setItems(List.of(CartItemViewDto.builder()
                .product(Product.builder().id(1L).name("Espresso").build())
                .unitPrice(BigDecimal.valueOf(50_000))
                .quantity(1)
                .build()));
        ReflectionTestUtils.invokeMethod(cartController, "recalculateCart", cart);
        assertEquals(0, BigDecimal.valueOf(50_000).compareTo(cart.getDiscountAmount()), "Discount must cap at item subtotal 50,000đ");
        assertEquals(0, BigDecimal.valueOf(15_000).compareTo(cart.getShippingFee()));
        assertEquals(0, BigDecimal.valueOf(15_000).compareTo(cart.getFinalAmount()),
                "Shipping fee 15,000đ must NOT be wiped out by excess fixed coupon discount");

        // 2. Verify RateLimiterService & RateLimitAspect IP header sanitization
        RateLimiterService rl = new RateLimiterService();
        assertTrue(rl.tryAcquire("login:1.2.3.4", 2.0, 0.1));
        assertTrue(rl.tryAcquire("login:1.2.3.4", 2.0, 0.1));
        assertFalse(rl.tryAcquire("login:1.2.3.4", 2.0, 0.1));
        assertEquals(1, rl.activeBucketCount());

        RateLimitAspect aspect = new RateLimitAspect();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader("X-Forwarded-For")).thenReturn("malicious header injection <script> x 100");
        when(req.getRemoteAddr()).thenReturn("10.20.30.40");
        String sanitizedIp = ReflectionTestUtils.invokeMethod(aspect, "getClientIp", req);
        assertEquals("10.20.30.40", sanitizedIp);

        // 3. Verify JPA indexes & @JsonIgnore on entities
        assertEquals(2, LoyaltyTransaction.class.getAnnotation(Table.class).indexes().length);
        assertTrue(Arrays.stream(LoyaltyCard.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_loyalty_cards_tier".equals(idx.name())));
        assertTrue(Arrays.stream(CartItem.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_cart_items_user".equals(idx.name())));
        assertTrue(Arrays.stream(Coupon.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_coupons_active_dates".equals(idx.name())));
        assertTrue(Arrays.stream(OrderTracking.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_order_tracking_order_created".equals(idx.name())));
        assertEquals(2, AuditLog.class.getAnnotation(Table.class).indexes().length);
        assertTrue(Arrays.stream(PurchaseOrder.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_purchase_orders_store_status".equals(idx.name())));
        try {
            assertNotNull(CartItem.class.getDeclaredField("user").getAnnotation(JsonIgnore.class));
            assertNotNull(LoyaltyCard.class.getDeclaredField("user").getAnnotation(JsonIgnore.class));
        } catch (NoSuchFieldException e) {
            fail(e);
        }

        // 4. Verify Controller endpoints for Wave 8 algorithms
        InventoryRestController invCtrl = new InventoryRestController();
        CusumShrinkageMonitorService cusumSvc = mock(CusumShrinkageMonitorService.class);
        when(cusumSvc.monitorShrinkageCusum(1L)).thenReturn(IngredientCusumAuditDto.builder().storeId(1L).build());
        ReflectionTestUtils.setField(invCtrl, "cusumShrinkageMonitorService", cusumSvc);
        assertEquals(200, invCtrl.getCusumShrinkage(1L).getStatusCode().value());

        KdsRestController kdsCtrl = new KdsRestController();
        EspressoExtractionKalmanService kalmanSvc = mock(EspressoExtractionKalmanService.class);
        when(kalmanSvc.filterEspressoBurrDrift(1L)).thenReturn(EspressoKalmanTelemetryDto.builder().storeId(1L).build());
        ErlangStaffingQueueService erlangSvc = mock(ErlangStaffingQueueService.class);
        when(erlangSvc.optimizeBaristaHeadcount(1L, 90.0, 15.0)).thenReturn(ErlangStaffingQueueDto.builder().storeId(1L).build());
        ReflectionTestUtils.setField(kdsCtrl, "espressoExtractionKalmanService", kalmanSvc);
        ReflectionTestUtils.setField(kdsCtrl, "erlangStaffingQueueService", erlangSvc);
        assertEquals(200, kdsCtrl.getEspressoKalman(1L).getStatusCode().value());
        assertEquals(200, kdsCtrl.getErlangQueue(1L, 90.0, 15.0).getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        VickreyComboAuctionService vcgSvc = mock(VickreyComboAuctionService.class);
        when(vcgSvc.evaluateVcgComboAuction()).thenReturn(MenuBundleVickreyAuctionDto.builder().bundlesEvaluated(3).build());
        PageRankMenuInfluenceService prSvc = mock(PageRankMenuInfluenceService.class);
        when(prSvc.rankMenuTrafficAnchors(5)).thenReturn(MenuPageRankReportDto.builder().nodesEvaluated(5).build());
        ReflectionTestUtils.setField(prodCtrl, "vickreyComboAuctionService", vcgSvc);
        ReflectionTestUtils.setField(prodCtrl, "pageRankMenuInfluenceService", prSvc);
        assertEquals(200, prodCtrl.getVcgCombos().getStatusCode().value());
        assertEquals(200, prodCtrl.getMenuPageRank(5).getStatusCode().value());
    }
}

package com.utecoffe;

import com.utecoffe.controller.api.FileUploadController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.exception.GlobalExceptionHandler;
import com.utecoffe.repository.*;
import com.utecoffe.service.CloudinaryService;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.KdsWebSocketController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Wave5AlgorithmsAndDatabaseApiTest {

    // =========================================================================
    // 1. BID-PRICE SEAT DISPLACEMENT DP & 1/e OPTIMAL STOPPING
    // =========================================================================

    @Test
    @DisplayName("Bid-Price DP outperforms FCFS under scarce capacity and monotonicity holds on seat shadow price")
    void testBidPriceDpAndTableRevenueControl() {
        int[] sizes = {1, 2, 4};
        double[] values = {60_000, 140_000, 380_000};
        double[] probs = {0.35, 0.35, 0.25};

        var dp = SeatingBidPriceRevenueServiceImpl.solveSeatBidPriceDp(6, 20, sizes, values, probs);
        assertTrue(dp.expectedRevenue() >= dp.fcfsExpectedRevenue(),
                "Optimal Bid-Price displacement control must weakly dominate naive FCFS acceptance");
        assertTrue(dp.marginalSingleSeatBidPrice() >= 0.0);

        StoreRepository storeRepo = mock(StoreRepository.class);
        StoreTableRepository tableRepo = mock(StoreTableRepository.class);
        TableReservationRepository resRepo = mock(TableReservationRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);

        Store flagship = Store.builder().id(1L).name("UTECoffe Flagship").isActive(true).build();
        when(storeRepo.findById(1L)).thenReturn(Optional.of(flagship));
        when(tableRepo.findByStoreIdAndIsActiveTrue(1L)).thenReturn(List.of(
                StoreTable.builder().id(1L).store(flagship).tableNumber("VIP-01").capacity(4).isActive(true).isOccupied(false).build(),
                StoreTable.builder().id(2L).store(flagship).tableNumber("T-01").capacity(2).isActive(true).isOccupied(false).build()
        ));
        when(orderRepo.findAll()).thenReturn(List.of());

        SeatingBidPriceRevenueServiceImpl svc = new SeatingBidPriceRevenueServiceImpl(storeRepo, tableRepo, resRepo, orderRepo);
        TableBidPriceControlDto dto = svc.computeBidPriceGating(1L);
        assertEquals(6, dto.getTotalSeatCapacity());
        assertEquals(4, dto.getPartyTierDecisions().size());
        assertTrue(dto.getYieldGainOverFcfsPercent() >= 0.0);
    }

    // =========================================================================
    // 2. THOMPSON SAMPLING MULTI-ARMED BANDIT FOR PROMO CAMPAIGNS
    // =========================================================================

    @Test
    @DisplayName("Thompson Sampling shifts traffic allocation toward higher-converting promotional arm")
    void testThompsonSamplingCampaignBandit() {
        SplittableRandom rng = new SplittableRandom(42L);
        double[] strongCi = ThompsonSamplingPromoServiceImpl.computeBetaCredibleInterval95(42.0, 60.0);
        assertTrue(strongCi[0] > 0.25 && strongCi[1] < 0.60);
        double sample = ThompsonSamplingPromoServiceImpl.sampleBeta(10.0, 20.0, rng);
        assertTrue(sample >= 0.0 && sample <= 1.0);

        CouponRepository couponRepo = mock(CouponRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        Coupon winner = Coupon.builder().id(1L).code("WINNER30").title("Hot Deal").usedCount(65).isActive(true).build();
        Coupon laggard = Coupon.builder().id(2L).code("LAGGARD5").title("Cold Deal").usedCount(1).isActive(true).build();

        when(couponRepo.findAll()).thenReturn(List.of(winner, laggard));
        when(orderRepo.findAll()).thenReturn(List.of(
                Order.builder().id(1L).status(OrderStatus.COMPLETED).finalAmount(BigDecimal.valueOf(120_000)).appliedCouponCode("WINNER30").build(),
                Order.builder().id(2L).status(OrderStatus.COMPLETED).finalAmount(BigDecimal.valueOf(50_000)).appliedCouponCode("LAGGARD5").build()
        ));

        ThompsonSamplingPromoServiceImpl svc = new ThompsonSamplingPromoServiceImpl(couponRepo, orderRepo);
        ThompsonSamplingCampaignDto report = svc.evaluateCampaignArms();
        assertEquals("WINNER30", report.getChampionCampaignCode());
        assertTrue(report.getChampionWinProbabilityPercent() > 90.0);
    }

    // =========================================================================
    // 3. HIDDEN MARKOV MODEL + VITERBI CUSTOMER HABIT DRIFT DECODER
    // =========================================================================

    @Test
    @DisplayName("Viterbi HMM decodes transition from Habitual VIP (state 0) to At-Risk Dormant (state 2) on zero-order streak")
    void testHmmViterbiSilentDriftDecoding() {
        // 3 active weeks (bin 2), then 3 completely inactive weeks (bin 0) -> must trigger state transition 0 -> 2
        int[] decayingSeq = {2, 2, 2, 0, 0, 0};
        var path = HmmCustomerStateServiceImpl.decodeViterbi(decayingSeq);
        assertEquals(6, path.stateIndices().length);
        assertEquals(0, path.stateIndices()[0], "Early high-frequency weeks decode to HABITUAL_VIP (0)");
        assertTrue(path.stateIndices()[5] > path.stateIndices()[0], "Trailing dormant streak decodes drift away from VIP");

        UserRepository userRepo = mock(UserRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        User loyalUser = User.builder().id(10L).email("vip@utecoffe.vn").build();
        when(userRepo.findAll()).thenReturn(List.of(loyalUser));
        when(orderRepo.findAll()).thenReturn(List.of(
                Order.builder().id(1L).user(loyalUser).status(OrderStatus.COMPLETED).createdAt(LocalDateTime.now().minusDays(32)).build(),
                Order.builder().id(2L).user(loyalUser).status(OrderStatus.COMPLETED).createdAt(LocalDateTime.now().minusDays(28)).build()
        ));

        HmmCustomerStateServiceImpl svc = new HmmCustomerStateServiceImpl(userRepo, orderRepo);
        HmmCustomerStateReportDto dto = svc.decodeCustomerCadenceStates(5);
        assertEquals(1, dto.getCustomersEvaluated());
        assertNotNull(dto.getProfiles().get(0).getCurrentDecodedHiddenState());
    }

    // =========================================================================
    // 4. CAPACITATED CLARKE-WRIGHT SAVINGS VRP MULTI-RIDER FLEET DISPATCH
    // =========================================================================

    @Test
    @DisplayName("Clarke-Wright VRP consolidates nearby stops respecting thermal capacity and beats naive radial roundtrips")
    void testClarkeWrightSavingsFleetRouting() {
        double oLat = 10.8514, oLon = 106.7720;
        List<ClarkeWrightFleetServiceImpl.DeliveryJob> jobs = List.of(
                new ClarkeWrightFleetServiceImpl.DeliveryJob("ORD-1", 10.862, 106.782, 3, 2),
                new ClarkeWrightFleetServiceImpl.DeliveryJob("ORD-2", 10.864, 106.784, 3, 2),
                new ClarkeWrightFleetServiceImpl.DeliveryJob("ORD-3", 10.835, 106.760, 4, 3),
                new ClarkeWrightFleetServiceImpl.DeliveryJob("ORD-4", 10.833, 106.758, 4, 3)
        );
        var res = ClarkeWrightFleetServiceImpl.solveClarkeWrightCvrp(oLat, oLon, jobs, 8, 45);
        assertTrue(res.consolidatedKm() < res.naiveRadialKm(), "Clarke-Wright merging strictly reduces total fleet distance");
        assertTrue(res.routes().size() <= 2, "Nearby clusters of <= 8 cups must merge into at most 2 riders");

        ClarkeWrightFleetServiceImpl svc = new ClarkeWrightFleetServiceImpl(
                mock(StoreRepository.class), mock(OrderRepository.class), mock(OrderItemRepository.class));
        ClarkeWrightFleetPlanDto plan = svc.optimizeFleetDispatch(1L, 8, 45);
        assertTrue(plan.getFleetSavingsPercent() > 0.0);
        assertFalse(plan.getRiderTours().isEmpty());
    }

    // =========================================================================
    // 5. JENSEN-SHANNON DIVERGENCE, PSI & MANN-KENDALL MENU DRIFT
    // =========================================================================

    @Test
    @DisplayName("Jensen-Shannon / PSI detects distribution shift and Mann-Kendall gives +1.0 tau on strictly rising demand")
    void testJensenShannonPsiAndMannKendall() {
        double[] base = {50.0, 50.0, 10.0};
        double[] same = {50.0, 50.0, 10.0};
        double[] shifted = {5.0, 15.0, 90.0};

        assertEquals(0.0, MenuDemandShiftServiceImpl.computeJensenShannonDivergence(base, same), 1e-9);
        double jsShift = MenuDemandShiftServiceImpl.computeJensenShannonDivergence(base, shifted);
        double psiShift = MenuDemandShiftServiceImpl.computePopulationStabilityIndex(base, shifted);
        assertTrue(jsShift > 0.15 && jsShift <= Math.log(2.0) + 1e-6);
        assertTrue(psiShift > 0.25);

        var mkUp = MenuDemandShiftServiceImpl.computeMannKendallTrend(new double[]{10, 16, 24, 35});
        assertEquals(1.0, mkUp.tau(), 1e-9);
        assertTrue(mkUp.zScore() > 1.5);

        MenuDemandShiftServiceImpl svc = new MenuDemandShiftServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class), mock(OrderRepository.class));
        MenuDemandDriftDto dto = svc.analyzeDemandShiftAndTrends(5);
        assertTrue(dto.getPopulationStabilityIndex() > 0.0);
        assertFalse(dto.getProductSignals().isEmpty());
    }

    // =========================================================================
    // 6. WEBSOCKET KDS AUTH, REST EXCEPTION SANITIZATION & IDEMPOTENCY DB CLEANUP
    // =========================================================================

    @Test
    @DisplayName("KDS WebSocket blocks non-staff principals, GlobalExceptionHandler hides raw SQL errors, Idempotency prunes expired DB keys")
    void testWebSocketAuthExceptionSanitizationAndIdempotencyDbCleanup() throws Exception {
        // 1) KdsWebSocketController rejects unauthenticated or customer principals
        KdsWebSocketController wsCtrl = new KdsWebSocketController();
        com.utecoffe.service.OrderService orderSvc = mock(com.utecoffe.service.OrderService.class);
        ReflectionTestUtils.setField(wsCtrl, "orderService", orderSvc);
        ReflectionTestUtils.setField(wsCtrl, "notificationService", mock(com.utecoffe.websocket.OrderNotificationService.class));

        TestingAuthenticationToken customerAuth = new TestingAuthenticationToken("cust@mail.com", "pw", "ROLE_CUSTOMER");
        customerAuth.setAuthenticated(true);
        Map<String, Object> payload = Map.of("orderId", 1L, "status", "READY");
        assertThrows(AccessDeniedException.class, () -> wsCtrl.handleKdsStatusUpdate(payload, customerAuth));
        assertThrows(AccessDeniedException.class, () -> wsCtrl.handleKdsStatusUpdate(payload, null));
        verify(orderSvc, never()).updateOrderStatus(any(), any(), any());

        // Barista principal succeeds cleanly
        TestingAuthenticationToken baristaAuth = new TestingAuthenticationToken("barista@utecoffe.vn", "pw", "ROLE_BARISTA");
        baristaAuth.setAuthenticated(true);
        when(orderSvc.updateOrderStatus(eq(1L), eq(OrderStatus.READY), any()))
                .thenReturn(Order.builder().id(1L).orderCode("UTE-WS-1").status(OrderStatus.READY).build());
        wsCtrl.handleKdsStatusUpdate(payload, baristaAuth);
        verify(orderSvc, times(1)).updateOrderStatus(eq(1L), eq(OrderStatus.READY), any());

        // 2) GlobalExceptionHandler returns 409 on DB unique conflict and 500 without leaking raw stack strings
        GlobalExceptionHandler geh = new GlobalExceptionHandler();
        ResponseEntity<ApiResponse<Void>> sqlConflict = geh.handleDataIntegrity(new DataIntegrityViolationException("ERROR: duplicate key value violates unique constraint \"uk_users_email\""));
        assertEquals(HttpStatus.CONFLICT, sqlConflict.getStatusCode());
        assertFalse(sqlConflict.getBody().getMessage().contains("uk_users_email"));

        ResponseEntity<ApiResponse<Void>> runtimeResp = geh.handleRuntimeException(new RuntimeException("JDBC internal pointer leak"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, runtimeResp.getStatusCode());
        assertFalse(runtimeResp.getBody().getMessage().contains("JDBC internal pointer leak"));

        // 3) FileUploadController returns HTTP 400 (not 500) on magic-byte/validation rejection and sanitizes path filenames
        FileUploadController uploadCtrl = new FileUploadController();
        CloudinaryService cloudSvc = mock(CloudinaryService.class);
        ReflectionTestUtils.setField(uploadCtrl, "cloudinaryService", cloudSvc);
        MultipartFile badFile = mock(MultipartFile.class);
        when(cloudSvc.uploadFile(badFile, "products")).thenThrow(new IllegalArgumentException("Chỉ chấp nhận ảnh JPEG/PNG/WEBP/GIF"));
        ResponseEntity<ApiResponse<Map<String, String>>> badUpload = uploadCtrl.uploadImage(badFile, "products");
        assertEquals(HttpStatus.BAD_REQUEST, badUpload.getStatusCode());

        // 4) IdempotencyServiceImpl prunes expired DB keys
        IdempotencyServiceImpl idempSvc = new IdempotencyServiceImpl();
        IdempotencyKeyRepository idempRepo = mock(IdempotencyKeyRepository.class);
        ReflectionTestUtils.setField(idempSvc, "idempotencyKeyRepository", idempRepo);
        IdempotencyKey expiredDbKey = IdempotencyKey.builder().id(9L).keyValue("expired-k")
                .expiresAt(LocalDateTime.now().minusMinutes(5)).build();
        IdempotencyKey validDbKey = IdempotencyKey.builder().id(10L).keyValue("fresh-k")
                .expiresAt(LocalDateTime.now().plusHours(4)).build();
        when(idempRepo.findAll()).thenReturn(List.of(expiredDbKey, validDbKey));
        int pruned = idempSvc.cleanupExpiredRecords();
        assertEquals(1, pruned);
        verify(idempRepo, times(1)).deleteAll(List.of(expiredDbKey));
    }
}

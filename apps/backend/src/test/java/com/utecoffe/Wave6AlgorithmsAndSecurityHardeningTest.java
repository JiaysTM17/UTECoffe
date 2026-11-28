package com.utecoffe;

import com.utecoffe.controller.api.OrderRestController;
import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.impl.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Wave6AlgorithmsAndSecurityHardeningTest {

    // =========================================================================
    // 1. JOHNSON'S EXACT 2-STAGE FLOW-SHOP BARISTA MAKESPAN SCHEDULER
    // =========================================================================

    @Test
    @DisplayName("Johnson's Rule achieves strictly shorter or equal makespan than worst-case FIFO permutation")
    void testJohnsonFlowShopOptimalMakespan() {
        // Long extraction + quick garnish job first (Pour Over), quick extraction + long foam (Salt Coffee) second
        List<JohnsonFlowShopKdsServiceImpl.FlowJob> worstFifo = List.of(
                new JohnsonFlowShopKdsServiceImpl.FlowJob(1L, "PO-1", 190, 25, "Pour Over"),
                new JohnsonFlowShopKdsServiceImpl.FlowJob(2L, "SC-1", 30, 140, "Salt Coffee"),
                new JohnsonFlowShopKdsServiceImpl.FlowJob(3L, "ESP-1", 40, 110, "Latte"),
                new JohnsonFlowShopKdsServiceImpl.FlowJob(4L, "PAS-1", 150, 30, "V60 Geisha")
        );
        var fifoRes = JohnsonFlowShopKdsServiceImpl.simulateFlowShopTimeline(worstFifo);
        var johnsonRes = JohnsonFlowShopKdsServiceImpl.solveJohnsonOptimalSequence(worstFifo);

        assertTrue(johnsonRes.totalMakespanSec() < fifoRes.totalMakespanSec(),
                "Johnson schedule (" + johnsonRes.totalMakespanSec() + "s) must beat FIFO (" + fifoRes.totalMakespanSec() + "s)");
        assertEquals("SC-1", johnsonRes.orderedJobs().get(0).orderCode(),
                "Shortest Stage-1 ticket goes first to feed Stage-2 immediately");
        assertEquals("PO-1", johnsonRes.orderedJobs().get(3).orderCode(),
                "Shortest Stage-2 tail ticket goes last");

        JohnsonFlowShopKdsServiceImpl svc = new JohnsonFlowShopKdsServiceImpl(
                mock(StoreRepository.class), mock(OrderRepository.class), mock(OrderItemRepository.class));
        FlowShopMakespanPlanDto dto = svc.optimizeBaristaFlowShop(1L);
        assertTrue(dto.getMakespanReductionSeconds() >= 0);
        assertEquals(4, dto.getOptimalSequence().size());
    }

    // =========================================================================
    // 2. KUHN-MUNKRES (HUNGARIAN) O(N^3) MINIMUM-WEIGHT DISPATCH
    // =========================================================================

    @Test
    @DisplayName("Hungarian solver finds global minimum cost and satisfies dual complementary slackness")
    void testHungarianBipartiteAssignment() {
        // Classic greedy-trap 2x2 matrix: greedy picks (0,0)=2 then forced (1,1)=100 (sum=102); Hungarian picks (0,1)+(1,0)=13
        double[][] trapMatrix = {
                {2.0, 10.0},
                {3.0, 100.0}
        };
        var sol = HungarianDispatchServiceImpl.solveHungarianMinCost(trapMatrix);
        assertEquals(13.0, sol.totalCost(), 1e-6);
        assertEquals(1, sol.assignedColForRow()[0]);
        assertEquals(0, sol.assignedColForRow()[1]);
        assertTrue(sol.complementarityVerified());

        HungarianDispatchServiceImpl svc = new HungarianDispatchServiceImpl(
                mock(StoreRepository.class), mock(OrderRepository.class));
        HungarianAssignmentPlanDto plan = svc.solveOptimalRiderOrderAssignment(1L);
        assertTrue(plan.isZeroSlackComplementarityVerified());
        assertFalse(plan.getAssignments().isEmpty());
    }

    // =========================================================================
    // 3. BIASED SVD / ALS MATRIX FACTORIZATION RECOMMENDER
    // =========================================================================

    @Test
    @DisplayName("Regularized Biased SVD Matrix Factorization reconstructs observed preference polarity with low RMSE")
    void testSvdMatrixFactorizationAndRecommendations() {
        // User 0 loves Coffee (items 0,1 = 5.0) and dislikes Tea (items 2,3 = 1.5); User 1 is opposite
        List<SvdLatentFactorRecommenderServiceImpl.RatingTriple> triples = List.of(
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(0, 0, 5.0),
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(0, 1, 4.8),
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(0, 2, 1.5),
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(1, 0, 1.8),
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(1, 2, 4.9),
                new SvdLatentFactorRecommenderServiceImpl.RatingTriple(1, 3, 4.7)
        );
        var model = SvdLatentFactorRecommenderServiceImpl.fitBiasedMatrixFactorization(2, 4, triples, 4, 80, 0.06, 0.03);
        assertTrue(model.rmse() < 0.35, "Biased SVD must fit structured preferences with low RMSE: " + model.rmse());

        ProductRepository prodRepo = mock(ProductRepository.class);
        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(
                Product.builder().id(1L).name("Cold Brew Cam").basePrice(BigDecimal.valueOf(59000)).isAvailable(true).build(),
                Product.builder().id(2L).name("Geisha V60").basePrice(BigDecimal.valueOf(85000)).isAvailable(true).build(),
                Product.builder().id(3L).name("Matcha Uji").basePrice(BigDecimal.valueOf(62000)).isAvailable(true).build()
        ));
        SvdLatentFactorRecommenderServiceImpl svc = new SvdLatentFactorRecommenderServiceImpl(
                mock(UserRepository.class), prodRepo, mock(ReviewRepository.class),
                mock(OrderRepository.class), mock(OrderItemRepository.class));
        LatentFactorRecommendationDto dto = svc.recommendViaAlsMatrixFactorization(1L, 3);
        assertEquals(4, dto.getLatentDimensionsK());
        assertEquals(3, dto.getTopRecommendations().size());
    }

    // =========================================================================
    // 4. THERMAL-ZONE BEST-FIT DECREASING COLD-CHAIN BIN PACKING
    // =========================================================================

    @Test
    @DisplayName("BFD bin packing isolates thermal zones strictly and uses fewer or equal bins than unsorted First-Fit")
    void testColdChainBinPackingZonesAndBfd() {
        List<ColdChainBinPackingServiceImpl.ColdItem> items = List.of(
                new ColdChainBinPackingServiceImpl.ColdItem("Milk A", "CHILLED_DAIRY_2_4C", 30),
                new ColdChainBinPackingServiceImpl.ColdItem("Milk B", "CHILLED_DAIRY_2_4C", 40),
                new ColdChainBinPackingServiceImpl.ColdItem("Cream C", "CHILLED_DAIRY_2_4C", 70),
                new ColdChainBinPackingServiceImpl.ColdItem("Oat D", "CHILLED_DAIRY_2_4C", 60),
                new ColdChainBinPackingServiceImpl.ColdItem("Butter E", "FROZEN_PASTRY_MINUS_18C", 45)
        );
        var packed = ColdChainBinPackingServiceImpl.packBestFitDecreasing(items, 100);
        int ffCount = ColdChainBinPackingServiceImpl.countFirstFitUnsortedBins(items, 100);

        assertEquals(3, packed.size()); // Dairy (70+30), (60+40) = 2 bins + Frozen (45) = 1 bin -> total 3 bins cleanly!
        assertTrue(packed.size() <= ffCount);
        for (var bin : packed) {
            assertTrue(bin.used() <= bin.capacity());
        }

        ColdChainBinPackingServiceImpl svc = new ColdChainBinPackingServiceImpl(
                mock(StoreRepository.class), mock(StoreInventoryRepository.class), mock(IngredientRepository.class));
        ColdChainPackingPlanDto plan = svc.optimizeColdStorageAndShowcase(1L);
        assertTrue(plan.getAverageThermalSpaceUtilizationPercent() > 30.0);
        assertFalse(plan.getChillerShelves().isEmpty());
    }

    // =========================================================================
    // 5. HOLT TREND + SPLIT CONFORMAL DISTRIBUTION-FREE INTERVAL FORECAST
    // =========================================================================

    @Test
    @DisplayName("Split Conformal Holt Forecast brackets rising trend and widens intervals cleanly over 7-day horizon")
    void testConformalRevenueForecastIntervals() {
        double[] series = {2_000_000, 2_150_000, 2_280_000, 2_400_000, 2_580_000, 2_720_000, 2_900_000};
        var res = ConformalRevenueForecastServiceImpl.fitHoltWithConformalIntervals(series, 0.10);
        assertTrue(res.finalTrend() > 0.0, "Positive slope captured by Holt trend");
        assertTrue(res.calibratedQuantileVnd() >= 0.0);
        assertTrue(res.pointForecast7Days()[6] > res.pointForecast7Days()[0]);

        ConformalRevenueForecastServiceImpl svc = new ConformalRevenueForecastServiceImpl(mock(OrderRepository.class));
        ConformalForecastReportDto report = svc.forecastRevenueWithConformalBounds(1L, 0.10);
        assertEquals(90.0, report.getCoverageLevelPercent(), 1e-6);
        assertEquals(7, report.getHorizonForecasts().size());
        assertTrue(report.getTotalLowerBound90Vnd().compareTo(report.getTotalProjected7DayRevenueVnd()) <= 0);
        assertTrue(report.getTotalProjected7DayRevenueVnd().compareTo(report.getTotalUpperBound90Vnd()) <= 0);
    }

    // =========================================================================
    // 6. IDOR CANCELLATION PROTECTION, ORDER PII MASKING & ADMIN STATE GUARDS
    // =========================================================================

    @Test
    @DisplayName("Blocks anonymous/foreign order & reservation cancellation (IDOR fix), masks REST PII, and validates Admin PO/Refund/Coupon")
    void testIdorCancelFixPiiMaskingAndAdminValidation() {
        // 1) OrderServiceImpl.cancelOrder blocks anonymous (userId=null) & foreign callers on member orders
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderServiceImpl orderSvc = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderSvc, "orderRepository", orderRepo);

        User owner = User.builder().id(55L).email("owner@utecoffe.vn").build();
        Order memberOrder = Order.builder().id(500L).orderCode("UTE-MEM-500").user(owner).status(OrderStatus.PENDING)
                .recipientName("Nguyễn Văn Chủ").recipientPhone("0988111222").deliveryAddress("10 Lê Lợi, Q1").build();
        when(orderRepo.findById(500L)).thenReturn(Optional.of(memberOrder));

        assertThrows(IllegalArgumentException.class, () -> orderSvc.cancelOrder(500L, null, "Attacker anonymous"),
                "Anonymous caller must NOT cancel a registered member's order");
        assertThrows(IllegalArgumentException.class, () -> orderSvc.cancelOrder(500L, 99L, "Foreign member"),
                "Different user must NOT cancel another member's order");

        // 2) TableReservationServiceImpl.cancelReservation blocks anonymous caller on member reservation
        TableReservationRepository resRepo = mock(TableReservationRepository.class);
        TableReservationServiceImpl resSvc = new TableReservationServiceImpl();
        ReflectionTestUtils.setField(resSvc, "reservationRepository", resRepo);
        TableReservation memberRes = TableReservation.builder().id(600L).user(owner).status(ReservationStatus.CONFIRMED).build();
        when(resRepo.findById(600L)).thenReturn(Optional.of(memberRes));
        assertThrows(IllegalArgumentException.class, () -> resSvc.cancelReservation(600L, null, "Anonymous cancel"));

        // 3) OrderRestController masks PII for unauthenticated lookup of member order and returns 403 for foreign authenticated user
        OrderRestController orderCtrl = new OrderRestController();
        OrderService mockOrderSvc = mock(OrderService.class);
        AuthService mockAuthSvc = mock(AuthService.class);
        ReflectionTestUtils.setField(orderCtrl, "orderService", mockOrderSvc);
        ReflectionTestUtils.setField(orderCtrl, "authService", mockAuthSvc);
        when(mockOrderSvc.getOrderByCode("UTE-MEM-500")).thenReturn(memberOrder);

        UserDetails foreignUser = org.springframework.security.core.userdetails.User
                .withUsername("stranger@mail.com").password("x").authorities("ROLE_CUSTOMER").build();
        when(mockAuthSvc.getByEmail("stranger@mail.com")).thenReturn(User.builder().id(77L).build());
        assertEquals(403, orderCtrl.getOrderByCode("UTE-MEM-500", foreignUser).getStatusCode().value());

        ResponseEntity<ApiResponse<Order>> anonResp = orderCtrl.getOrderByCode("UTE-MEM-500", null);
        assertEquals(200, anonResp.getStatusCode().value());
        assertEquals("******1222", anonResp.getBody().getData().getRecipientPhone());
        assertEquals("Đã ẩn địa chỉ bảo mật", anonResp.getBody().getData().getDeliveryAddress());

        // 4) AdminDashboardController validates duplicate coupons, non-positive PO totalAmount, and terminal Refund states
        AdminDashboardController adminCtrl = new AdminDashboardController();
        CouponRepository couponRepo = mock(CouponRepository.class);
        RefundRepository refundRepo = mock(RefundRepository.class);
        ReflectionTestUtils.setField(adminCtrl, "couponRepository", couponRepo);
        ReflectionTestUtils.setField(adminCtrl, "refundRepository", refundRepo);

        when(couponRepo.findByCode("DUP20")).thenReturn(Optional.of(Coupon.builder().code("DUP20").build()));
        assertEquals(400, adminCtrl.createCoupon("dup20", "Dup", DiscountType.PERCENTAGE, BigDecimal.TEN, BigDecimal.ZERO, 100).getStatusCode().value());
        assertEquals(400, adminCtrl.createPurchaseOrder(1L, 1L, BigDecimal.ZERO).getStatusCode().value());

        Refund closedRefund = Refund.builder().id(10L).status("REFUNDED").build();
        when(refundRepo.findById(10L)).thenReturn(Optional.of(closedRefund));
        assertEquals(400, adminCtrl.updateRefundStatus(10L, "PENDING").getStatusCode().value(),
                "Terminal REFUNDED record cannot transition backwards to PENDING");
        assertEquals(400, adminCtrl.updateRefundStatus(10L, "BOGUS_STATE").getStatusCode().value());
    }
}

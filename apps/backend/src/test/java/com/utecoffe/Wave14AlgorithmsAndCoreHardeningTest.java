package com.utecoffe;

import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.dto.cart.CartViewDto;
import com.utecoffe.dto.request.ReservationRequest;
import com.utecoffe.service.IdempotencyService;
import com.utecoffe.entity.*;
import com.utecoffe.enums.LoyaltyTier;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave14AlgorithmsAndCoreHardeningTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderTrackingRepository orderTrackingRepository;
    @Mock private InventoryService inventoryService;
    @Mock private OrderNotificationService orderNotificationService;

    @Mock private LoyaltyCardRepository loyaltyCardRepository;
    @Mock private LoyaltyTransactionRepository loyaltyTransactionRepository;
    @Mock private UserRepository userRepository;

    @Mock private StoreRepository storeRepository;
    @Mock private StoreTableRepository storeTableRepository;
    @Mock private TableReservationRepository reservationRepository;

    @Mock private ProductRepository productRepository;
    @Mock private ProductSizeRepository productSizeRepository;
    @Mock private ToppingRepository toppingRepository;

    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private RefundRepository refundRepository;

    @InjectMocks private OrderServiceImpl orderService;
    @InjectMocks private LoyaltyServiceImpl loyaltyService;
    @InjectMocks private TableReservationServiceImpl reservationService;
    @InjectMocks private CartController cartController;
    @InjectMocks private AdminDashboardController adminDashboardController;

    // ------------------------------------------------------------------
    // 1. Core Hardening Tests (Wave 14)
    // ------------------------------------------------------------------

    @Test
    void testIdempotencyLongKeyOver200CharsCommitsAndUnlocksConsistently() {
        IdempotencyServiceImpl idempotencyService = new IdempotencyServiceImpl();
        String longKey = "user_99|POST|/api/v1/orders|" + "x".repeat(240);
        String payloadHash = idempotencyService.computeSha256("payload-abc");

        IdempotencyService.IdempotencyCheckResult locked = idempotencyService.checkAndLock(longKey, payloadHash);
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED, locked.getAction());

        idempotencyService.markSuccess(longKey, 200, "{\"orderCode\":\"ORD-999\"}");
        IdempotencyService.IdempotencyCheckResult replay = idempotencyService.checkAndLock(longKey, payloadHash);
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.CACHED, replay.getAction());
        assertEquals(200, replay.getHttpStatus());
        assertEquals("{\"orderCode\":\"ORD-999\"}", replay.getResponsePayload());

        String failedLongKey = "user_88|POST|/api/v1/orders|" + "y".repeat(240);
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED,
                idempotencyService.checkAndLock(failedLongKey, payloadHash).getAction());
        idempotencyService.markFailed(failedLongKey);
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED,
                idempotencyService.checkAndLock(failedLongKey, payloadHash).getAction(),
                "markFailed must release bounded SHA-256 key so client can retry immediately");

        String legacyLongKey = "legacy|" + "z".repeat(240);
        assertTrue(idempotencyService.acquireIdempotencyLock(legacyLongKey, "req"));
        idempotencyService.commitIdempotencyResult(legacyLongKey, "{\"ok\":true}");
        assertEquals("{\"ok\":true}", idempotencyService.getCachedResponse(legacyLongKey));
    }

    @Test
    void testOrderUpdateAndCancelUsePessimisticLockAndThrow404NoSuchElement() {
        User owner = User.builder().id(10L).fullName("Minh").build();
        Order order = Order.builder()
                .id(55L)
                .orderCode("ORD-LOCK-55")
                .user(owner)
                .orderType(OrderType.TAKE_AWAY)
                .status(OrderStatus.PENDING)
                .finalAmount(BigDecimal.valueOf(50000))
                .build();

        when(orderRepository.findWithLockById(55L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderTrackingRepository.save(any(OrderTracking.class))).thenAnswer(inv -> inv.getArgument(0));

        Order cancelled = orderService.cancelOrder(55L, 10L, "Đổi món khác");
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        verify(orderRepository, atLeast(2)).findWithLockById(55L);

        when(orderRepository.findWithLockById(999L)).thenReturn(Optional.empty());
        when(orderRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> orderService.updateOrderStatus(999L, OrderStatus.CONFIRMED, null));
    }

    @Test
    void testLoyaltyPointsHandlesNegativeAndRoundingAndLockedCardLookup() {
        User u = User.builder().id(7L).build();
        LoyaltyCard card = LoyaltyCard.builder().id(1L).user(u).tier(LoyaltyTier.GOLD).pointsBalance(200).lifetimePoints(1600).build();
        when(loyaltyCardRepository.findWithLockByUserId(7L)).thenReturn(Optional.of(card));

        Order negativeOrder = Order.builder().user(u).finalAmount(BigDecimal.valueOf(-25000)).build();
        assertEquals(0, loyaltyService.calculatePointsEarned(negativeOrder));

        Order validOrder = Order.builder().user(u).finalAmount(BigDecimal.valueOf(39999)).build();
        // floor(39999 / 10000) = 3 basePoints * 1.5 GOLD -> 5
        assertEquals(5, loyaltyService.calculatePointsEarned(validOrder));

        LoyaltyCard resolved = loyaltyService.getOrCreateCardForUser(7L);
        assertSame(card, resolved);
        verify(loyaltyCardRepository, atLeastOnce()).findWithLockByUserId(7L);
    }

    @Test
    void testTableReservationMissingStoreThrowsNoSuchElementAndLocksBestCandidate() {
        ReservationRequest missingReq = new ReservationRequest();
        missingReq.setStoreId(404L);
        missingReq.setGuestCount(2);
        when(storeRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class,
                () -> reservationService.createReservationWithZone(missingReq, 1L, "LOUNGE"));

        Store store = Store.builder().id(1L).name("UTECoffe Hub").isActive(true).build();
        StoreTable loungeTable = StoreTable.builder().id(21L).store(store).tableNumber("L-04").capacity(4).isActive(true).build();
        LocalDateTime reqTime = LocalDateTime.now().plusHours(4);
        ReservationRequest autoReq = new ReservationRequest();
        autoReq.setStoreId(1L);
        autoReq.setGuestCount(3);
        autoReq.setReservationTime(reqTime);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(reservationRepository.findByStoreId(1L)).thenReturn(Collections.emptyList());
        when(storeTableRepository.findByStoreIdAndIsActiveTrue(1L)).thenReturn(List.of(loungeTable));
        when(storeTableRepository.findWithLockById(21L)).thenReturn(Optional.of(loungeTable));
        when(reservationRepository.save(any(TableReservation.class))).thenAnswer(inv -> inv.getArgument(0));

        TableReservation created = reservationService.createReservationWithZone(autoReq, null, "LOUNGE");
        assertEquals(loungeTable, created.getStoreTable());
        verify(storeTableRepository).findWithLockById(21L);
    }

    @Test
    void testCartControllerSeparatesItemsWithDifferentNotesAndBoundsNoteLength() {
        Product drink = Product.builder().id(3L).name("Latte Hạt Dẻ").basePrice(BigDecimal.valueOf(45000)).isAvailable(true).build();
        when(productRepository.findById(3L)).thenReturn(Optional.of(drink));
        when(productSizeRepository.findByProductId(3L)).thenReturn(Collections.emptyList());

        MockHttpSession session = new MockHttpSession();
        String overlongNote = "Ít bọt sữa ".repeat(35); // > 250 chars
        cartController.addToCart(3L, "M", 100, 100, 1, null, overlongNote, session);
        cartController.addToCart(3L, "M", 100, 100, 1, null, "Không đường, tách đá riêng", session);

        CartViewDto cart = (CartViewDto) session.getAttribute("SESSION_CART");
        assertNotNull(cart);
        assertEquals(2, cart.getItems().size(), "Drinks with different notes must remain separate cart lines");
        assertTrue(cart.getItems().get(0).getNote().length() <= 250);
    }

    @Test
    void testAdminControllerRejectsInvalidPoStatusAndRefundRegression() {
        PurchaseOrder po = PurchaseOrder.builder().id(11L).orderCode("PO-ABC").status("SENT").build();
        when(purchaseOrderRepository.findById(11L)).thenReturn(Optional.of(po));
        ResponseEntity<Map<String, Object>> badPo = adminDashboardController.updatePoStatus(11L, "HACKED_STATE");
        assertEquals(400, badPo.getStatusCode().value());

        Refund ref = Refund.builder().id(12L).status("APPROVED").build();
        when(refundRepository.findById(12L)).thenReturn(Optional.of(ref));
        ResponseEntity<Map<String, Object>> badRef = adminDashboardController.updateRefundStatus(12L, "PENDING");
        assertEquals(400, badRef.getStatusCode().value());
    }

    // ------------------------------------------------------------------
    // 2. Wave 14 Enterprise OR/ML/DSP Algorithm Tests
    // ------------------------------------------------------------------

    @Test
    void testBocpdDetectsDemandRegimeSurge() {
        double[] series = {20, 21, 19, 20, 21, 20, 19, 21, 55, 62, 68};
        BayesianChangepointDemandServiceImpl.BocpdRunSummary summary =
                BayesianChangepointDemandServiceImpl.runBocpd(series, 12.0);

        assertEquals(series.length, summary.ticks().size());
        assertTrue(summary.latestMapRunLength() <= 4,
                "MAP run length must reset close to the step jump near t=8, was " + summary.latestMapRunLength());
        assertTrue(summary.ticks().get(8).changepointProb() > summary.ticks().get(5).changepointProb(),
                "Changepoint probability at step jump t=8 should exceed stationary tick t=5");
    }

    @Test
    void testTsp2OptRemovesFigureEightCrossingAndReducesDistance() {
        // Deliberately ordered rectangle corners A -> C -> B -> D (crossing diagonals)
        List<Tsp2OptDeliveryServiceImpl.GeoWaypoint> pts = List.of(
                new Tsp2OptDeliveryServiceImpl.GeoWaypoint("A", "Hub", 10.8000, 106.7000),
                new Tsp2OptDeliveryServiceImpl.GeoWaypoint("B", "Stop1", 10.8000, 106.7400),
                new Tsp2OptDeliveryServiceImpl.GeoWaypoint("C", "Stop2", 10.8400, 106.7400),
                new Tsp2OptDeliveryServiceImpl.GeoWaypoint("D", "Stop3", 10.8400, 106.7000)
        );
        int[] crossedTour = {0, 2, 1, 3}; // crossed bow-tie path A -> C -> B -> D -> A

        Tsp2OptDeliveryServiceImpl.TwoOptOutcome refined =
                Tsp2OptDeliveryServiceImpl.refineGivenTourWith2Opt(pts, crossedTour);

        assertTrue(refined.swapsApplied() >= 1);
        assertTrue(refined.optimizedDistanceKm() < refined.initialDistanceKm(),
                "2-Opt uncrossing must strictly shorten tour length");
    }

    @Test
    void testNmfFlavorTopicDecompositionIsStrictlyNonNegativeAndReconstructsWell() {
        double[][] v = {
                {0.2, 0.1, 0.9, 0.85, 0.2, 0.1},
                {0.25, 0.15, 0.85, 0.80, 0.2, 0.15},
                {0.85, 0.1, 0.1, 0.55, 0.25, 0.9},
                {0.80, 0.12, 0.15, 0.50, 0.30, 0.85},
                {0.35, 0.85, 0.15, 0.30, 0.90, 0.1},
                {0.40, 0.80, 0.12, 0.35, 0.85, 0.15}
        };

        NmfRoastFlavorTopicServiceImpl.NmfFactorization nmf =
                NmfRoastFlavorTopicServiceImpl.factorizeNonNegative(v, 3, 180);

        for (double[] row : nmf.w()) {
            for (double val : row) assertTrue(val >= 0.0);
        }
        for (double[] row : nmf.h()) {
            for (double val : row) assertTrue(val >= 0.0);
        }
        double relativeError = nmf.frobeniusError() / nmf.vNorm();
        assertTrue(relativeError < 0.20, "NMF reconstruction relative Frobenius error should be < 20%, was " + relativeError);
    }

    @Test
    void testPollaczekKhinchineVarianceReductionCutsQueueWaitTime() {
        double[] volatilePreps = {1.5, 5.5, 1.4, 5.8, 1.6, 5.2, 1.7, 5.4};
        PollaczekKhinchineQueueServiceImpl.PkMetrics metrics =
                PollaczekKhinchineQueueServiceImpl.computePollaczekKhinchine(0.22, volatilePreps);

        assertTrue(metrics.cv2() > 0.25);
        assertTrue(metrics.rho() > 0.0 && metrics.rho() < 0.95);
        assertTrue(metrics.reducedStdDevWqMinutes() < metrics.wqMinutes(),
                "Cutting service-time variance by 35% must strictly decrease M/G/1 Pollaczek-Khinchine wait time");
    }

    @Test
    void testLagrangianDualBalancesInventoryWithinGlobalCommissaryCap() {
        List<LagrangianInventoryBalancerServiceImpl.BranchDemandSpec> branches = List.of(
                new LagrangianInventoryBalancerServiceImpl.BranchDemandSpec(1L, "ThuDuc", 5.0, 50.0, 95.0, 0.1, 100.0),
                new LagrangianInventoryBalancerServiceImpl.BranchDemandSpec(2L, "Q1", 25.0, 50.0, 60.0, 0.15, 100.0),
                new LagrangianInventoryBalancerServiceImpl.BranchDemandSpec(3L, "BinhThanh", 10.0, 45.0, 88.0, 0.12, 100.0)
        );
        double cap = 120.0;
        LagrangianInventoryBalancerServiceImpl.DualRelaxationOutcome sol =
                LagrangianInventoryBalancerServiceImpl.solveLagrangianDual(branches, cap);

        double sumAlloc = Arrays.stream(sol.allocations()).sum();
        assertTrue(sumAlloc <= cap + 0.05, "Allocations must respect commissary cap");
        assertTrue(sol.dualUpperBound() >= sol.primalUtility() - 1e-6,
                "Weak duality: dual upper bound must be >= primal objective");
        assertTrue(sol.allocations()[0] > sol.allocations()[1],
                "Higher urgency store should receive strictly larger transfer allocation");
    }
}

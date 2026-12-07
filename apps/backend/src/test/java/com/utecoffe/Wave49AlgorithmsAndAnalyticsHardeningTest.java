package com.utecoffe;

import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.controller.mvc.StoreMvcController;
import com.utecoffe.dto.cart.CartItemViewDto;
import com.utecoffe.dto.cart.CartViewDto;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.response.StoreSalesPerformanceDto;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.PaymentMethod;
import com.utecoffe.repository.*;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.StoreService;
import com.utecoffe.service.TableReservationService;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave49AlgorithmsAndAnalyticsHardeningTest {

    @Mock private OrderService orderService;
    @Mock private OrderNotificationService notificationService;
    @Mock private StoreService storeService;
    @Mock private TableReservationService reservationService;
    @Mock private AuthService authService;

    @Mock private OrderRepository orderRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private PaymentRepository paymentRepository;

    @InjectMocks private CartController cartController;
    @InjectMocks private StoreMvcController storeMvcController;
    @InjectMocks private AnalyticsServiceImpl analyticsService;

    // ------------------------------------------------------------------
    // 1. Wave 49 Core Bug, N+1 & MVC Error-Handling Hardening Tests
    // ------------------------------------------------------------------

    @Test
    void testCartPlaceOrderPreservesSessionCouponWhenFormSubmitsBlankAndSkipsNullProducts() {
        MockHttpSession session = new MockHttpSession();
        Product espresso = Product.builder().id(10L).name("Espresso").basePrice(BigDecimal.valueOf(40000)).build();
        CartItemViewDto validLine = CartItemViewDto.builder()
                .id(1L).product(espresso).quantity(2).unitPrice(BigDecimal.valueOf(40000)).subtotal(BigDecimal.valueOf(80000)).build();
        CartItemViewDto brokenLine = CartItemViewDto.builder().id(2L).product(null).quantity(1).build();

        CartViewDto cart = new CartViewDto();
        cart.setItems(new ArrayList<>(List.of(validLine, brokenLine)));
        cart.setCouponCode("UTE2026");
        session.setAttribute("SESSION_CART", cart);

        Order created = Order.builder().id(99L).orderCode("ORD-CART-99").status(OrderStatus.PENDING).build();
        when(orderService.createOrder(any(OrderCreateRequest.class), any())).thenReturn(created);

        String view = cartController.placeOrder(
                1L, OrderType.DELIVERY, PaymentMethod.COD,
                "Lan", null, "0901234567", null, "1 Vo Van Ngan", null,
                "   ", // empty HTML input string must NOT erase session UTE2026 voucher
                null, mock(HttpServletRequest.class), session);

        assertEquals("redirect:/orders/tracking/ORD-CART-99?payment=cod", view);
        ArgumentCaptor<OrderCreateRequest> captor = ArgumentCaptor.forClass(OrderCreateRequest.class);
        verify(orderService).createOrder(captor.capture(), isNull());
        assertEquals("UTE2026", captor.getValue().getCouponCode());
        assertEquals(1, captor.getValue().getItems().size(), "Broken cart line with null product must be skipped");
    }

    @Test
    void testStoreMvcHandlesNoSuchElementGracefullyWithout500() {
        when(reservationService.createReservationWithZone(any(), isNull(), any()))
                .thenThrow(new NoSuchElementException("Chi nhánh không tồn tại"));
        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();

        String view = storeMvcController.handleReservation(
                404L, "2026-12-20", "19:00", 2, null,
                null, null, "Minh", "0901112233", "LOUNGE", null, redirectAttrs);

        assertEquals("redirect:/reservation?error=true", view);
        assertEquals("Chi nhánh không tồn tại", redirectAttrs.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void testAnalyticsServiceUsesScopedStoreQueryAndBatchPreloadingEliminatingNPlusOne() {
        assertThrows(IllegalArgumentException.class, () -> analyticsService.getStoreProductSalesAnalytics(0L));

        Store store = Store.builder().id(2L).name("Quận 1 Signature").address("Q1").build();
        Product p = Product.builder().id(5L).name("Cà Phê Sữa").build();
        Order o1 = Order.builder().id(101L).store(store).status(OrderStatus.COMPLETED).finalAmount(BigDecimal.valueOf(50000)).build();
        Order o2 = Order.builder().id(102L).store(store).status(OrderStatus.COMPLETED).finalAmount(BigDecimal.valueOf(70000)).build();

        when(storeRepository.findById(2L)).thenReturn(Optional.of(store));
        when(orderRepository.findRecentOrdersByStore(2L)).thenReturn(List.of(o1, o2));
        when(paymentRepository.findByOrderIdIn(anyCollection())).thenReturn(List.of(
                Payment.builder().order(o1).paymentMethod(PaymentMethod.COD).build(),
                Payment.builder().order(o2).paymentMethod(PaymentMethod.VNPAY).build()));
        when(orderItemRepository.findByOrderIdIn(anyCollection())).thenReturn(List.of(
                OrderItem.builder().order(o1).product(p).quantity(1).subtotal(BigDecimal.valueOf(50000)).build(),
                OrderItem.builder().order(o2).product(p).quantity(2).subtotal(BigDecimal.valueOf(70000)).build()));

        StoreSalesPerformanceDto dto = analyticsService.getStoreProductSalesAnalytics(2L);
        assertEquals(2L, dto.getCompletedOrders());
        assertEquals(0, BigDecimal.valueOf(120000).compareTo(dto.getTotalRevenue()));
        assertEquals(1L, dto.getPaymentMethodBreakdown().get("TIỀN MẶT"));
        assertEquals(1L, dto.getPaymentMethodBreakdown().get("VNPAY"));
        assertEquals(3L, dto.getTopSellingProducts().get(0).getQuantitySold());
        verify(orderRepository, never()).findAll();
        verify(orderItemRepository, never()).findByOrderId(anyLong());
        verify(paymentRepository, never()).findByOrderId(anyLong());
    }

    // ------------------------------------------------------------------
    // 2. Wave 49 Enterprise OR/ML/Graph Algorithm Tests
    // ------------------------------------------------------------------

    @Test
    void testSimulatedAnnealingMinimizesEspressoExtractionEnergySubstantially() {
        SimulatedAnnealingRoastServiceImpl.ExtractionState badStart =
                new SimulatedAnnealingRoastServiceImpl.ExtractionState(86.5, 390.0, 10.8, 15.8);

        SimulatedAnnealingRoastServiceImpl.AnnealingOutcome res =
                SimulatedAnnealingRoastServiceImpl.runSimulatedAnnealing(badStart, 20.5, 0.35);

        assertTrue(res.bestEnergy() < res.initialEnergy() * 0.25,
                "SA must cut extraction loss sharply from cold/coarse start");
        assertEquals(20.5, res.predictedYieldPct(), 0.75);
    }

    @Test
    void testMenuCannibalizationRk4ModelsSubstitutePullAndComplementHaloLift() {
        double[] x0 = {30.0, 60.0, 25.0};
        double[] r = {0.40, 0.25, 0.35};
        double[] k = {65.0, 65.0, 45.0};
        // Product 0 heavily cannibalizes Product 1 (+0.35) while haloing Pastry Product 2 (-0.35)
        double[][] alpha = {
                {0.00, 0.10, -0.05},
                {0.35, 0.00,  0.00},
                {-0.35, -0.10, 0.00}
        };

        MenuCannibalizationOdeServiceImpl.Rk4Outcome rk =
                MenuCannibalizationOdeServiceImpl.integrateLotkaVolterraRk4(x0, r, k, alpha, 45);

        assertTrue(rk.equilibriumCups()[0] > x0[0], "Hero product grows toward market capacity");
        assertTrue(rk.equilibriumCups()[1] < x0[1], "Direct substitute loses share to new hero drink");
        assertTrue(rk.equilibriumCups()[2] > k[2], "Positive halo synergy lifts complement beyond standalone capacity");
    }

    @Test
    void testIsolationForestAssignsHighestScoreToExtremeOutlier() {
        double[][] pts = {
                {0.55, 0.02, 0.0},
                {0.62, 0.05, 0.0},
                {0.48, 0.00, 0.0},
                {0.70, 0.05, 0.0},
                {0.58, 0.03, 0.0},
                {0.65, 0.04, 0.0},
                {0.51, 0.01, 0.0},
                {45.0, 0.90, 1.0} // extreme anomalous point at last index
        };

        double[] scores = IsolationForestFraudServiceImpl.scorePoints(pts, 50);
        double maxNormal = 0.0;
        for (int i = 0; i < pts.length - 1; i++) {
            maxNormal = Math.max(maxNormal, scores[i]);
        }
        assertTrue(scores[pts.length - 1] > maxNormal,
                "Isolated anomaly score (" + scores[pts.length - 1] + ") must exceed every normal point (max " + maxNormal + ")");
    }

    @Test
    void testTarjanSccDistinguishesCleanDagFromCircularCycle() {
        List<List<Integer>> dag = List.of(List.of(1), List.of(2), List.of());
        SupplyBomTarjanServiceImpl.TarjanResult clean = SupplyBomTarjanServiceImpl.findStronglyConnectedComponents(3, dag);
        assertEquals(0, clean.cyclicCount());
        assertEquals(3, clean.components().size());

        List<List<Integer>> cyclic = List.of(List.of(1), List.of(2), List.of(0));
        SupplyBomTarjanServiceImpl.TarjanResult bad = SupplyBomTarjanServiceImpl.findStronglyConnectedComponents(3, cyclic);
        assertEquals(1, bad.cyclicCount());
        assertEquals(1, bad.components().size());
        assertEquals(3, bad.components().get(0).size());
    }

    @Test
    void testDtwElasticDistanceBeatsEuclideanOnPhaseShiftedOrderCurves() {
        double[] morningEarly   = {0.0, 0.2, 0.8, 1.0, 0.4, 0.0, 0.0, 0.0};
        double[] morningShifted = {0.0, 0.0, 0.0, 0.2, 0.8, 1.0, 0.4, 0.0};

        double euc = DynamicTimeWarpingTrafficServiceImpl.computeEuclideanL1(morningEarly, morningShifted);
        double dtw = DynamicTimeWarpingTrafficServiceImpl.computeDtwDistance(morningEarly, morningShifted);

        assertEquals(0.0, dtw, 1e-6, "Purely time-shifted identical curve has zero DTW distortion");
        assertTrue(euc > 1.5 && dtw < euc);
    }
}

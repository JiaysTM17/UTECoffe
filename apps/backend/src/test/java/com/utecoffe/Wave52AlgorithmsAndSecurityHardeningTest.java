package com.utecoffe;

import com.utecoffe.controller.api.FileUploadController;
import com.utecoffe.controller.api.OrderRestController;
import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Payment;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.PaymentRepository;
import com.utecoffe.security.JwtAuthenticationFilter;
import com.utecoffe.security.RateLimiterService;
import com.utecoffe.security.SecurityConfig;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave52AlgorithmsAndSecurityHardeningTest {

    @Mock private OrderService orderService;
    @Mock private VietQrService vietQrService;
    @Mock private VnPayService vnPayService;
    @Mock private MoMoPaymentService moMoPaymentService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderNotificationService notificationService;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private AuthService authService;

    @InjectMocks private PaymentRestController paymentRestController;
    @InjectMocks private FileUploadController fileUploadController;
    @InjectMocks private OrderRestController orderRestController;

    // ------------------------------------------------------------------
    // 1. Wave 52 Security, Validation & State Consistency Hardening Tests
    // ------------------------------------------------------------------

    @Test
    void testVerifyVietQrReturnsUpdatedPreparingStatusAndRejectsInvalidCodes() {
        Order pending = Order.builder().id(42L).orderCode("ORD-QR-42").status(OrderStatus.PENDING).build();
        Order preparing = Order.builder().id(42L).orderCode("ORD-QR-42").status(OrderStatus.PREPARING).build();
        Payment unpaid = Payment.builder().id(7L).status(PaymentStatus.UNPAID).build();

        when(orderService.getOrderByCode("ORD-QR-42")).thenReturn(pending);
        when(paymentRepository.findWithLockByOrderId(42L)).thenReturn(Optional.of(unpaid));
        when(orderService.getOrderById(42L)).thenReturn(pending);
        when(orderService.updateOrderStatus(eq(42L), eq(OrderStatus.PREPARING), anyString())).thenReturn(preparing);

        ResponseEntity<ApiResponse<Map<String, Object>>> okResp = paymentRestController.verifyVietQr("ORD-QR-42");
        assertEquals(200, okResp.getStatusCode().value());
        assertNotNull(okResp.getBody());
        assertEquals("PREPARING", okResp.getBody().getData().get("status"));
        verify(notificationService).notifyOrderStatusChanged(eq(preparing), anyString());
        verify(notificationService).notifyNewOrderToKds(preparing);

        ResponseEntity<ApiResponse<Map<String, Object>>> blankQr = paymentRestController.getVietQrDetails("   ");
        assertEquals(400, blankQr.getStatusCode().value());

        when(moMoPaymentService.verifySignature(any())).thenReturn(true);
        ResponseEntity<Map<String, Object>> badMomo = paymentRestController.momoCallback(
                Map.of("orderId", "../bad/path", "resultCode", "0"));
        assertEquals(400, badMomo.getStatusCode().value());
        verify(orderService, never()).getOrderByCode("../bad/path");
    }

    @Test
    void testRateLimiterGuardsNaNCapacityAndTracksBucketsCleanly() {
        RateLimiterService limiter = new RateLimiterService();

        RateLimiterService.AcquireResult nanCapResult = limiter.tryAcquireWithMeta("user:nan", Double.NaN, Double.NaN);
        assertTrue(nanCapResult.allowed(), "NaN capacity must degrade safely to 1 token instead of starving callers");

        RateLimiterService.AcquireResult first = limiter.tryAcquireWithMeta("rl_test:127.0.0.1", 2.0, 0.01);
        RateLimiterService.AcquireResult second = limiter.tryAcquireWithMeta("rl_test:127.0.0.1", 2.0, 0.01);
        RateLimiterService.AcquireResult third = limiter.tryAcquireWithMeta("rl_test:127.0.0.1", 2.0, 0.01);

        assertTrue(first.allowed());
        assertTrue(second.allowed());
        assertFalse(third.allowed());
        assertTrue(third.retryAfterSeconds() >= 1L);
    }

    @Test
    void testFileUploadControllerFailsFastOnEmptyAndSanitizesTraversalFolders() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        ResponseEntity<ApiResponse<Map<String, String>>> emptyResp = fileUploadController.uploadImage(emptyFile, "products");
        assertEquals(400, emptyResp.getStatusCode().value());
        verifyNoInteractions(cloudinaryService);

        MockMultipartFile validFile = new MockMultipartFile("file", "../evil\\logo.png", "image/png", new byte[]{1, 2, 3, 4});
        when(cloudinaryService.uploadFile(eq(validFile), eq("general")))
                .thenReturn("https://res.cloudinary.com/demo/image/upload/general/logo.png");

        ResponseEntity<ApiResponse<Map<String, String>>> okResp = fileUploadController.uploadImage(validFile, "../../etc/passwd");
        assertEquals(200, okResp.getStatusCode().value());
        assertEquals("general", okResp.getBody().getData().get("folder"));
        verify(cloudinaryService).uploadFile(validFile, "general");
    }

    @Test
    void testOrderCancelValidatesBlankCodeAndSanitizesOverlongMultilineReason() {
        ResponseEntity<ApiResponse<Order>> badReq = orderRestController.cancelOrder("   ", Map.of(), null);
        assertEquals(400, badReq.getStatusCode().value());

        Order existing = Order.builder().id(88L).orderCode("ORD-88").status(OrderStatus.PENDING).build();
        Order cancelled = Order.builder().id(88L).orderCode("ORD-88").status(OrderStatus.CANCELLED).build();
        when(orderService.getOrderByCode("ORD-88")).thenReturn(existing);
        when(orderService.cancelOrder(eq(88L), isNull(), anyString())).thenReturn(cancelled);

        String dirtyReason = "Doi mon\r\n[FAKE LOG LINE] " + "A".repeat(700);
        ResponseEntity<ApiResponse<Order>> okCancel = orderRestController.cancelOrder("ORD-88", Map.of("reason", dirtyReason), null);
        assertEquals(200, okCancel.getStatusCode().value());

        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(orderService).cancelOrder(eq(88L), isNull(), reasonCaptor.capture());
        String savedReason = reasonCaptor.getValue();
        assertTrue(savedReason.length() <= 500);
        assertFalse(savedReason.contains("\n") || savedReason.contains("\r"));
    }

    @Test
    void testSecurityHttpFirewallBlocksPathTraversalBypasses() {
        SecurityConfig cfg = new SecurityConfig();
        ReflectionTestUtils.setField(cfg, "jwtAuthenticationFilter", mock(JwtAuthenticationFilter.class));
        HttpFirewall firewall = cfg.httpFirewall();

        MockHttpServletRequest encodedDotReq = new MockHttpServletRequest("GET", "/api/products/%2e%2e/admin");
        encodedDotReq.setRequestURI("/api/products/%2e%2e/admin");
        assertThrows(RequestRejectedException.class, () -> firewall.getFirewalledRequest(encodedDotReq));

        MockHttpServletRequest doubleSlashReq = new MockHttpServletRequest("GET", "/api//admin/users");
        doubleSlashReq.setRequestURI("/api//admin/users");
        assertThrows(RequestRejectedException.class, () -> firewall.getFirewalledRequest(doubleSlashReq));

        MockHttpServletRequest cleanReq = new MockHttpServletRequest("GET", "/api/v1/algorithms/roast-pso");
        cleanReq.setRequestURI("/api/v1/algorithms/roast-pso");
        assertNotNull(firewall.getFirewalledRequest(cleanReq));
    }

    // ------------------------------------------------------------------
    // 2. Wave 52 Five New OR / ML / Auction / Optimization Engines
    // ------------------------------------------------------------------

    @Test
    void testParticleSwarmOptimizationConvergesToGlobalMinimum() {
        double[] lb = {185.0, 20.0, 12.0};
        double[] ub = {225.0, 90.0, 26.0};
        ParticleSwarmRoastServiceImpl.PsoOutcome out = ParticleSwarmRoastServiceImpl.runPso(
                lb, ub, 24, 80, 99L,
                x -> Math.pow(x[0] - 207.5, 2) + Math.pow(x[1] - 58.0, 2) + Math.pow(x[2] - 18.0, 2)
        );

        assertTrue(out.convergedBestValue() <= out.initialBestValue());
        assertTrue(out.convergedBestValue() < 0.05, "PSO must converge closely to target roaster parameters");
        assertEquals(207.5, out.globalBest()[0], 0.35);
        assertEquals(58.0, out.globalBest()[1], 0.35);
        assertEquals(18.0, out.globalBest()[2], 0.35);
    }

    @Test
    void testRidgeCholeskyRegressionRecoversTrueLinearPlaneAndRegularizesL2Norm() {
        double[][] x = {
                {1.0, 2.0}, {2.0, 1.0}, {3.0, 4.0}, {4.0, 3.0}, {5.0, 6.0}, {6.0, 2.0}
        };
        // True function y = 10 + 3*x1 - 2*x2
        double[] y = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            y[i] = 10.0 + 3.0 * x[i][0] - 2.0 * x[i][1];
        }

        RidgeDemandRegressionServiceImpl.RidgeModelOutcome nearOls =
                RidgeDemandRegressionServiceImpl.fitRidgeCholesky(x, y, 1e-6);
        assertEquals(10.0, nearOls.intercept(), 0.05);
        assertEquals(3.0, nearOls.weights()[0], 0.05);
        assertEquals(-2.0, nearOls.weights()[1], 0.05);
        assertTrue(nearOls.rSquared() > 0.999);

        RidgeDemandRegressionServiceImpl.RidgeModelOutcome regularized =
                RidgeDemandRegressionServiceImpl.fitRidgeCholesky(x, y, 25.0);
        double normOls = Math.hypot(nearOls.weights()[0], nearOls.weights()[1]);
        double normReg = Math.hypot(regularized.weights()[0], regularized.weights()[1]);
        assertTrue(normReg < normOls, "Higher lambda must shrink L2 weight magnitude");
    }

    @Test
    void testAgglomerativeWardDendrogramSeparatesFlavorGroupsCleanly() {
        List<AgglomerativeFlavorClusterServiceImpl.FlavorSample> samples = List.of(
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("Geisha", new double[]{4.9, 2.2, 3.4, 1.1, 5.0}),
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("Kenya", new double[]{4.8, 2.4, 3.2, 1.3, 4.8}),
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("BacXiu", new double[]{1.1, 4.7, 4.9, 2.0, 3.4}),
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("Caramel", new double[]{1.3, 4.5, 4.7, 2.2, 3.5}),
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("Robusta", new double[]{1.5, 4.8, 1.2, 4.9, 3.8}),
                new AgglomerativeFlavorClusterServiceImpl.FlavorSample("PhinDark", new double[]{1.2, 4.9, 1.4, 4.7, 3.9})
        );

        AgglomerativeFlavorClusterServiceImpl.WardOutcome out =
                AgglomerativeFlavorClusterServiceImpl.clusterWard(samples, 3);

        assertEquals(3, out.groups().size());
        assertEquals(3, out.merges().size());
        assertTrue(out.silhouetteScore() > 0.65, "Well-separated flavor groups must yield high Silhouette > 0.65");
        for (AgglomerativeClusterDto.ClusterGroup g : out.groups()) {
            assertEquals(2, g.getBeverageNames().size());
        }
    }

    @Test
    void testDinicMaxFlowMatchesExactBottleneckMinCut() {
        DinicColdChainFlowServiceImpl.DinicNetwork net = new DinicColdChainFlowServiceImpl.DinicNetwork(6);
        // Classic max-flow graph: min-cut = 16 + 12 = 28? Let's verify:
        // s=0->1 (16), 0->2 (13); 1->2 (10), 1->3 (12); 2->1 (4), 2->4 (14); 3->2 (9), 3->5 (20); 4->3 (7), 4->5 (4)
        // Standard CLRS Cormen example max flow = 23!
        net.addEdge(0, 1, 16);
        net.addEdge(0, 2, 13);
        net.addEdge(1, 2, 10);
        net.addEdge(1, 3, 12);
        net.addEdge(2, 1, 4);
        net.addEdge(2, 4, 14);
        net.addEdge(3, 2, 9);
        net.addEdge(3, 5, 20);
        net.addEdge(4, 3, 7);
        net.addEdge(4, 5, 4);

        DinicColdChainFlowServiceImpl.DinicResult res = net.solveMaxFlow(0, 5);
        assertEquals(23.0, res.maxFlow(), 1e-6);
        assertTrue(res.phases() >= 2);
    }

    @Test
    void testVcgShelfAuctionComputesExactExternalityPaymentsAndIsIndividuallyRational() {
        List<VcgShelfPlacementServiceImpl.Bidder> bidders = List.of(
                new VcgShelfPlacementServiceImpl.Bidder("WinnerA", 100.0),
                new VcgShelfPlacementServiceImpl.Bidder("WinnerB", 80.0),
                new VcgShelfPlacementServiceImpl.Bidder("RunnerUpC", 50.0)
        );
        List<VcgShelfPlacementServiceImpl.Slot> slots = List.of(
                new VcgShelfPlacementServiceImpl.Slot("Top", 10.0),
                new VcgShelfPlacementServiceImpl.Slot("Mid", 4.0)
        );

        VcgShelfPlacementServiceImpl.VcgOutcome out = VcgShelfPlacementServiceImpl.solveMultiSlotVcg(bidders, slots);
        // Total welfare: 100*10 + 80*4 = 1320
        assertEquals(1320.0, out.totalSocialWelfare(), 1e-6);
        // Externality for WinnerA (100): without A, B takes Top(10) and C takes Mid(4) => 80*10 + 50*4 = 1000;
        // others with A = 80*4 = 320 => pA = 1000 - 320 = 680.0
        // Externality for WinnerB (80): without B, A stays Top(10) and C takes Mid(4) => pB = 50*4 = 200.0
        assertEquals("WinnerA", out.allocations().get(0).getWinnerBidder());
        assertEquals(680.0, out.allocations().get(0).getVcgExternalityPaymentVnd(), 1e-6);
        assertEquals("WinnerB", out.allocations().get(1).getWinnerBidder());
        assertEquals(200.0, out.allocations().get(1).getVcgExternalityPaymentVnd(), 1e-6);
        assertEquals(880.0, out.totalVcgRevenue(), 1e-6);
        for (VcgShelfAuctionDto.SlotAllocation alloc : out.allocations()) {
            assertTrue(alloc.getVcgExternalityPaymentVnd() <= alloc.getExpectedGrossValueVnd());
        }
    }
}

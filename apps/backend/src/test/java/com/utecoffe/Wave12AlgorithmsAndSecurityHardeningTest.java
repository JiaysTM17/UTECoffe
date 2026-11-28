package com.utecoffe;

import com.utecoffe.aspect.AuditLogAspect;
import com.utecoffe.controller.api.InventoryRestController;
import com.utecoffe.controller.api.KdsRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.Order;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Wave12AlgorithmsAndSecurityHardeningTest {

    // =========================================================================
    // 1. EDMONDS-KARP MAX-FLOW & MIN-CUT BOTTLENECK DETECTOR
    // =========================================================================

    @Test
    @DisplayName("Edmonds-Karp computes exact Max-Flow == Min-Cut sum across saturated residual bottleneck")
    void testEdmondsKarpMaxFlowMinCutTheorem() {
        int[][] cap = {
                {0, 16, 13, 0},
                {0, 0,  10, 12},
                {0, 4,  0,  14},
                {0, 0,  0,  0}
        };
        var res = EdmondsKarpBarFlowServiceImpl.solveEdmondsKarpMaxFlowMinCut(cap, 0, 3);
        assertEquals(26, res.maxFlow());
        int minCutCapSum = res.minCutForwardEdges().stream().mapToInt(EdmondsKarpBarFlowServiceImpl.CutEdge::capacity).sum();
        assertEquals(res.maxFlow(), minCutCapSum, "Max-Flow Min-Cut Theorem equality must hold strictly");

        EdmondsKarpBarFlowServiceImpl svc = new EdmondsKarpBarFlowServiceImpl(
                mock(StoreTableRepository.class), mock(OrderRepository.class));
        StoreFlowBottleneckDto dto = svc.analyzeBarMaxFlowMinCut(1L);
        assertTrue(dto.getMaxHourlyCupsCapacity() > 0);
        assertFalse(dto.getMinCutBottleneckEdges().isEmpty());
    }

    // =========================================================================
    // 2. LINUCB CONTEXTUAL BANDIT WITH EXACT GAUSS-JORDAN MATRIX INVERSION
    // =========================================================================

    @Test
    @DisplayName("Gauss-Jordan inversion is exact and LinUCB exploration bonus widens as alpha grows")
    void testLinUcbMatrixInversionAndExploration() {
        double[][] mat = {
                {2.0, 1.0},
                {1.0, 3.0}
        };
        double[][] inv = ContextualLinUcbPairingServiceImpl.invertMatrix(mat);
        // Identity check A * A^{-1} == I
        assertEquals(1.0, mat[0][0] * inv[0][0] + mat[0][1] * inv[1][0], 1e-9);
        assertEquals(0.0, mat[0][0] * inv[0][1] + mat[0][1] * inv[1][1], 1e-9);

        double[][] xHist = {{1.0, 0.0}, {0.0, 1.0}};
        double[] yHist = {0.9, 0.2};
        double[] ctx = {1.0, 0.0};
        var lowExplore = ContextualLinUcbPairingServiceImpl.scoreLinUcbArm(xHist, yHist, ctx, 1.0, 0.2);
        var highExplore = ContextualLinUcbPairingServiceImpl.scoreLinUcbArm(xHist, yHist, ctx, 1.0, 1.5);
        assertEquals(lowExplore.expectedReward(), highExplore.expectedReward(), 1e-9);
        assertTrue(highExplore.ucbWidth() > lowExplore.ucbWidth());

        ContextualLinUcbPairingServiceImpl svc = new ContextualLinUcbPairingServiceImpl(mock(ProductRepository.class));
        LinUcbDaypartSlateDto dto = svc.recommendContextualLinUcb(9, false, 0.45);
        assertEquals(1, dto.getRankedArms().get(0).getRank());
    }

    // =========================================================================
    // 3. EXACT 2^N SHAPLEY VALUE COOPERATIVE BUNDLE ATTRIBUTION
    // =========================================================================

    @Test
    @DisplayName("Exact Shapley values satisfy Efficiency axiom (sum == grand coalition) and Dummy axiom")
    void testShapleyValueAxioms() {
        // Player 0 = 10, Player 1 = 20, Joint {0,1} = 45, Player 2 = Dummy (adds 0 everywhere)
        double[] v = new double[8];
        v[0b001] = 10;
        v[0b010] = 20;
        v[0b011] = 45;
        v[0b100] = 0;
        v[0b101] = 10;
        v[0b110] = 20;
        v[0b111] = 45;

        double[] phi = ShapleyBundleAttributionServiceImpl.computeExactShapleyValues(3, v);
        assertEquals(17.5, phi[0], 1e-6);
        assertEquals(27.5, phi[1], 1e-6);
        assertEquals(0.0, phi[2], 1e-6, "Dummy player adding zero marginal value must get Shapley 0");
        assertEquals(45.0, phi[0] + phi[1] + phi[2], 1e-6);

        ShapleyBundleAttributionServiceImpl svc = new ShapleyBundleAttributionServiceImpl(mock(OrderItemRepository.class));
        ShapleyMarginFairnessDto dto = svc.computeShapleyComboFairness();
        assertEquals(3, dto.getShapleyAttributions().size());
        assertTrue(dto.getSuperadditiveSynergyBonusVnd().doubleValue() > 0.0);
    }

    // =========================================================================
    // 4. HANN-WINDOWED DFT SPECTRAL ACOUSTIC FIRST-CRACK DETECTOR
    // =========================================================================

    @Test
    @DisplayName("DFT isolates 2.4kHz First-Crack pop spike over 250Hz mechanical drum rumble")
    void testAcousticDftFirstCrackDetection() {
        int n = 64;
        double fs = 8000.0;
        double[] crackBurst = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / fs;
            crackBurst[i] = 0.20 * Math.sin(2.0 * Math.PI * 250.0 * t)
                    + 0.90 * Math.sin(2.0 * Math.PI * 2400.0 * t);
        }
        var spec = AcousticRoastSpectralServiceImpl.analyzeWaveformSpectrum(crackBurst, fs);
        assertTrue(spec.firstCrackDetected());
        assertTrue(spec.crackBandEnergy() > spec.lowRumbleEnergy() * 5.0);
        assertTrue(spec.crackSnrDb() > 7.0);

        AcousticRoastSpectralServiceImpl svc = new AcousticRoastSpectralServiceImpl();
        AcousticFirstCrackDto dto = svc.analyzeFirstCrackSpectrum(64);
        assertTrue(dto.isFirstCrackDetected());
        assertFalse(dto.getDominantSpectralPeaks().isEmpty());
    }

    // =========================================================================
    // 5. MULTI-OBJECTIVE PARETO DOMINANCE SKYLINE & CROWDING DISTANCE
    // =========================================================================

    @Test
    @DisplayName("Pareto Skyline filters strictly dominated item while preserving multi-objective trade-off leaders")
    void testParetoSkylineDominance() {
        List<ParetoSkylineMenuServiceImpl.ObjectivePoint> pts = List.of(
                new ParetoSkylineMenuServiceImpl.ObjectivePoint(1L, "HighMargin", 50_000, 40, 60),
                new ParetoSkylineMenuServiceImpl.ObjectivePoint(2L, "HighSpeed", 30_000, 90, 95),
                new ParetoSkylineMenuServiceImpl.ObjectivePoint(3L, "Dominated", 25_000, 35, 55) // strictly worse than #1 and #2
        );
        var res = ParetoSkylineMenuServiceImpl.solveParetoSkylineAndCrowding(pts);
        assertTrue(res.nonDominated()[0]);
        assertTrue(res.nonDominated()[1]);
        assertFalse(res.nonDominated()[2], "Item 3 is strictly dominated across all 3 objectives");

        ParetoSkylineMenuServiceImpl svc = new ParetoSkylineMenuServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        ParetoSkylineMenuDto dto = svc.computeParetoMenuFrontier();
        assertTrue(dto.getParetoOptimalCount() >= 1);
    }

    // =========================================================================
    // 6. WAVE 12 HARDENING: IP HEADER VALIDATION, EMAIL CRLF, 404 & WIRING
    // =========================================================================

    @Test
    @DisplayName("AuditLogAspect & VnPay sanitize X-Forwarded-For, Email strips CRLF, missing Product/Store throws 404 NoSuchElement")
    void testWave12HardeningAndControllerWiring() {
        // 1. AuditLogAspect rejects oversized/malicious X-Forwarded-For headers
        AuditLogAspect audit = new AuditLogAspect();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader("X-Forwarded-For")).thenReturn("x".repeat(80) + ", 1.2.3.4");
        when(req.getRemoteAddr()).thenReturn("192.168.10.20");
        assertEquals("192.168.10.20", ReflectionTestUtils.invokeMethod(audit, "getClientIp", req));

        // 2. VnPayServiceImpl falls back to safe IPv4 when X-Forwarded-For is spoofed with invalid characters
        VnPayServiceImpl vnpay = new VnPayServiceImpl();
        ReflectionTestUtils.setField(vnpay, "tmnCode", "UTE01");
        ReflectionTestUtils.setField(vnpay, "hashSecret", "SECRET1234567890SECRET1234567890");
        ReflectionTestUtils.setField(vnpay, "payUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(vnpay, "returnUrl", "http://localhost:8080/cb");
        Order ord = Order.builder().orderCode("UTE-12").finalAmount(BigDecimal.valueOf(55_000)).build();
        String payUrl = vnpay.createPaymentUrl(ord, req);
        assertTrue(payUrl.contains("vnp_IpAddr=192.168.10.20"), "Spoofed XFF must be replaced by valid remoteAddr");

        // 3. EmailServiceImpl strips CR/LF from subject token to neutralize header injection
        String sanitizedSubject = EmailServiceImpl.sanitizeSubjectToken("UTE-101\r\nBcc: evil@attacker.com");
        assertFalse(sanitizedSubject.contains("\r") || sanitizedSubject.contains("\n"));

        // 4. ProductServiceImpl & StoreServiceImpl throw NoSuchElementException (404) instead of RuntimeException (500)
        ProductServiceImpl pSvc = new ProductServiceImpl();
        ProductRepository pRepo = mock(ProductRepository.class);
        when(pRepo.findById(999L)).thenReturn(Optional.empty());
        ReflectionTestUtils.setField(pSvc, "productRepository", pRepo);
        assertThrows(NoSuchElementException.class, () -> pSvc.getProductById(999L));

        StoreServiceImpl sSvc = new StoreServiceImpl();
        StoreRepository sRepo = mock(StoreRepository.class);
        when(sRepo.findById(999L)).thenReturn(Optional.empty());
        ReflectionTestUtils.setField(sSvc, "storeRepository", sRepo);
        assertThrows(NoSuchElementException.class, () -> sSvc.getStoreById(999L));

        // 5. Controller endpoints for Wave 12
        InventoryRestController invCtrl = new InventoryRestController();
        AcousticRoastSpectralService fftSvc = mock(AcousticRoastSpectralService.class);
        when(fftSvc.analyzeFirstCrackSpectrum(64)).thenReturn(AcousticFirstCrackDto.builder().firstCrackDetected(true).build());
        ReflectionTestUtils.setField(invCtrl, "acousticRoastSpectralService", fftSvc);
        assertEquals(200, invCtrl.getRoastAcousticFft(64).getStatusCode().value());

        KdsRestController kdsCtrl = new KdsRestController();
        EdmondsKarpBarFlowService flowSvc = mock(EdmondsKarpBarFlowService.class);
        when(flowSvc.analyzeBarMaxFlowMinCut(1L)).thenReturn(StoreFlowBottleneckDto.builder().maxHourlyCupsCapacity(94).build());
        ReflectionTestUtils.setField(kdsCtrl, "edmondsKarpBarFlowService", flowSvc);
        assertEquals(200, kdsCtrl.getBarMaxFlow(1L).getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        ContextualLinUcbPairingService ucbSvc = mock(ContextualLinUcbPairingService.class);
        when(ucbSvc.recommendContextualLinUcb(9, false, 0.45)).thenReturn(LinUcbDaypartSlateDto.builder().rankedArms(List.of()).build());
        ShapleyBundleAttributionService shapSvc = mock(ShapleyBundleAttributionService.class);
        when(shapSvc.computeShapleyComboFairness()).thenReturn(ShapleyMarginFairnessDto.builder().coalitionPlayers(3).build());
        ParetoSkylineMenuService paretoSvc = mock(ParetoSkylineMenuService.class);
        when(paretoSvc.computeParetoMenuFrontier()).thenReturn(ParetoSkylineMenuDto.builder().paretoOptimalCount(2).build());
        ReflectionTestUtils.setField(prodCtrl, "contextualLinUcbPairingService", ucbSvc);
        ReflectionTestUtils.setField(prodCtrl, "shapleyBundleAttributionService", shapSvc);
        ReflectionTestUtils.setField(prodCtrl, "paretoSkylineMenuService", paretoSvc);
        assertEquals(200, prodCtrl.getLinUcbContextual(9, false, 0.45).getStatusCode().value());
        assertEquals(200, prodCtrl.getShapleyFairness().getStatusCode().value());
        assertEquals(200, prodCtrl.getParetoSkyline().getStatusCode().value());
    }
}

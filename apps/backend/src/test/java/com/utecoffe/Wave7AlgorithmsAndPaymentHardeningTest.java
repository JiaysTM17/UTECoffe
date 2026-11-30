package com.utecoffe;

import com.utecoffe.controller.api.InventoryRestController;
import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.api.StoreRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.Refund;
import com.utecoffe.entity.Review;
import com.utecoffe.entity.UserCoupon;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Wave7AlgorithmsAndPaymentHardeningTest {

    // =========================================================================
    // 1. TEITZ-BART P-MEDIAN COFFEE GRINDER HOPPER SLOTTING
    // =========================================================================

    @Test
    @DisplayName("Teitz-Bart p-Median slotting minimizes sensory alignment loss and beats naive first-H baseline")
    void testTeitzBartGrinderHopperSlotting() {
        List<BeanHopperSlottingServiceImpl.OriginLot> lots = List.of(
                new BeanHopperSlottingServiceImpl.OriginLot("House Dark", "Dark", 19.0, new double[]{1.0, 5.0, 2.0, 5.0}),
                new BeanHopperSlottingServiceImpl.OriginLot("Classic Dark", "Dark", 19.0, new double[]{1.2, 4.9, 2.1, 4.9}),
                new BeanHopperSlottingServiceImpl.OriginLot("Bright Geisha", "Light", 16.0, new double[]{4.9, 2.2, 4.6, 1.1})
        );
        List<BeanHopperSlottingServiceImpl.DrinkDemand> drinks = List.of(
                new BeanHopperSlottingServiceImpl.DrinkDemand("Espresso", 20.0, new double[]{1.0, 5.0, 2.0, 5.0}),
                new BeanHopperSlottingServiceImpl.DrinkDemand("Pour Over", 30.0, new double[]{4.9, 2.2, 4.6, 1.1})
        );

        var sol = BeanHopperSlottingServiceImpl.solveTeitzBartPMedian(lots, drinks, 2);
        assertEquals(2, sol.selectedLotIndices().size());
        assertTrue(sol.selectedLotIndices().contains(0) && sol.selectedLotIndices().contains(2),
                "Expected lots {0, 2} to span both Espresso and Pour Over sensory clusters");
        assertTrue(sol.optimalLoss() < sol.naiveStaticLoss(),
                "Optimized loss (" + sol.optimalLoss() + ") must beat naive first-H (" + sol.naiveStaticLoss() + ")");
        assertEquals(0.0, sol.optimalLoss(), 1e-6);

        BeanHopperSlottingServiceImpl svc = new BeanHopperSlottingServiceImpl(
                mock(StoreRepository.class), mock(ProductRepository.class), mock(OrderItemRepository.class));
        GrinderHopperPlanDto dto = svc.optimizeGrinderHoppers(1L, 3);
        assertEquals(3, dto.getActiveGrinderHoppers());
        assertEquals(3, dto.getSelectedHoppers().size());
        assertTrue(dto.getLossReductionPercent() >= 0.0);
    }

    // =========================================================================
    // 2. DATA ENVELOPMENT ANALYSIS (DEA CCR) STORE EFFICIENCY FRONTIER
    // =========================================================================

    @Test
    @DisplayName("DEA CCR identifies Pareto frontier leaders (theta=1.0) and revenue expansion gaps for lagging stores")
    void testDeaStoreEfficiencyFrontier() {
        List<LaborEfficiencyFrontierServiceImpl.DmuMetrics> dmus = List.of(
                new LaborEfficiencyFrontierServiceImpl.DmuMetrics(1L, "Flagship", 20.0, 10.0, 80.0, 120.0),
                new LaborEfficiencyFrontierServiceImpl.DmuMetrics(2L, "Lagging", 20.0, 10.0, 40.0, 60.0),
                new LaborEfficiencyFrontierServiceImpl.DmuMetrics(3L, "Boutique", 10.0, 5.0, 42.0, 62.0)
        );

        var res = LaborEfficiencyFrontierServiceImpl.solveDeaEnvelope(dmus);
        assertEquals(3, res.efficiencyScores().length);
        assertEquals(1.0, res.efficiencyScores()[2], 1e-3, "Boutique has highest output/input ratio on frontier");
        assertTrue(res.efficiencyScores()[1] < 0.6, "Strictly dominated store must have efficiency ~0.5");
        assertTrue(res.revenueTargets()[1] > 30.0, "Dominated store must receive positive revenue gap target");

        LaborEfficiencyFrontierServiceImpl svc = new LaborEfficiencyFrontierServiceImpl(
                mock(StoreRepository.class), mock(StoreTableRepository.class),
                mock(StoreInventoryRepository.class), mock(OrderRepository.class));
        StoreDeaBenchmarkDto dto = svc.evaluateDeaStoreFrontier();
        assertTrue(dto.getStoresBenchmarked() >= 2);
        assertTrue(dto.getFrontierLeadersCount() >= 1);
        assertFalse(dto.getStoreBenchmarks().isEmpty());
    }

    // =========================================================================
    // 3. HYPERLOGLOG CARDINALITY & COUNT-MIN SKETCH HEAVY-HITTER TELEMETRY
    // =========================================================================

    @Test
    @DisplayName("HyperLogLog tracks distinct cardinality and Count-Min Sketch never underestimates heavy hitters")
    void testHyperLogLogAndCountMinSketch() {
        var hll = new StreamingSketchAnalyticsServiceImpl.HyperLogLogSketch(8);
        for (int i = 0; i < 200; i++) {
            hll.offer("CUST-" + i);
            hll.offer("CUST-" + i); // duplicates should not inflate distinct estimate
        }
        long est = hll.estimateCardinality();
        assertTrue(est >= 140 && est <= 270, "HLL estimate (" + est + ") out of expected neighborhood of 200");

        var cms = new StreamingSketchAnalyticsServiceImpl.CountMinSketch(4, 128);
        cms.add(101L, 75L);
        for (long id = 1; id <= 40; id++) {
            cms.add(id, 3L);
        }
        assertTrue(cms.estimateUpperBound(101L) >= 75L, "CMS must guarantee non-underestimation");
        assertTrue(cms.estimateUpperBound(101L) <= 90L, "CMS upper bound should remain tight for heavy hitter");

        StreamingSketchAnalyticsServiceImpl svc = new StreamingSketchAnalyticsServiceImpl(
                mock(OrderRepository.class), mock(OrderItemRepository.class));
        StreamingSketchReportDto report = svc.computeStreamSketches(5);
        assertEquals(256, report.getHllRegistersCountM());
        assertFalse(report.getHeavyHitters().isEmpty());
        assertTrue(report.getHeavyHitters().get(0).getCmsUpperBoundCups() >= report.getHeavyHitters().get(0).getExactCupsCount());
    }

    // =========================================================================
    // 4. STOCHASTIC NEWSVENDOR & SQUARE-ROOT RISK POOLING
    // =========================================================================

    @Test
    @DisplayName("Acklam normal quantile and Square-Root Risk Pooling reduce perishable safety buffer")
    void testNewsvendorCriticalFractileAndRiskPooling() {
        assertEquals(0.0, NewsvendorRiskPoolingServiceImpl.inverseStandardNormalCdf(0.5), 1e-6);
        assertEquals(1.0, NewsvendorRiskPoolingServiceImpl.inverseStandardNormalCdf(0.8413447), 1e-3);

        double cf = NewsvendorRiskPoolingServiceImpl.computeCriticalFractile(60_000, 24_000, 10_000);
        // cu = 36000, co = 14000 => 36/50 = 0.72
        assertEquals(0.72, cf, 1e-6);

        NewsvendorRiskPoolingServiceImpl svc = new NewsvendorRiskPoolingServiceImpl(
                mock(StoreRepository.class), mock(ProductRepository.class));
        NewsvendorPoolingDto dto = svc.optimizeNewsvendorRiskPooling();
        assertFalse(dto.getPolicies().isEmpty());
        assertTrue(dto.getPooledCentralBufferUnits() < dto.getDecentralizedTotalBufferUnits(),
                "Pooled central buffer must be strictly smaller than decentralized per-store buffers");
        assertTrue(dto.getSquareRootRiskPoolingSavingsPercent() > 20.0);
    }

    // =========================================================================
    // 5. LOUVAIN MODULARITY MENU CO-PURCHASE COMMUNITY DETECTION
    // =========================================================================

    @Test
    @DisplayName("Louvain greedily separates two strongly connected menu cliques joined by a weak bridge")
    void testLouvainMenuCommunityDetection() {
        double[][] adj = new double[6][6];
        // Clique A: {0, 1, 2}
        for (int i = 0; i < 3; i++) {
            for (int j = i + 1; j < 3; j++) {
                adj[i][j] = adj[j][i] = 10.0;
            }
        }
        // Clique B: {3, 4, 5}
        for (int i = 3; i < 6; i++) {
            for (int j = i + 1; j < 6; j++) {
                adj[i][j] = adj[j][i] = 10.0;
            }
        }
        // Weak inter-cluster bridge
        adj[2][3] = adj[3][2] = 0.2;

        var res = ProductAffinitiesCommunityServiceImpl.detectLouvainCommunities(adj);
        int[] c = res.communityOfNode();
        assertEquals(c[0], c[1]);
        assertEquals(c[1], c[2]);
        assertEquals(c[3], c[4]);
        assertEquals(c[4], c[5]);
        assertNotEquals(c[0], c[3], "Two dense cliques should reside in distinct Louvain communities");
        assertTrue(res.modularityQ() > 0.4, "Modularity Q should clearly exceed 0.4, got " + res.modularityQ());

        ProductAffinitiesCommunityServiceImpl svc = new ProductAffinitiesCommunityServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        MenuCommunityGraphDto dto = svc.detectMenuCommunities();
        assertTrue(dto.getCommunitiesDiscovered() >= 1);
    }

    // =========================================================================
    // 6. WAVE 7 DB INDEXES, PESSIMISTIC LOCKING & CONTROLLER WIRING
    // =========================================================================

    @Test
    @DisplayName("Wave 7 hardens Payment locks, JPA indexes, and exposes new REST endpoints cleanly")
    void testWave7DbIndexesLocksAndControllerWiring() throws Exception {
        Method lockQuery = PaymentRepository.class.getMethod("findWithLockByOrderId", Long.class);
        Lock lockAnn = lockQuery.getAnnotation(Lock.class);
        assertNotNull(lockAnn, "PaymentRepository.findWithLockByOrderId must declare @Lock");
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lockAnn.value());

        for (String txMethod : List.of("verifyVietQr", "vnpayCallback", "momoCallback")) {
            Method m = Arrays.stream(PaymentRestController.class.getDeclaredMethods())
                    .filter(method -> method.getName().equals(txMethod))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing PaymentRestController." + txMethod));
            assertNotNull(m.getAnnotation(Transactional.class), txMethod + " must be @Transactional");
        }

        assertTrue(Review.class.getAnnotation(Table.class).indexes().length >= 2);
        assertTrue(Arrays.stream(UserCoupon.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_user_coupons_user_used".equals(idx.name())));
        assertTrue(Arrays.stream(Refund.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_refunds_status_payment".equals(idx.name())));

        InventoryRestController invCtrl = new InventoryRestController();
        BeanHopperSlottingService hopperSvc = mock(BeanHopperSlottingService.class);
        when(hopperSvc.optimizeGrinderHoppers(1L, 3)).thenReturn(GrinderHopperPlanDto.builder().storeId(1L).build());
        NewsvendorRiskPoolingService newsSvc = mock(NewsvendorRiskPoolingService.class);
        when(newsSvc.optimizeNewsvendorRiskPooling()).thenReturn(NewsvendorPoolingDto.builder().activeStoresCount(3).build());
        ReflectionTestUtils.setField(invCtrl, "beanHopperSlottingService", hopperSvc);
        ReflectionTestUtils.setField(invCtrl, "newsvendorRiskPoolingService", newsSvc);
        assertEquals(200, invCtrl.getHopperPlan(1L, 3).getStatusCode().value());
        assertEquals(200, invCtrl.getNewsvendorPooling().getStatusCode().value());

        StoreRestController storeCtrl = new StoreRestController();
        LaborEfficiencyFrontierService deaSvc = mock(LaborEfficiencyFrontierService.class);
        when(deaSvc.evaluateDeaStoreFrontier()).thenReturn(StoreDeaBenchmarkDto.builder().storesBenchmarked(3).build());
        ReflectionTestUtils.setField(storeCtrl, "laborEfficiencyFrontierService", deaSvc);
        assertEquals(200, storeCtrl.getDeaBenchmark().getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        ProductAffinitiesCommunityService commSvc = mock(ProductAffinitiesCommunityService.class);
        when(commSvc.detectMenuCommunities()).thenReturn(MenuCommunityGraphDto.builder().communitiesDiscovered(2).build());
        ReflectionTestUtils.setField(prodCtrl, "productAffinitiesCommunityService", commSvc);
        assertEquals(200, prodCtrl.getTastingCommunities().getStatusCode().value());
    }
}

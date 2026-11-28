package com.utecoffe;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.utecoffe.controller.api.KdsRestController;
import com.utecoffe.controller.api.OrderRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.api.StoreRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.persistence.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Wave10AlgorithmsAndHardeningTest {

    // =========================================================================
    // 1. KRUSKAL MINIMUM SPANNING TREE COLD-CHAIN COMMISSARY BACKBONE
    // =========================================================================

    @Test
    @DisplayName("Kruskal MST connects V stores with V-1 minimum-weight edges and strictly beats naive star hub-spoke")
    void testKruskalMstColdChainBackbone() {
        List<MinimumSpanningStoreNetworkServiceImpl.Edge> edges = List.of(
                new MinimumSpanningStoreNetworkServiceImpl.Edge(0, 1, 10.0),
                new MinimumSpanningStoreNetworkServiceImpl.Edge(0, 2, 12.0),
                new MinimumSpanningStoreNetworkServiceImpl.Edge(0, 3, 25.0),
                new MinimumSpanningStoreNetworkServiceImpl.Edge(1, 2, 4.0),
                new MinimumSpanningStoreNetworkServiceImpl.Edge(2, 3, 6.0),
                new MinimumSpanningStoreNetworkServiceImpl.Edge(1, 3, 9.0)
        );
        var sol = MinimumSpanningStoreNetworkServiceImpl.solveKruskalMst(4, edges);
        assertEquals(3, sol.mstEdges().size());
        // Optimal edges: (1,2)=4 + (2,3)=6 + (0,1)=10 = 20.0 km vs star 10+12+25 = 47.0 km
        assertEquals(20.0, sol.totalMstKm(), 1e-6);
        assertTrue(sol.totalMstKm() < sol.naiveStarKm());

        MinimumSpanningStoreNetworkServiceImpl svc = new MinimumSpanningStoreNetworkServiceImpl(mock(StoreRepository.class));
        StoreSupplyBackboneDto dto = svc.computeColdChainMstBackbone();
        assertEquals(dto.getStoresConnected() - 1, dto.getMstEdgesCount());
        assertTrue(dto.getRouteDistanceSavingsPercent() > 10.0);
    }

    // =========================================================================
    // 2. MANN-WHITNEY U NON-PARAMETRIC TEST & HODGES-LEHMANN MEDIAN SHIFT
    // =========================================================================

    @Test
    @DisplayName("Mann-Whitney U detects statistically significant positive AOV shift without normality assumption")
    void testMannWhitneyPromoSignificance() {
        double[] control = {50_000, 52_000, 54_000, 56_000, 58_000, 60_000};
        double[] promo = {85_000, 88_000, 90_000, 92_000, 95_000, 98_000};
        var res = WilcoxonAbCampaignTestServiceImpl.computeMannWhitneyU(control, promo);
        assertEquals(36.0, res.uStatistic(), 1e-6);
        assertTrue(res.twoSidedPValue() < 0.01);
        assertTrue(res.hodgesLehmannShift() > 30_000.0);

        WilcoxonAbCampaignTestServiceImpl svc = new WilcoxonAbCampaignTestServiceImpl(mock(OrderRepository.class));
        CampaignAbSignificanceDto dto = svc.evaluatePromoLiftMannWhitney();
        assertTrue(dto.isStatisticallySignificantAtAlpha05());
        assertTrue(dto.getHodgesLehmannMedianLiftVnd().doubleValue() > 0.0);
    }

    // =========================================================================
    // 3. SYMMETRIC NORMALIZED LAPLACIAN SPECTRAL 2D EMBEDDING (JACOBI)
    // =========================================================================

    @Test
    @DisplayName("Jacobi eigensolver finds zero fundamental eigenvalue and positive Fiedler connectivity on connected graph")
    void testSpectralLaplacianEmbedding() {
        double[][] cycle4 = {
                {0, 1, 0, 1},
                {1, 0, 1, 0},
                {0, 1, 0, 1},
                {1, 0, 1, 0}
        };
        var spec = SpectralMenuEmbeddingServiceImpl.solveLaplacianSpectrum(cycle4);
        assertEquals(0.0, spec.eigenvaluesAsc()[0], 1e-6);
        // Normalized Laplacian of 4-cycle C_4 has eigenvalues {0, 1, 1, 2}
        assertEquals(1.0, spec.eigenvaluesAsc()[1], 1e-4);
        assertEquals(2.0, spec.eigenvaluesAsc()[3], 1e-4);

        SpectralMenuEmbeddingServiceImpl svc = new SpectralMenuEmbeddingServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        SpectralMenuMapDto dto = svc.embedMenuSpectralManifold();
        assertTrue(dto.getFiedlerAlgebraicConnectivity() > 0.0);
        assertFalse(dto.getCoordinates().isEmpty());
    }

    // =========================================================================
    // 4. ROBERTS EWMA SERVICE QUALITY CONTROL CHART
    // =========================================================================

    @Test
    @DisplayName("EWMA stays in control around nominal prep time and triggers OOC alert on sustained upward shift")
    void testRobertsEwmaControlChart() {
        double[] stable = {184, 186, 183, 187, 185, 182, 186, 184};
        var ok = ExponentialMovingEwmaBaristaServiceImpl.computeEwmaChart(stable, 185.0, 28.0, 0.20, 2.7);
        assertEquals(0, ok.alarmCount());

        double[] slowShift = {235, 240, 245, 250, 255, 260, 265, 270};
        var shifted = ExponentialMovingEwmaBaristaServiceImpl.computeEwmaChart(slowShift, 185.0, 28.0, 0.20, 2.7);
        assertTrue(shifted.alarmCount() >= 1);

        ExponentialMovingEwmaBaristaServiceImpl svc = new ExponentialMovingEwmaBaristaServiceImpl(mock(OrderRepository.class));
        EwmaServiceQualityDto dto = svc.monitorBaristaPrepEwma(1L, 0.20);
        assertFalse(dto.getControlTrace().isEmpty());
    }

    // =========================================================================
    // 5. EXACT BITMASK DP WEIGHTED SET-COVER SHIFT ROSTERING
    // =========================================================================

    @Test
    @DisplayName("Bitmask DP weighted set cover selects minimum-cost subset spanning all rush windows")
    void testBitmaskDpShiftSetCover() {
        List<WeightedShiftSetCoverServiceImpl.ShiftCandidate> cands = List.of(
                new WeightedShiftSetCoverServiceImpl.ShiftCandidate("S1", "Part A", "0-1", 0b011, 100),
                new WeightedShiftSetCoverServiceImpl.ShiftCandidate("S2", "Part B", "2", 0b100, 90),
                new WeightedShiftSetCoverServiceImpl.ShiftCandidate("S3", "Full", "0-2", 0b111, 250)
        );
        var sol = WeightedShiftSetCoverServiceImpl.solveExactBitmaskSetCover(cands, 3);
        assertEquals(190.0, sol.optimalCost(), 1e-6);
        assertEquals(2, sol.selectedShifts().size());

        WeightedShiftSetCoverServiceImpl svc = new WeightedShiftSetCoverServiceImpl();
        BalancedShiftCoverDto dto = svc.solveOptimalShiftCover(1L);
        assertTrue(dto.getPayrollSavingsPercent() > 15.0);
        assertFalse(dto.getOptimalShifts().isEmpty());
    }

    // =========================================================================
    // 6. WAVE 10 HARDENING: 400 ERROR CONTRACTS, ENTITY INDEXES & ENDPOINT WIRING
    // =========================================================================

    @Test
    @DisplayName("KdsRestController and OrderRestController return HTTP 400 on invalid transitions; Wave 10 JPA indexes & endpoints verified")
    void testWave10ErrorHandlingIndexesAndWiring() throws Exception {
        // 1. KdsRestController.updateStatus returns 400 cleanly on IllegalStateException
        KdsRestController kdsCtrl = new KdsRestController();
        OrderService orderSvc = mock(OrderService.class);
        when(orderSvc.updateOrderStatus(99L, OrderStatus.COMPLETED, null))
                .thenThrow(new IllegalStateException("Chuyển trạng thái không hợp lệ"));
        ReflectionTestUtils.setField(kdsCtrl, "orderService", orderSvc);
        assertEquals(400, kdsCtrl.updateStatus(99L, OrderStatus.COMPLETED, null).getStatusCode().value());

        // 2. OrderRestController.cancelOrder returns 400 cleanly on IllegalStateException
        OrderRestController orderCtrl = new OrderRestController();
        when(orderSvc.getOrderByCode("ORD-LOCKED")).thenReturn(Order.builder().id(55L).orderCode("ORD-LOCKED").build());
        when(orderSvc.cancelOrder(55L, null, "Huy"))
                .thenThrow(new IllegalStateException("Đơn đang pha chế không thể hủy"));
        ReflectionTestUtils.setField(orderCtrl, "orderService", orderSvc);
        assertEquals(400, orderCtrl.cancelOrder("ORD-LOCKED", java.util.Map.of("reason", "Huy"), null).getStatusCode().value());

        // 3. Entity JPA Indexes & @JsonIgnore guards
        assertTrue(Arrays.stream(StoreTable.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_store_tables_store_active".equals(idx.name())));
        assertTrue(Arrays.stream(ProductSize.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_product_sizes_product".equals(idx.name())));
        assertTrue(Arrays.stream(PurchaseOrderItem.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_po_items_po".equals(idx.name())));
        assertTrue(Arrays.stream(OrderItemTopping.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_order_item_toppings_item".equals(idx.name())));
        assertEquals(2, IdempotencyKey.class.getAnnotation(Table.class).indexes().length);
        assertNotNull(StoreTable.class.getDeclaredField("store").getAnnotation(JsonIgnore.class));
        assertNotNull(ProductSize.class.getDeclaredField("product").getAnnotation(JsonIgnore.class));

        // 4. Wave 10 controller endpoint wiring
        StoreRestController storeCtrl = new StoreRestController();
        MinimumSpanningStoreNetworkService mstSvc = mock(MinimumSpanningStoreNetworkService.class);
        when(mstSvc.computeColdChainMstBackbone()).thenReturn(StoreSupplyBackboneDto.builder().storesConnected(4).build());
        ReflectionTestUtils.setField(storeCtrl, "minimumSpanningStoreNetworkService", mstSvc);
        assertEquals(200, storeCtrl.getSupplyMstBackbone().getStatusCode().value());

        ExponentialMovingEwmaBaristaService ewmaSvc = mock(ExponentialMovingEwmaBaristaService.class);
        when(ewmaSvc.monitorBaristaPrepEwma(1L, 0.20)).thenReturn(EwmaServiceQualityDto.builder().storeId(1L).build());
        WeightedShiftSetCoverService coverSvc = mock(WeightedShiftSetCoverService.class);
        when(coverSvc.solveOptimalShiftCover(1L)).thenReturn(BalancedShiftCoverDto.builder().storeId(1L).build());
        ReflectionTestUtils.setField(kdsCtrl, "exponentialMovingEwmaBaristaService", ewmaSvc);
        ReflectionTestUtils.setField(kdsCtrl, "weightedShiftSetCoverService", coverSvc);
        assertEquals(200, kdsCtrl.getEwmaQuality(1L, 0.20).getStatusCode().value());
        assertEquals(200, kdsCtrl.getShiftSetCover(1L).getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        SpectralMenuEmbeddingService specSvc = mock(SpectralMenuEmbeddingService.class);
        when(specSvc.embedMenuSpectralManifold()).thenReturn(SpectralMenuMapDto.builder().nodesEmbedded(4).build());
        ReflectionTestUtils.setField(prodCtrl, "spectralMenuEmbeddingService", specSvc);
        assertEquals(200, prodCtrl.getSpectralMap().getStatusCode().value());
    }
}

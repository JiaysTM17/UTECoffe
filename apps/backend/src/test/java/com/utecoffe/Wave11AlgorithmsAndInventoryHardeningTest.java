package com.utecoffe;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.utecoffe.controller.api.InventoryRestController;
import com.utecoffe.controller.api.KdsRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.api.StoreRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.InventoryTransactionType;
import com.utecoffe.exception.GlobalExceptionHandler;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.persistence.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class Wave11AlgorithmsAndInventoryHardeningTest {

    // =========================================================================
    // 1. BOUNDED PROCUREMENT KNAPSACK DYNAMIC PROGRAMMING
    // =========================================================================

    @Test
    @DisplayName("Bounded Knapsack DP picks multi-lot procurement mix maximizing shortage reduction within cash budget")
    void testBoundedProcurementKnapsack() {
        List<BoundedProcurementKnapsackServiceImpl.LotCandidate> items = List.of(
                new BoundedProcurementKnapsackServiceImpl.LotCandidate(1L, "Arabica", "kg", 3, 25.0, 2),
                new BoundedProcurementKnapsackServiceImpl.LotCandidate(2L, "Milk", "L", 2, 18.0, 3)
        );
        // Budget = 7 -> optimal: 1 Arabica (3, u=25) + 2 Milk (4, u=36) = cost 7, utility 61
        var out = BoundedProcurementKnapsackServiceImpl.solveBoundedKnapsackDp(items, 7);
        assertEquals(61.0, out.optimalUtility(), 1e-6);
        assertTrue(out.totalCostBuckets() <= 7);

        BoundedProcurementKnapsackServiceImpl svc = new BoundedProcurementKnapsackServiceImpl(
                mock(StoreInventoryRepository.class), mock(IngredientRepository.class));
        ProcurementKnapsackPlanDto dto = svc.optimizeBudgetedRestock(1L, BigDecimal.valueOf(2_500_000));
        assertTrue(dto.getTotalAllocatedSpendVnd().compareTo(dto.getBudgetLimitVnd()) <= 0);
        assertFalse(dto.getPurchaseLines().isEmpty());
    }

    // =========================================================================
    // 2. MULTIPLICATIVE HOLT-WINTERS SEASONAL INTRADAY FORECAST
    // =========================================================================

    @Test
    @DisplayName("Multiplicative Holt-Winters normalizes seasonal factors to cycle length M and tracks peak dayparts")
    void testSeasonalHoltWintersDayparts() {
        double[] series = {
                30, 20, 25, 15, 10,
                33, 22, 27, 17, 11,
                36, 24, 30, 18, 12
        };
        var hw = SeasonalHoltWintersDaypartServiceImpl.fitMultiplicativeHoltWinters(series, 5, 0.35, 0.15, 0.40);
        double sumS = Arrays.stream(hw.normalizedSeasonals()).sum();
        assertEquals(5.0, sumS, 1e-6, "Normalized seasonal indices must sum strictly to season length M=5");
        assertTrue(hw.nextCycleForecasts()[0] > hw.nextCycleForecasts()[4]);

        SeasonalHoltWintersDaypartServiceImpl svc = new SeasonalHoltWintersDaypartServiceImpl(mock(OrderRepository.class));
        HoltWintersIntradayDto dto = svc.forecastIntradayDayparts(1L);
        assertEquals(5, dto.getDaypartForecasts().size());
        assertTrue(dto.getNextDayTotalProjectedCups() > 0.0);
    }

    // =========================================================================
    // 3. BELLMAN-FORD MULTI-HOP REFRIGERATED TRANSFER RELAY
    // =========================================================================

    @Test
    @DisplayName("Bellman-Ford finds cheaper multi-hop cold relay bypassing punitive direct haul cost")
    void testBellmanFordTransferRelay() {
        List<BellmanFordTransferRelayServiceImpl.DirectedEdge> edges = List.of(
                new BellmanFordTransferRelayServiceImpl.DirectedEdge(0, 2, 120.0), // direct punitive haul
                new BellmanFordTransferRelayServiceImpl.DirectedEdge(0, 1, 35.0),
                new BellmanFordTransferRelayServiceImpl.DirectedEdge(1, 2, 40.0)   // 2-hop relay = 75 < 120
        );
        var bf = BellmanFordTransferRelayServiceImpl.solveBellmanFordShortestPaths(3, edges, 0);
        assertEquals(75.0, bf.minDist()[2], 1e-6);
        assertEquals(1, bf.predecessor()[2]);

        BellmanFordTransferRelayServiceImpl svc = new BellmanFordTransferRelayServiceImpl(mock(StoreRepository.class));
        BranchTransferRelayDto dto = svc.computeMinCostTransferRelays(1L);
        assertFalse(dto.getRoutes().isEmpty());
    }

    // =========================================================================
    // 4. COVARIANCE POWER-DEFLATION PCA MENU BIPLOT
    // =========================================================================

    @Test
    @DisplayName("PCA captures orthogonal PC1 & PC2 components with cumulative variance inside (0%, 100%]")
    void testMenuPcaBiplotProjection() {
        double[][] data = {
                {40, 10, 1, 100},
                {45, 14, 1, 120},
                {60, 20, 0, 160},
                {65, 22, 0, 180}
        };
        var pca = PrincipalComponentMenuPcaServiceImpl.runPcaPowerDeflation(data);
        assertTrue(pca.var1RatioPct() >= pca.var2RatioPct(), "PC1 variance must exceed or equal PC2 variance");
        assertTrue(pca.var1RatioPct() + pca.var2RatioPct() <= 100.1);
        assertTrue(pca.var1RatioPct() > 50.0);

        PrincipalComponentMenuPcaServiceImpl svc = new PrincipalComponentMenuPcaServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        MenuPcaBiplotDto dto = svc.projectMenuOntoPrincipalComponents();
        assertTrue(dto.getCumulativeTwoComponentPercent() > 50.0);
        assertFalse(dto.getProjections().isEmpty());
    }

    // =========================================================================
    // 5. SMITH'S WSPT KDS SCHEDULER & ADMISSION PACING
    // =========================================================================

    @Test
    @DisplayName("Smith WSPT strictly beats FIFO on weighted completion time objective")
    void testWsptQueueScheduling() {
        List<WsptQueueAdmissionPacingServiceImpl.TicketJob> fifo = List.of(
                new WsptQueueAdmissionPacingServiceImpl.TicketJob("BIG-SLOW", 1.0, 240.0),
                new WsptQueueAdmissionPacingServiceImpl.TicketJob("EXPRESS-VIP", 3.0, 60.0)
        );
        var wspt = WsptQueueAdmissionPacingServiceImpl.solveWsptSchedule(fifo);
        assertTrue(wspt.wsptWeightedCompletion() < wspt.fifoWeightedCompletion(),
                "WSPT objective (" + wspt.wsptWeightedCompletion() + ") must beat FIFO (" + wspt.fifoWeightedCompletion() + ")");
        assertEquals("EXPRESS-VIP", wspt.sequence().get(0).getOrderCode());

        WsptQueueAdmissionPacingServiceImpl svc = new WsptQueueAdmissionPacingServiceImpl(mock(OrderRepository.class));
        WsptAdmissionPacingDto dto = svc.scheduleWsptAdmission(1L);
        assertTrue(dto.getDelayCostReductionPercent() >= 0.0);
        assertFalse(dto.getScheduledQueue().isEmpty());
    }

    // =========================================================================
    // 6. WAVE 11 HARDENING: PESSIMISTIC INVENTORY RESTORE, EXCEPTION HANDLER & INDEXES
    // =========================================================================

    @Test
    @DisplayName("InventoryServiceImpl restores stock using pessimistic write lock & size multiplier; Wave 11 indexes & endpoints verified")
    void testWave11InventoryLockRestoreExceptionHandlerAndWiring() throws Exception {
        // 1. Verify InventoryServiceImpl.restoreStockForOrder uses findWithLockByStoreIdAndIngredientId AND respects Size L (1.3x)
        InventoryServiceImpl invSvc = new InventoryServiceImpl();
        StoreInventoryRepository invRepo = mock(StoreInventoryRepository.class);
        InventoryLogRepository logRepo = mock(InventoryLogRepository.class);
        RecipeRepository recipeRepo = mock(RecipeRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        ReflectionTestUtils.setField(invSvc, "storeInventoryRepository", invRepo);
        ReflectionTestUtils.setField(invSvc, "inventoryLogRepository", logRepo);
        ReflectionTestUtils.setField(invSvc, "recipeRepository", recipeRepo);
        ReflectionTestUtils.setField(invSvc, "orderItemRepository", itemRepo);

        Store store = Store.builder().id(1L).name("Flagship").build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica").build();
        Product coffee = Product.builder().id(20L).name("Latte").build();
        ProductSize largeSize = ProductSize.builder().id(2L).sizeName("L").build();
        Order order = Order.builder().id(50L).orderCode("ORD-50").store(store).build();
        OrderItem item = OrderItem.builder().id(1L).order(order).product(coffee).productSize(largeSize).quantity(2).build();
        Recipe recipe = Recipe.builder().id(1L).product(coffee).ingredient(bean).quantityRequired(BigDecimal.valueOf(20)).build();
        StoreInventory stock = StoreInventory.builder().id(1L).store(store).ingredient(bean).currentStock(BigDecimal.valueOf(100)).build();

        when(logRepo.existsByReferenceOrderIdAndTransactionType(50L, InventoryTransactionType.EXPORT_ORDER)).thenReturn(true);
        when(logRepo.existsByReferenceOrderIdAndTransactionType(50L, InventoryTransactionType.ADJUSTMENT)).thenReturn(false);
        when(logRepo.findByReferenceOrderIdAndTransactionType(50L, InventoryTransactionType.EXPORT_ORDER)).thenReturn(List.of());
        when(itemRepo.findByOrderId(50L)).thenReturn(List.of(item));
        when(recipeRepo.findByProductId(20L)).thenReturn(List.of(recipe));
        when(invRepo.findWithLockByStoreIdAndIngredientId(1L, 10L)).thenReturn(Optional.of(stock));

        invSvc.restoreStockForOrder(order);
        verify(invRepo).findWithLockByStoreIdAndIngredientId(1L, 10L);
        // 20 * qty(2) * sizeL(1.30) = 52.00 restored -> 100 + 52 = 152.00
        assertEquals(0, BigDecimal.valueOf(152).compareTo(stock.getCurrentStock()));

        // 2. GlobalExceptionHandler handles checked Exception cleanly with HTTP 500 JSON
        GlobalExceptionHandler geh = new GlobalExceptionHandler();
        assertEquals(500, geh.handleCheckedException(new Exception("Checked internal")).getStatusCode().value());

        // 3. Entity JPA Indexes & @JsonIgnore on ProductTopping
        assertTrue(Arrays.stream(Category.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_categories_active_order".equals(idx.name())));
        assertTrue(Arrays.stream(Topping.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_toppings_available".equals(idx.name())));
        assertTrue(Arrays.stream(ProductTopping.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_product_toppings_prod".equals(idx.name())));
        assertTrue(Arrays.stream(Supplier.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_suppliers_active".equals(idx.name())));
        assertTrue(Arrays.stream(User.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_users_status".equals(idx.name())));
        assertNotNull(ProductTopping.class.getDeclaredField("product").getAnnotation(JsonIgnore.class));

        // 4. Controller endpoint smoke tests for Wave 11
        InventoryRestController invCtrl = new InventoryRestController();
        BoundedProcurementKnapsackService kpSvc = mock(BoundedProcurementKnapsackService.class);
        when(kpSvc.optimizeBudgetedRestock(eq(1L), any())).thenReturn(ProcurementKnapsackPlanDto.builder().storeId(1L).build());
        ReflectionTestUtils.setField(invCtrl, "boundedProcurementKnapsackService", kpSvc);
        assertEquals(200, invCtrl.getBudgetedRestock(1L, null).getStatusCode().value());

        StoreRestController storeCtrl = new StoreRestController();
        BellmanFordTransferRelayService bfSvc = mock(BellmanFordTransferRelayService.class);
        when(bfSvc.computeMinCostTransferRelays(1L)).thenReturn(BranchTransferRelayDto.builder().sourceStoreId(1L).build());
        ReflectionTestUtils.setField(storeCtrl, "bellmanFordTransferRelayService", bfSvc);
        assertEquals(200, storeCtrl.getTransferRelays(1L).getStatusCode().value());

        KdsRestController kdsCtrl = new KdsRestController();
        SeasonalHoltWintersDaypartService hwSvc = mock(SeasonalHoltWintersDaypartService.class);
        when(hwSvc.forecastIntradayDayparts(1L)).thenReturn(HoltWintersIntradayDto.builder().storeId(1L).build());
        WsptQueueAdmissionPacingService wsptSvc = mock(WsptQueueAdmissionPacingService.class);
        when(wsptSvc.scheduleWsptAdmission(1L)).thenReturn(WsptAdmissionPacingDto.builder().storeId(1L).build());
        ReflectionTestUtils.setField(kdsCtrl, "seasonalHoltWintersDaypartService", hwSvc);
        ReflectionTestUtils.setField(kdsCtrl, "wsptQueueAdmissionPacingService", wsptSvc);
        assertEquals(200, kdsCtrl.getIntradayDayparts(1L).getStatusCode().value());
        assertEquals(200, kdsCtrl.getWsptPacing(1L).getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        PrincipalComponentMenuPcaService pcaSvc = mock(PrincipalComponentMenuPcaService.class);
        when(pcaSvc.projectMenuOntoPrincipalComponents()).thenReturn(MenuPcaBiplotDto.builder().itemsProjected(4).build());
        ReflectionTestUtils.setField(prodCtrl, "principalComponentMenuPcaService", pcaSvc);
        assertEquals(200, prodCtrl.getPcaBiplot().getStatusCode().value());
    }
}

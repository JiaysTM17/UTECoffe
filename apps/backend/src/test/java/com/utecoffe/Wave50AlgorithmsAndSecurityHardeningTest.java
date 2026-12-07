package com.utecoffe;

import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.controller.mvc.BaristaController;
import com.utecoffe.entity.*;
import com.utecoffe.enums.InventoryTransactionType;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.*;
import com.utecoffe.security.JwtAuthenticationFilter;
import com.utecoffe.security.JwtTokenProvider;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.impl.*;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.ui.ExtendedModelMap;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave50AlgorithmsAndSecurityHardeningTest {

    @Mock private JwtTokenProvider tokenProvider;
    @Mock private UserDetailsService customUserDetailsService;

    @Mock private StoreInventoryRepository storeInventoryRepository;
    @Mock private InventoryLogRepository inventoryLogRepository;
    @Mock private RecipeRepository recipeRepository;
    @Mock private OrderItemRepository orderItemRepository;

    @Mock private ReviewRepository reviewRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private IngredientRepository ingredientRepository;

    @Mock private OrderService orderService;

    @InjectMocks private JwtAuthenticationFilter jwtAuthenticationFilter;
    @InjectMocks private InventoryServiceImpl inventoryService;
    @InjectMocks private AdminDashboardController adminDashboardController;
    @InjectMocks private BaristaController baristaController;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------
    // 1. Wave 50 Security, Inventory Lock & Admin/Barista Tests
    // ------------------------------------------------------------------

    @Test
    void testJwtFilterBlocksDisabledUserTokensInsteadOfPopulatingSecurityContext() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer valid.jwt.token");
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        UserDetails disabledUser = org.springframework.security.core.userdetails.User
                .withUsername("suspended@utecoffe.vn")
                .password("encoded")
                .disabled(true)
                .roles("CUSTOMER")
                .build();

        when(tokenProvider.validateToken("valid.jwt.token")).thenReturn(true);
        when(tokenProvider.getUsernameFromJwt("valid.jwt.token")).thenReturn("suspended@utecoffe.vn");
        when(customUserDetailsService.loadUserByUsername("suspended@utecoffe.vn")).thenReturn(disabledUser);

        jwtAuthenticationFilter.doFilter(req, res, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "Disabled/suspended user token must NOT establish authentication context");
        verify(chain).doFilter(req, res);
    }

    @Test
    void testInventoryFallbackRestoreLocksInCanonicalAscendingOrderAndSkipsNullStoreId() {
        Store transientStore = Store.builder().id(null).name("Transient").build();
        Order transientOrder = Order.builder().id(10L).store(transientStore).build();
        assertTrue(inventoryService.verifyStockForOrder(transientOrder));
        inventoryService.deductStockForOrder(transientOrder);
        verifyNoInteractions(storeInventoryRepository);

        Store persistedStore = Store.builder().id(1L).build();
        Order order = Order.builder().id(88L).orderCode("ORD-88").store(persistedStore).build();
        Product p = Product.builder().id(3L).build();
        Ingredient ing20 = Ingredient.builder().id(20L).name("Sữa tươi").build();
        Ingredient ing5 = Ingredient.builder().id(5L).name("Cà phê Arabica").build();

        when(inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(88L, InventoryTransactionType.EXPORT_ORDER))
                .thenReturn(true);
        when(inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(88L, InventoryTransactionType.ADJUSTMENT))
                .thenReturn(false);
        when(inventoryLogRepository.findByReferenceOrderIdAndTransactionType(88L, InventoryTransactionType.EXPORT_ORDER))
                .thenReturn(Collections.emptyList());
        when(orderItemRepository.findByOrderId(88L)).thenReturn(List.of(
                OrderItem.builder().id(1L).product(p).quantity(1).build()));
        when(recipeRepository.findByProductId(3L)).thenReturn(List.of(
                Recipe.builder().ingredient(ing20).quantityRequired(BigDecimal.TEN).build(),
                Recipe.builder().ingredient(ing5).quantityRequired(BigDecimal.valueOf(18)).build()));
        when(storeInventoryRepository.findWithLockByStoreIdAndIngredientId(1L, 5L))
                .thenReturn(Optional.of(StoreInventory.builder().store(persistedStore).ingredient(ing5).currentStock(BigDecimal.ZERO).build()));
        when(storeInventoryRepository.findWithLockByStoreIdAndIngredientId(1L, 20L))
                .thenReturn(Optional.of(StoreInventory.builder().store(persistedStore).ingredient(ing20).currentStock(BigDecimal.ZERO).build()));

        inventoryService.restoreStockForOrder(order);

        InOrder inOrder = inOrder(storeInventoryRepository);
        inOrder.verify(storeInventoryRepository).findWithLockByStoreIdAndIngredientId(1L, 5L);
        inOrder.verify(storeInventoryRepository).findWithLockByStoreIdAndIngredientId(1L, 20L);
    }

    @Test
    void testAdminAndBaristaControllersValidateInputsAndMap404Cleanly() {
        assertThrows(IllegalArgumentException.class,
                () -> adminDashboardController.createCategory("   ", null, "desc"));

        when(storeInventoryRepository.findAll()).thenReturn(List.of(
                StoreInventory.builder().id(1L).currentStock(null).safetyStock(null).build(),
                StoreInventory.builder().id(2L).currentStock(BigDecimal.ONE).safetyStock(BigDecimal.TEN).build()));
        when(storeRepository.findAll()).thenReturn(List.of());
        when(ingredientRepository.findAll()).thenReturn(List.of());
        when(inventoryLogRepository.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("admin/inventory", adminDashboardController.inventory(model));
        assertEquals(1L, model.getAttribute("lowStockCount"));

        ResponseEntity<Map<String, Object>> blankReply = adminDashboardController.replyReview(1L, "   ");
        assertEquals(400, blankReply.getStatusCode().value());

        when(reviewRepository.findById(999L)).thenReturn(Optional.empty());
        ResponseEntity<Map<String, Object>> missingReply = adminDashboardController.replyReview(999L, "Cảm ơn bạn!");
        assertEquals(404, missingReply.getStatusCode().value());

        when(orderService.updateOrderStatus(eq(404L), eq(OrderStatus.PREPARING), any()))
                .thenThrow(new NoSuchElementException("Không tìm thấy đơn hàng"));
        ResponseEntity<Map<String, Object>> kdsMissing = baristaController.updateStatus(404L, OrderStatus.PREPARING, null);
        assertEquals(404, kdsMissing.getStatusCode().value());
    }

    // ------------------------------------------------------------------
    // 2. Wave 50 Enterprise OR/ML/DSP/Graph Algorithm Tests
    // ------------------------------------------------------------------

    @Test
    void testKernelDensityTicketServiceIntegratesToOneAndFindsBimodalPeaks() {
        double[] bimodal = {45000, 48000, 50000, 52000, 49000, 47000, 200000, 205000, 210000, 215000};
        KernelDensityTicketServiceImpl.KdeCurveResult res =
                KernelDensityTicketServiceImpl.estimateGaussianKde(bimodal, 50);

        assertTrue(res.trapezoidIntegral() > 0.90 && res.trapezoidIntegral() < 1.05,
                "Gaussian KDE integral should normalize near 1.0, was " + res.trapezoidIntegral());
        assertNotEquals(res.primaryMode(), res.secondaryMode(),
                "Distinct bimodal distribution should discover two distinct ticket peaks");
    }

    @Test
    void testKdsSequenceAlignmentDetectsFullSopMatchAndSkippedSteps() {
        List<String> sop = List.of("GRIND", "TAMP", "EXTRACT", "STEAM", "POUR");
        KdsSequenceAlignmentServiceImpl.AlignmentOutcome perfect =
                KdsSequenceAlignmentServiceImpl.alignSteps(sop, sop);
        assertEquals(100.0, perfect.adherencePercent(), 1e-6);
        assertEquals(10, perfect.score());

        List<String> rushed = List.of("GRIND", "EXTRACT", "POUR");
        KdsSequenceAlignmentServiceImpl.AlignmentOutcome partial =
                KdsSequenceAlignmentServiceImpl.alignSteps(sop, rushed);
        assertEquals(60.0, partial.adherencePercent(), 1e-6);
        assertTrue(partial.trace().stream().anyMatch(s -> s.startsWith("SKIPPED_STEP")));
    }

    @Test
    void testGradientBoostedStumpsSeparatesUpsellPropensityCrisply() {
        double[][] x = {
                {0.85, 1.0, 1.0},
                {0.75, 1.0, 1.0},
                {0.80, 1.0, 0.9},
                {0.20, 0.0, 0.1},
                {0.15, 0.0, 0.0},
                {0.25, 0.0, 0.2}
        };
        double[] y = {1, 1, 1, 0, 0, 0};

        GradientBoostedUpsellServiceImpl.GbdtModel model =
                GradientBoostedUpsellServiceImpl.fitStumpEnsemble(x, y, 25);

        double pHigh = GradientBoostedUpsellServiceImpl.predictProbability(model, new double[]{0.82, 1.0, 1.0});
        double pLow = GradientBoostedUpsellServiceImpl.predictProbability(model, new double[]{0.18, 0.0, 0.1});
        assertTrue(pHigh > 0.70 && pLow < 0.30,
                "GBDT ensemble must separate positive and negative upsell propensities cleanly");
    }

    @Test
    void testJacobiEigenDecompositionDiagonalizesSymmetricMatrixAndPreservesTrace() {
        double[][] sym = {
                {3.0, 0.8, 0.4},
                {0.8, 2.2, 0.5},
                {0.4, 0.5, 1.8}
        };
        double originalTrace = sym[0][0] + sym[1][1] + sym[2][2];

        JacobiMenuCorrelationServiceImpl.JacobiOutcome res =
                JacobiMenuCorrelationServiceImpl.solveJacobiEigen(sym, 30);

        assertTrue(res.offDiagNorm() < 1e-7, "Jacobi off-diagonal norm must vanish");
        double eigSum = Arrays.stream(res.eigenvalues()).sum();
        assertEquals(originalTrace, eigSum, 1e-6, "Trace must be rotationally invariant");
    }

    @Test
    void testAStarNavigatesAroundBlockedObstaclesWithOptimalCost() {
        double inf = Double.POSITIVE_INFINITY;
        double[][] grid = {
                {1.0, 1.0, 1.0},
                {inf, inf, 1.0},
                {1.0, 1.0, 1.0}
        };

        AStarDeliveryGridServiceImpl.AStarOutcome res =
                AStarDeliveryGridServiceImpl.findOptimalGridPath(grid, 0, 0, 2, 0);

        assertEquals(6.0, res.totalCost(), 1e-6,
                "A* must detour (0,0)->(0,1)->(0,2)->(1,2)->(2,2)->(2,1)->(2,0) around central wall (cost=6)");
        for (int[] rc : res.pathCoords()) {
            assertFalse(Double.isInfinite(grid[rc[0]][rc[1]]), "Path must never enter blocked road");
        }
    }
}

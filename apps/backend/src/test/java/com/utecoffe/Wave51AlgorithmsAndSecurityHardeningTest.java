package com.utecoffe;

import com.utecoffe.aspect.AuditLogAspect;
import com.utecoffe.aspect.Auditable;
import com.utecoffe.controller.api.DiagController;
import com.utecoffe.controller.mvc.CustomErrorController;
import com.utecoffe.dto.response.DynamicPricingResultDto;
import com.utecoffe.entity.AuditLog;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Product;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.AuditLogRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.servlet.RequestDispatcher;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.ExtendedModelMap;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave51AlgorithmsAndSecurityHardeningTest {

    @Mock private ProductRepository productRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private UserRepository userRepository;
    @Mock private SimpMessagingTemplate messagingTemplate;

    @InjectMocks private DynamicPricingServiceImpl dynamicPricingService;
    @InjectMocks private AuditLogAspect auditLogAspect;
    @InjectMocks private OrderNotificationService orderNotificationService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------
    // 1. Wave 51 Security, Validation, Error, Audit & STOMP Hardening
    // ------------------------------------------------------------------

    @Test
    @SuppressWarnings("unchecked")
    void testDiagControllerRedactsRawCredentialsAndOmitLiveQuery() {
        DiagController controller = new DiagController();
        Map<String, Object> result = controller.diag();

        assertEquals("UP", result.get("status"));
        Map<String, Object> env = (Map<String, Object>) result.get("environment");
        assertNotNull(env);
        assertFalse(env.containsKey("DB_USERNAME"), "Diag endpoint must not expose raw DB_USERNAME");
        assertTrue(env.containsKey("DB_USERNAME_SET"), "Diag endpoint should expose boolean DB_USERNAME_SET");

        Map<String, Object> dbDirectTest = (Map<String, Object>) result.get("dbDirectTest");
        assertNotNull(dbDirectTest);
        assertFalse(dbDirectTest.containsKey("targetUser"), "dbDirectTest must not expose raw targetUser");
        assertTrue(dbDirectTest.containsKey("targetUserConfigured"));
    }

    @Test
    void testDynamicPricingRejectsInvalidIdsAndHandlesNullRepoReturn() {
        assertThrows(IllegalArgumentException.class, () -> dynamicPricingService.calculateDynamicPrice(null));
        assertThrows(IllegalArgumentException.class, () -> dynamicPricingService.calculateDynamicPrice(0L));

        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> dynamicPricingService.calculateDynamicPrice(999L));

        when(productRepository.findAvailableWithCategory()).thenReturn(null);
        List<DynamicPricingResultDto> empty = dynamicPricingService.evaluateStorewidePricing();
        assertNotNull(empty);
        assertTrue(empty.isEmpty());

        Product p = Product.builder()
                .id(10L)
                .name("Arabica Pour-Over")
                .basePrice(new BigDecimal("45000"))
                .category(Category.builder().name("Coffee").build())
                .build();
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        DynamicPricingResultDto priced = dynamicPricingService.calculateDynamicPrice(10L);
        assertEquals(10L, priced.getProductId());
        assertNotNull(priced.getDynamicPrice());
    }

    @Test
    void testCustomErrorControllerHandlesInvalidStatusCodeAnd401Gracefully() {
        CustomErrorController controller = new CustomErrorController();

        MockHttpServletRequest reqInvalid = new MockHttpServletRequest();
        reqInvalid.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, "NOT_A_NUMBER");
        ExtendedModelMap modelInvalid = new ExtendedModelMap();
        assertEquals("error/500", controller.handleError(reqInvalid, modelInvalid));

        MockHttpServletRequest req401 = new MockHttpServletRequest();
        req401.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, "401");
        ExtendedModelMap model401 = new ExtendedModelMap();
        assertEquals("error/403", controller.handleError(req401, model401));
        assertEquals(401, model401.get("errorCode"));

        MockHttpServletRequest req429 = new MockHttpServletRequest();
        req429.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, "429");
        ExtendedModelMap model429 = new ExtendedModelMap();
        assertEquals("error/404", controller.handleError(req429, model429));
        assertEquals(429, model429.get("errorCode"));
    }

    @Test
    void testAuditLogAspectBoundsOversizedDetailsAndHandlesFailuresSafely() throws Throwable {
        ProceedingJoinPoint jpOk = mock(ProceedingJoinPoint.class);
        Signature sigOk = mock(Signature.class);
        when(sigOk.toShortString()).thenReturn("OrderService.checkout(" + "arg,".repeat(150) + ")");
        when(jpOk.getSignature()).thenReturn(sigOk);
        when(jpOk.proceed()).thenReturn("OK");

        Auditable auditable = mock(Auditable.class);
        when(auditable.action()).thenReturn("CHECKOUT");
        when(auditable.entityName()).thenReturn("Order");

        Object okRes = auditLogAspect.auditOperation(jpOk, auditable);
        assertEquals("OK", okRes);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        String savedDetails = captor.getValue().getDetails();
        assertNotNull(savedDetails);
        assertTrue(savedDetails.length() <= 480, "AuditLog details must be capped <= 480 chars");

        ProceedingJoinPoint jpFail = mock(ProceedingJoinPoint.class);
        Signature sigFail = mock(Signature.class);
        when(sigFail.toShortString()).thenReturn("OrderService.fail(..)");
        when(jpFail.getSignature()).thenReturn(sigFail);
        when(jpFail.proceed()).thenThrow(new IllegalStateException("DB error\nline2\r\n" + "X".repeat(800)));

        assertThrows(IllegalStateException.class, () -> auditLogAspect.auditOperation(jpFail, auditable));
        verifyNoMoreInteractions(auditLogRepository);
    }

    @Test
    void testOrderNotificationSanitizesStompOrderCodeDestination() {
        Order dirtyOrder = Order.builder()
                .orderCode("ORD-101/../../admin\n")
                .status(OrderStatus.PREPARING)
                .build();

        orderNotificationService.notifyOrderStatusChanged(dirtyOrder, "Đang pha chế");

        verify(messagingTemplate).convertAndSend(
                eq("/topic/order/ORD-101admin"),
                any(Map.class));
    }

    // ------------------------------------------------------------------
    // 2. Wave 51 Five New OR / ML / Statistical / Compression Engines
    // ------------------------------------------------------------------

    @Test
    void testBranchAndBoundMatchesExactGlobalOptimumAndPrunesSubtrees() {
        double[][] costMatrix = {
                {12.0, 4.0, 9.0, 15.0},
                {3.0, 14.0, 8.0, 7.0},
                {11.0, 6.0, 2.0, 13.0},
                {9.0, 10.0, 12.0, 5.0}
        };

        BranchAndBoundDispatchServiceImpl.BbSolution sol =
                BranchAndBoundDispatchServiceImpl.solveBranchAndBound(costMatrix);

        // Optimal assignment: (0->1:4) + (1->0:3) + (2->2:2) + (3->3:5) = 14.0
        assertEquals(14.0, sol.bestCost(), 1e-6);
        assertEquals(1, sol.assignment()[0]);
        assertEquals(0, sol.assignment()[1]);
        assertEquals(2, sol.assignment()[2]);
        assertEquals(3, sol.assignment()[3]);
        assertTrue(sol.nodesPruned() > 0, "Lower-bound pruning should prune suboptimal branches");
    }

    @Test
    void testGaussianProcessKrigingTracksObservedPointsAndHonorsConfidenceInterval() {
        double[] trainX = {7, 9, 12, 16, 20};
        double[] trainY = {24, 62, 74, 48, 88};
        double[] testX = {7, 10.5, 20, 23};

        List<GaussianProcessSeatingServiceImpl.GpPrediction> preds =
                GaussianProcessSeatingServiceImpl.fitAndPredictGp(trainX, trainY, testX, 2.5, 4.0);

        assertEquals(4, preds.size());
        // Prediction near observed x=7 and x=20 must stay close with smaller uncertainty than far x=23
        assertEquals(24.0, preds.get(0).mean(), 6.0);
        assertTrue(preds.get(3).stdDev() > preds.get(0).stdDev(),
                "Extrapolation stdDev at x=23 must exceed observed point stdDev at x=7");
        for (GaussianProcessSeatingServiceImpl.GpPrediction p : preds) {
            assertTrue(p.mean() >= 0.0 && p.mean() <= 100.0);
            assertTrue(p.stdDev() > 0.0);
        }
    }

    @Test
    void testWelchTTestIdentifiesSignificantDifferenceWithPositiveHedgesG() {
        double[] baseline = {3.6, 3.8, 3.5, 3.7, 3.9, 3.6, 3.7, 3.8};
        double[] treatment = {4.5, 4.6, 4.4, 4.7, 4.5, 4.6, 4.8, 4.4};

        WelchExperimentTestServiceImpl.WelchOutcome outcome =
                WelchExperimentTestServiceImpl.evaluateWelchTTest(baseline, treatment);

        assertTrue(outcome.tStat() > 6.0, "Clearly separated samples should yield large positive t-statistic");
        assertTrue(outcome.twoTailedPValue() < 0.001, "p-value should be statistically significant < 0.001");
        assertTrue(outcome.hedgesG() > 1.5, "Large effect size expected");
        assertTrue(outcome.df() > 5.0 && outcome.df() <= 14.0);
    }

    @Test
    void testHuffmanCodecIsPrefixFreeAndMeetsShannonSourceCodingTheorem() {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("Less Ice", 0.40);
        weights.put("Less Sugar", 0.25);
        weights.put("Oat Milk", 0.15);
        weights.put("Extra Shot", 0.10);
        weights.put("Cheese Foam", 0.10);

        HuffmanTicketCodecServiceImpl.HuffmanOutcome codec =
                HuffmanTicketCodecServiceImpl.buildHuffmanCodec(weights);

        assertTrue(codec.avgBitsPerSymbol() >= codec.entropyBits() - 1e-6);
        assertTrue(codec.avgBitsPerSymbol() < codec.entropyBits() + 1.0);
        assertTrue(codec.codes().get("Less Ice").length() <= codec.codes().get("Cheese Foam").length());

        // Verify prefix-free property across every distinct symbol pair
        List<String> codewords = new ArrayList<>(codec.codes().values());
        for (int i = 0; i < codewords.size(); i++) {
            for (int j = 0; j < codewords.size(); j++) {
                if (i != j) {
                    assertFalse(codewords.get(j).startsWith(codewords.get(i)),
                            "Huffman code must be prefix-free");
                }
            }
        }
    }

    @Test
    void testNelderMeadSimplexConvergesTowardMinimumQuadraticLoss() {
        double[] initial = {85.0, 22.0, 35.0};
        double[] steps = {4.0, 5.0, 15.0};

        NelderMeadBrewServiceImpl.SimplexOutcome outcome = NelderMeadBrewServiceImpl.optimizeSimplex(
                initial, steps,
                x -> Math.pow(x[0] - 92.5, 2) + Math.pow(x[1] - 34.0, 2) + 0.2 * Math.pow(x[2] - 110.0, 2)
        );

        assertTrue(outcome.bestScore() < outcome.initialScore());
        assertTrue(outcome.bestScore() < 0.05, "Simplex should converge very close to 0 minimum");
        assertEquals(92.5, outcome.bestParams()[0], 0.3);
        assertEquals(34.0, outcome.bestParams()[1], 0.3);
        assertEquals(110.0, outcome.bestParams()[2], 0.6);
    }
}

package com.utecoffe;

import com.utecoffe.controller.api.KdsRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.api.ReviewRestController;
import com.utecoffe.controller.api.StoreRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.repository.*;
import com.utecoffe.security.JwtAuthenticationFilter;
import com.utecoffe.security.JwtTokenProvider;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Wave13AlgorithmsAndAuthHardeningTest {

    // =========================================================================
    // 1. INFINITE-HORIZON MDP VALUE ITERATION EQUIPMENT MAINTENANCE
    // =========================================================================

    @Test
    @DisplayName("MDP Value Iteration converges monotonically across degradation states and avoids downtime")
    void testEspressoMdpValueIteration() {
        var mdp = EspressoEquipmentMdpServiceImpl.solveMaintenanceValueIteration(0.92);
        assertTrue(mdp.residual() < 1e-5);
        assertEquals(0, mdp.optimalActions()[0], "Mint state must choose low-cost Continue action");
        assertTrue(mdp.optimalActions()[3] >= 1, "Critical state must intervene instead of continuing breakdown");
        assertTrue(mdp.values()[0] < mdp.values()[3], "Discounted cost increases strictly with machine wear");

        EspressoEquipmentMdpServiceImpl svc = new EspressoEquipmentMdpServiceImpl();
        EquipmentHealthMdpDto dto = svc.solveMaintenanceMdp(1L, 0.92);
        assertEquals(4, dto.getStatePolicies().size());
    }

    // =========================================================================
    // 2. K-MEANS++ CLUSTERING & SILHOUETTE COEFFICIENT
    // =========================================================================

    @Test
    @DisplayName("K-Means++ cleanly separates well-spaced store archetypes with high positive Silhouette score")
    void testKMeansPlusPlusSilhouette() {
        double[][] pts = {
                {50_000, 10, 80},
                {52_000, 12, 85},
                {95_000, 45, 30},
                {98_000, 48, 28}
        };
        var out = KMeansStoreClusterServiceImpl.fitKMeansWithSilhouette(pts, 2);
        assertEquals(out.clusterOfPoint()[0], out.clusterOfPoint()[1]);
        assertEquals(out.clusterOfPoint()[2], out.clusterOfPoint()[3]);
        assertNotEquals(out.clusterOfPoint()[0], out.clusterOfPoint()[2]);
        assertTrue(out.meanSilhouette() > 0.70, "Clear 2 clusters should yield Silhouette > 0.70");

        KMeansStoreClusterServiceImpl svc = new KMeansStoreClusterServiceImpl(
                mock(StoreRepository.class), mock(StoreTableRepository.class), mock(OrderRepository.class));
        StoreTopologyClustersDto dto = svc.clusterStoreArchetypes(3);
        assertTrue(dto.getMeanSilhouetteScore() > 0.0);
        assertFalse(dto.getAssignments().isEmpty());
    }

    // =========================================================================
    // 3. KAHN TOPOLOGICAL SORT & CPM CRITICAL PATH DAG
    // =========================================================================

    @Test
    @DisplayName("CPM finds exact parallel makespan and rejects cyclic BOM dependencies")
    void testKahnTopologicalCpmDag() {
        List<TopologicalPrepDagServiceImpl.PrepNode> dag = List.of(
                new TopologicalPrepDagServiceImpl.PrepNode("A", "Grind", 10, List.of()),
                new TopologicalPrepDagServiceImpl.PrepNode("B", "Extract", 30, List.of("A")),
                new TopologicalPrepDagServiceImpl.PrepNode("C", "Whisk Foam", 20, List.of()),
                new TopologicalPrepDagServiceImpl.PrepNode("D", "Pour Top", 10, List.of("B", "C"))
        );
        var cpm = TopologicalPrepDagServiceImpl.solveCpmTopologicalDag(dag);
        assertEquals(50, cpm.makespanSec(), "A(10)+B(30)+D(10) critical path = 50s while C runs in parallel");
        assertEquals(70, cpm.serialSumSec());

        List<TopologicalPrepDagServiceImpl.PrepNode> cyclic = List.of(
                new TopologicalPrepDagServiceImpl.PrepNode("X", "Step X", 10, List.of("Y")),
                new TopologicalPrepDagServiceImpl.PrepNode("Y", "Step Y", 10, List.of("X"))
        );
        assertThrows(IllegalArgumentException.class, () -> TopologicalPrepDagServiceImpl.solveCpmTopologicalDag(cyclic));

        TopologicalPrepDagServiceImpl svc = new TopologicalPrepDagServiceImpl();
        PrepDagCriticalPathDto dto = svc.computeRecipeCriticalPath("Salt Latte");
        assertTrue(dto.getParallelismSpeedupPercent() > 15.0);
    }

    // =========================================================================
    // 4. MULTINOMIAL NAIVE BAYES VIETNAMESE REVIEW SENTIMENT
    // =========================================================================

    @Test
    @DisplayName("Laplace Naive Bayes accurately distinguishes praise vs critical defect reviews in log-space")
    void testNaiveBayesSentimentClassifier() {
        var pos = NaiveBayesReviewSentimentServiceImpl.classifyVietnameseText("Cà phê thơm béo đậm đà rất ngon", 5);
        assertEquals("POSITIVE_DELIGHT", pos.label());
        assertTrue(pos.confidencePercent() > 70.0);

        var neg = NaiveBayesReviewSentimentServiceImpl.classifyVietnameseText("Giao chậm ly nguội vị khét nhạt quá tệ", 1);
        assertEquals("CRITICAL_DEFECT", neg.label());
        assertTrue(neg.confidencePercent() > 70.0);

        NaiveBayesReviewSentimentServiceImpl svc = new NaiveBayesReviewSentimentServiceImpl(mock(ReviewRepository.class));
        ReviewSentimentNbDto dto = svc.classifyCustomerReviews();
        assertTrue(dto.getPositiveCount() >= 1 && dto.getCriticalDefectCount() >= 1);
    }

    // =========================================================================
    // 5. CHEBYSHEV POLYTOPE MAX-MIN BLEND TOLERANCE CENTERING
    // =========================================================================

    @Test
    @DisplayName("Chebyshev blend centering finds feasible simplex mix inside corridor bounds")
    void testChebyshevPolytopeBlendCenter() {
        ChebyshevBlendCenterServiceImpl svc = new ChebyshevBlendCenterServiceImpl();
        PolytopeBlendMarginDto dto = svc.solveRobustChebyshevBlend();
        double sumW = dto.getBlendWeights().stream().mapToDouble(PolytopeBlendMarginDto.OriginBlendShare::getWeightPercent).sum();
        assertEquals(100.0, sumW, 0.5);
        assertTrue(dto.getChebyshevToleranceRadius() > 0.0, "Feasible blend corridor must yield positive Chebyshev radius");
        assertTrue(dto.getResultingAcidity() >= 2.9 && dto.getResultingAcidity() <= 3.8);
    }

    // =========================================================================
    // 6. WAVE 13 HARDENING: STALE JWT GUARD, IDEMPOTENCY LONG-KEY & WIRING
    // =========================================================================

    @Test
    @DisplayName("JwtAuthenticationFilter clears context safely when token points to disabled/missing user; Idempotency handles long keys")
    void testWave13JwtFilterIdempotencyAndControllerWiring() throws Exception {
        // 1. Stale/disabled-account JWT does not throw HTTP 500 from JwtAuthenticationFilter
        SecurityContextHolder.clearContext();
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter();
        JwtTokenProvider tokenProvider = mock(JwtTokenProvider.class);
        UserDetailsService uds = mock(UserDetailsService.class);
        ReflectionTestUtils.setField(filter, "tokenProvider", tokenProvider);
        ReflectionTestUtils.setField(filter, "customUserDetailsService", uds);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(req.getHeader("Authorization")).thenReturn("Bearer valid-token-disabled-user");
        when(tokenProvider.validateToken("valid-token-disabled-user")).thenReturn(true);
        when(tokenProvider.getUsernameFromJwt("valid-token-disabled-user")).thenReturn("disabled@utecoffe.vn");
        when(uds.loadUserByUsername("disabled@utecoffe.vn")).thenThrow(new UsernameNotFoundException("Disabled"));

        assertDoesNotThrow(() -> filter.doFilter(req, res, chain));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(req, res);

        // 2. IdempotencyServiceImpl handles >200 char keys safely via SHA-256 bounding
        IdempotencyServiceImpl idemp = new IdempotencyServiceImpl();
        String giantKey = "idem-" + "x".repeat(300);
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED,
                idemp.checkAndLock(giantKey, "hash-a").getAction());
        assertEquals(IdempotencyService.IdempotencyCheckResult.Action.CONFLICT,
                idemp.checkAndLock(giantKey, "hash-b").getAction());

        // 3. Wave 13 endpoint wiring verification
        StoreRestController storeCtrl = new StoreRestController();
        KMeansStoreClusterService kmSvc = mock(KMeansStoreClusterService.class);
        when(kmSvc.clusterStoreArchetypes(3)).thenReturn(StoreTopologyClustersDto.builder().kClusters(3).build());
        ReflectionTestUtils.setField(storeCtrl, "kMeansStoreClusterService", kmSvc);
        assertEquals(200, storeCtrl.getArchetypeClusters(3).getStatusCode().value());

        KdsRestController kdsCtrl = new KdsRestController();
        EspressoEquipmentMdpService mdpSvc = mock(EspressoEquipmentMdpService.class);
        when(mdpSvc.solveMaintenanceMdp(1L, 0.92)).thenReturn(EquipmentHealthMdpDto.builder().storeId(1L).build());
        TopologicalPrepDagService dagSvc = mock(TopologicalPrepDagService.class);
        when(dagSvc.computeRecipeCriticalPath(null)).thenReturn(PrepDagCriticalPathDto.builder().makespanSeconds(57).build());
        ReflectionTestUtils.setField(kdsCtrl, "espressoEquipmentMdpService", mdpSvc);
        ReflectionTestUtils.setField(kdsCtrl, "topologicalPrepDagService", dagSvc);
        assertEquals(200, kdsCtrl.getEquipmentMdp(1L, 0.92).getStatusCode().value());
        assertEquals(200, kdsCtrl.getPrepCriticalPath(null).getStatusCode().value());

        ReviewRestController revCtrl = new ReviewRestController();
        NaiveBayesReviewSentimentService nbSvc = mock(NaiveBayesReviewSentimentService.class);
        when(nbSvc.classifyCustomerReviews()).thenReturn(ReviewSentimentNbDto.builder().reviewsAnalyzed(4).build());
        ReflectionTestUtils.setField(revCtrl, "naiveBayesReviewSentimentService", nbSvc);
        assertEquals(200, revCtrl.getReviewSentimentNb().getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        ChebyshevBlendCenterService chebSvc = mock(ChebyshevBlendCenterService.class);
        when(chebSvc.solveRobustChebyshevBlend()).thenReturn(PolytopeBlendMarginDto.builder().originComponents(4).build());
        ReflectionTestUtils.setField(prodCtrl, "chebyshevBlendCenterService", chebSvc);
        assertEquals(200, prodCtrl.getChebyshevBlend().getStatusCode().value());
    }
}

package com.utecoffe;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.utecoffe.controller.api.InventoryRestController;
import com.utecoffe.controller.api.ProductRestController;
import com.utecoffe.controller.api.ReservationRestController;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import jakarta.persistence.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Wave9AlgorithmsAndAuthzHardeningTest {

    // =========================================================================
    // 1. CLOSED-LOOP DISCRETE PID THERMAL ROAST CURVE CONTROLLER
    // =========================================================================

    @Test
    @DisplayName("PID roast controller tracks S-curve setpoint cleanly with anti-windup and physically plausible drop temperature")
    void testPidRoastCurveController() {
        var pid = RoastCurvePidControlServiceImpl.simulateClosedLoopPid(12, 4.2, 0.85, 1.4);
        assertEquals(13, pid.steps().size());
        assertTrue(pid.dropTemp() >= 198.0 && pid.dropTemp() <= 212.0,
                "Drop temperature (" + pid.dropTemp() + "C) must land in specialty roast finish window");
        assertTrue(pid.rmsErrorCelsius() < 15.0, "PID tracking error should remain tightly bounded");
        for (var s : pid.steps()) {
            assertTrue(s.getBurnerPowerPercent() >= 5.0 && s.getBurnerPowerPercent() <= 100.0);
        }

        RoastCurvePidControlServiceImpl svc = new RoastCurvePidControlServiceImpl(mock(IngredientRepository.class));
        RoastCurvePidProfileDto dto = svc.simulatePidRoastProfile("Cầu Đất Arabica", 12);
        assertEquals(13, dto.getCurveSteps().size());
        assertTrue(dto.getDevelopmentTimeRatioPercent() >= 8.0);
    }

    // =========================================================================
    // 2. CLARK-SCARF GUARANTEED SERVICE MODEL (GSM) MULTI-ECHELON INVENTORY
    // =========================================================================

    @Test
    @DisplayName("GSM multi-echelon cut strictly lowers safety working capital relative to decoupled buffers")
    void testMultiEchelonClarkScarfGsm() {
        var gsm = MultiEchelonSafetyStockServiceImpl.evaluateOptimalEchelonCut(3, 5, 2, 10.0, 100_000.0, 1.96);
        assertTrue(gsm.gsmOptimalCost() < gsm.naiveDecoupledCost(),
                "GSM capital (" + gsm.gsmOptimalCost() + ") must beat naive decoupled (" + gsm.naiveDecoupledCost() + ")");
        assertTrue(gsm.optimalHubServiceDays() >= 0 && gsm.optimalHubServiceDays() <= 5);

        MultiEchelonSafetyStockServiceImpl svc = new MultiEchelonSafetyStockServiceImpl(
                mock(StoreRepository.class), mock(IngredientRepository.class), mock(StoreInventoryRepository.class));
        MultiEchelonInventoryDto dto = svc.optimizeClarkScarfEchelon(1.96);
        assertTrue(dto.getCapitalReductionPercent() > 15.0);
        assertFalse(dto.getSkuPolicies().isEmpty());
    }

    // =========================================================================
    // 3. KAPLAN-MEIER PRODUCT-LIMIT SURVIVAL ESTIMATOR & GREENWOOD CI
    // =========================================================================

    @Test
    @DisplayName("Kaplan-Meier survival monotonically non-increases with Greenwood CI inside [0%, 100%]")
    void testKaplanMeierRetentionSurvival() {
        List<KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation> obs = List.of(
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(5, false),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(10, true),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(12, true),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(19, true),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(25, false),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(35, true),
                new KaplanMeierChurnSurvivalServiceImpl.SurvivalObservation(50, false)
        );
        var km = KaplanMeierChurnSurvivalServiceImpl.computeKaplanMeierCurve(obs);
        double prev = 100.0;
        for (var pt : km.points()) {
            assertTrue(pt.getSurvivalProbabilityPercent() <= prev + 1e-9);
            assertTrue(pt.getGreenwoodCi95LowerPercent() >= 0.0);
            assertTrue(pt.getGreenwoodCi95UpperPercent() <= 100.0);
            assertTrue(pt.getGreenwoodCi95LowerPercent() <= pt.getSurvivalProbabilityPercent() + 1e-6);
            prev = pt.getSurvivalProbabilityPercent();
        }
        assertEquals(4, km.totalEvents());
        assertEquals(3, km.totalCensored());

        KaplanMeierChurnSurvivalServiceImpl svc = new KaplanMeierChurnSurvivalServiceImpl(mock(OrderRepository.class));
        CustomerSurvivalCurveDto dto = svc.estimateRetentionSurvival();
        assertFalse(dto.getSurvivalCurve().isEmpty());
        assertTrue(dto.getPeakHazardWindowDay() > 0);
    }

    // =========================================================================
    // 4. NERNST-BRUNNER COLD BREW DIFFUSION & GOLDEN-SECTION SEARCH
    // =========================================================================

    @Test
    @DisplayName("Golden-section search finds unimodal steep peak between [10h, 20h] outperforming boundary times")
    void testGoldenSectionColdBrewOptimization() {
        double[] opt = ColdBrewSteepDiffusionServiceImpl.optimizeGoldenSectionSteepTime(6.0, 24.0, 5.0, 1e-4);
        double tStar = opt[0];
        double uStar = opt[1];
        assertTrue(tStar >= 10.0 && tStar <= 20.0, "Optimal steep time (" + tStar + "h) should lie in balanced interior");
        assertTrue(uStar >= ColdBrewSteepDiffusionServiceImpl.evaluateSensoryUtility(6.0, 5.0));
        assertTrue(uStar >= ColdBrewSteepDiffusionServiceImpl.evaluateSensoryUtility(24.0, 5.0));

        ColdBrewSteepDiffusionServiceImpl svc = new ColdBrewSteepDiffusionServiceImpl(mock(ProductRepository.class));
        ColdBrewSteepPlanDto dto = svc.optimizeColdBrewSteep("Ethiopia Guji", 5.0);
        assertEquals(10, dto.getKineticSamples().size());
        assertTrue(dto.getExpectedTdsPercent() > 0.8);
    }

    // =========================================================================
    // 5. MARKOWITZ MEAN-VARIANCE MENU PORTFOLIO SIMPLEX QP
    // =========================================================================

    @Test
    @DisplayName("Euclidean simplex projection enforces sum(w)=1, w>=0 and Markowitz solver favors high Sharpe asset")
    void testMarkowitzMenuPortfolioOptimization() {
        double[] proj = QuadraticMarkowitzMenuServiceImpl.projectOntoSimplex(new double[]{2.0, -1.0, 0.5});
        assertEquals(1.0, Arrays.stream(proj).sum(), 1e-9);
        for (double w : proj) assertTrue(w >= -1e-12);

        double[] mu = {40.0, 22.0, 18.0};
        double[][] sigma = {
                {16.0, 0.0, 0.0},
                {0.0, 25.0, 0.0},
                {0.0, 0.0, 25.0}
        };
        var sol = QuadraticMarkowitzMenuServiceImpl.solveMarkowitzSimplex(mu, sigma, 1.5);
        assertEquals(1.0, Arrays.stream(sol.weights()).sum(), 1e-6);
        assertTrue(sol.weights()[0] > sol.weights()[1] && sol.weights()[0] > sol.weights()[2],
                "Highest return & lowest variance asset 0 must hold highest weight");

        QuadraticMarkowitzMenuServiceImpl svc = new QuadraticMarkowitzMenuServiceImpl(
                mock(ProductRepository.class), mock(OrderItemRepository.class));
        MarkowitzMenuFrontierDto dto = svc.optimizeMenuPortfolio(1.5);
        assertFalse(dto.getAllocations().isEmpty());
        assertTrue(dto.getPortfolioSharpeLikeRatio() > 0.0);
    }

    // =========================================================================
    // 6. WAVE 9 SECURITY: RESERVATION IDOR GUARD, JPA INDEXES & CONTROLLER WIRING
    // =========================================================================

    @Test
    @DisplayName("ReservationRestController blocks cross-user IDOR reads (403) and masks notes for public calls")
    void testWave9ReservationIdorJpaIndexesAndWiring() throws Exception {
        ReservationRestController resCtrl = new ReservationRestController();
        TableReservationService resSvc = mock(TableReservationService.class);
        AuthService authSvc = mock(AuthService.class);
        ReflectionTestUtils.setField(resCtrl, "reservationService", resSvc);
        ReflectionTestUtils.setField(resCtrl, "authService", authSvc);

        User owner = User.builder().id(10L).email("owner@utecoffe.vn").build();
        User intruder = User.builder().id(99L).email("intruder@utecoffe.vn").build();
        TableReservation ownedRes = TableReservation.builder()
                .id(5L)
                .user(owner)
                .note("Private anniversary VIP room")
                .build();

        when(resSvc.getReservationById(5L)).thenReturn(ownedRes);
        when(authSvc.getByEmail("intruder@utecoffe.vn")).thenReturn(intruder);
        when(authSvc.getByEmail("owner@utecoffe.vn")).thenReturn(owner);

        // Authenticated non-staff user B attempting to view user A's reservation must get 403
        UserDetails intruderPrincipal = org.springframework.security.core.userdetails.User
                .withUsername("intruder@utecoffe.vn").password("x").authorities("ROLE_CUSTOMER").build();
        assertEquals(403, resCtrl.getReservation(5L, intruderPrincipal).getStatusCode().value());

        // Owner gets 200 OK
        UserDetails ownerPrincipal = org.springframework.security.core.userdetails.User
                .withUsername("owner@utecoffe.vn").password("x").authorities("ROLE_CUSTOMER").build();
        assertEquals(200, resCtrl.getReservation(5L, ownerPrincipal).getStatusCode().value());

        // Store reservations list masks customer private note for non-staff
        TableReservation storeRes = TableReservation.builder().id(7L).note("Secret phone note").build();
        when(resSvc.getStoreReservations(1L)).thenReturn(List.of(storeRes));
        var listResp = resCtrl.getStoreReservations(1L, intruderPrincipal);
        assertEquals(200, listResp.getStatusCode().value());
        assertNull(listResp.getBody().getData().get(0).getNote());

        // Entity JPA Indexes & @JsonIgnore on Payment.order
        assertTrue(Arrays.stream(StoreInventory.class.getAnnotation(Table.class).indexes())
                .anyMatch(idx -> "idx_store_inv_stock".equals(idx.name())));
        assertEquals(2, Recipe.class.getAnnotation(Table.class).indexes().length);
        assertEquals(2, Product.class.getAnnotation(Table.class).indexes().length);
        assertNotNull(Payment.class.getDeclaredField("order").getAnnotation(JsonIgnore.class));

        // Controller wiring checks for Wave 9 endpoints
        InventoryRestController invCtrl = new InventoryRestController();
        RoastCurvePidControlService pidSvc = mock(RoastCurvePidControlService.class);
        when(pidSvc.simulatePidRoastProfile("Cầu Đất", 12)).thenReturn(RoastCurvePidProfileDto.builder().totalRoastMinutes(12).build());
        MultiEchelonSafetyStockService gsmSvc = mock(MultiEchelonSafetyStockService.class);
        when(gsmSvc.optimizeClarkScarfEchelon(1.96)).thenReturn(MultiEchelonInventoryDto.builder().activeBranches(3).build());
        ReflectionTestUtils.setField(invCtrl, "roastCurvePidControlService", pidSvc);
        ReflectionTestUtils.setField(invCtrl, "multiEchelonSafetyStockService", gsmSvc);
        assertEquals(200, invCtrl.getRoastPidCurve("Cầu Đất", 12).getStatusCode().value());
        assertEquals(200, invCtrl.getMultiEchelonGsm(1.96).getStatusCode().value());

        ProductRestController prodCtrl = new ProductRestController();
        ColdBrewSteepDiffusionService cbSvc = mock(ColdBrewSteepDiffusionService.class);
        when(cbSvc.optimizeColdBrewSteep("Ethiopia", 5.0)).thenReturn(ColdBrewSteepPlanDto.builder().optimalSteepHours(15.2).build());
        QuadraticMarkowitzMenuService qpSvc = mock(QuadraticMarkowitzMenuService.class);
        when(qpSvc.optimizeMenuPortfolio(1.5)).thenReturn(MarkowitzMenuFrontierDto.builder().menuAssetsCount(4).build());
        ReflectionTestUtils.setField(prodCtrl, "coldBrewSteepDiffusionService", cbSvc);
        ReflectionTestUtils.setField(prodCtrl, "quadraticMarkowitzMenuService", qpSvc);
        assertEquals(200, prodCtrl.getColdBrewSteep("Ethiopia", 5.0).getStatusCode().value());
        assertEquals(200, prodCtrl.getMarkowitzMenuMix(1.5).getStatusCode().value());
    }
}

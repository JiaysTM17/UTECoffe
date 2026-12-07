package com.utecoffe;

import com.utecoffe.controller.api.AuthRestController;
import com.utecoffe.controller.api.OrderRestController;
import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.controller.api.ReviewRestController;
import com.utecoffe.dto.request.LoginRequest;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Review;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.*;
import com.utecoffe.security.JwtTokenProvider;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.*;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave48AlgorithmsAndSecurityHardeningTest {

    @Mock private OrderService orderService;
    @Mock private VnPayService vnPayService;
    @Mock private MoMoPaymentService moMoPaymentService;
    @Mock private VietQrService vietQrService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderNotificationService notificationService;

    @Mock private AuthService authService;
    @Mock private ReviewService reviewService;

    @Mock private StoreRepository storeRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider jwtTokenProvider;

    @InjectMocks private PaymentRestController paymentRestController;
    @InjectMocks private ReviewRestController reviewRestController;
    @InjectMocks private OrderRestController orderRestController;
    @InjectMocks private AuthRestController authRestController;
    @InjectMocks private ReviewServiceImpl reviewServiceImpl;
    @InjectMocks private OrderServiceImpl orderServiceImpl;
    @InjectMocks private AuthServiceImpl authServiceImpl;

    // ------------------------------------------------------------------
    // 1. Wave 48 Core Bug, Security & Null-Safety Hardening Tests
    // ------------------------------------------------------------------

    @Test
    void testPaymentCallbacksRejectMissingOrEmptyAmountsForPositiveOrders() throws Exception {
        Order order = Order.builder()
                .id(77L)
                .orderCode("ORD-PAY-77")
                .status(OrderStatus.PENDING)
                .finalAmount(BigDecimal.valueOf(85000))
                .build();

        when(vnPayService.verifyCallback(any())).thenReturn(true);
        when(orderService.getOrderByCode("ORD-PAY-77")).thenReturn(order);
        HttpServletResponse vnpResp = mock(HttpServletResponse.class);
        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_TxnRef", "ORD-PAY-77");
        vnpParams.put("vnp_ResponseCode", "00");
        // Omit vnp_Amount deliberately
        paymentRestController.vnpayCallback(vnpParams, vnpResp);
        verify(vnpResp).sendRedirect("/orders/tracking/ORD-PAY-77?payment=amount_mismatch");

        when(moMoPaymentService.verifySignature(any())).thenReturn(true);
        Map<String, String> momoPayload = new HashMap<>();
        momoPayload.put("orderId", "ORD-PAY-77");
        momoPayload.put("resultCode", "0");
        // Omit amount deliberately
        ResponseEntity<Map<String, Object>> momoResp = paymentRestController.momoCallback(momoPayload);
        assertEquals(400, momoResp.getStatusCode().value());
        assertEquals("Amount mismatch", momoResp.getBody().get("message"));

        ResponseEntity<ApiResponse<Map<String, Object>>> blankQr = paymentRestController.verifyVietQr("   ");
        assertEquals(400, blankQr.getStatusCode().value());
    }

    @Test
    void testControllersReturn401SafelyWhenPrincipalResolvesToNullUser() {
        UserDetails stalePrincipal = org.springframework.security.core.userdetails.User
                .withUsername("deleted@utecoffe.vn")
                .password("x")
                .roles("CUSTOMER")
                .build();
        when(authService.getByEmail("deleted@utecoffe.vn")).thenReturn(null);

        ReviewRequest revReq = new ReviewRequest();
        revReq.setProductId(1L);
        revReq.setRating(5);

        ResponseEntity<ApiResponse<Review>> revRes = reviewRestController.addReview(revReq, stalePrincipal);
        assertEquals(401, revRes.getStatusCode().value());

        ResponseEntity<ApiResponse<List<Order>>> ordersRes = orderRestController.getMyOrders(stalePrincipal);
        assertEquals(401, ordersRes.getStatusCode().value());

        ResponseEntity<ApiResponse<User>> meRes = authRestController.getCurrentUser(stalePrincipal);
        assertEquals(401, meRes.getStatusCode().value());
    }

    @Test
    void testMissingEntitiesThrowNoSuchElementExceptionForClean404Mapping() {
        when(userRepository.findById(9L)).thenReturn(Optional.of(User.builder().id(9L).build()));
        when(productRepository.findById(404L)).thenReturn(Optional.empty());
        ReviewRequest revReq = new ReviewRequest();
        revReq.setProductId(404L);
        revReq.setRating(5);
        assertThrows(NoSuchElementException.class, () -> reviewServiceImpl.addReview(revReq, 9L));

        OrderCreateRequest.OrderItemRequest item = new OrderCreateRequest.OrderItemRequest();
        item.setProductId(1L);
        item.setQuantity(1);
        OrderCreateRequest orderReq = new OrderCreateRequest();
        orderReq.setStoreId(404L);
        orderReq.setItems(List.of(item));
        when(storeRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> orderServiceImpl.createOrder(orderReq, null));

        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmailOrPhone("ghost@utecoffe.vn");
        loginReq.setPassword("secret123");
        Authentication auth = new UsernamePasswordAuthenticationToken("ghost@utecoffe.vn", "secret123");
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtTokenProvider.generateToken(auth)).thenReturn("jwt-token");
        when(userRepository.findByEmailOrPhoneNumber(any(), any())).thenReturn(Optional.empty());
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> authServiceImpl.authenticateApi(loginReq));
    }

    // ------------------------------------------------------------------
    // 2. Wave 48 Enterprise OR/ML Algorithm Tests
    // ------------------------------------------------------------------

    @Test
    void testExp3AdversarialRouterConcentratesProbabilityOnStrongestArm() {
        double[][] rewards = new double[140][3];
        for (int t = 0; t < 140; t++) {
            rewards[t][0] = 0.92;
            rewards[t][1] = 0.45;
            rewards[t][2] = 0.30;
        }
        Exp3AdversarialStoreRouterServiceImpl.Exp3Outcome outcome =
                Exp3AdversarialStoreRouterServiceImpl.runExp3(rewards, 0.12);

        double probSum = Arrays.stream(outcome.probabilities()).sum();
        assertEquals(1.0, probSum, 1e-6);
        assertEquals(0, outcome.chosenBestIdx(), "Exp3 must converge onto highest-reward arm 0");
        assertTrue(outcome.probabilities()[0] > outcome.probabilities()[1]);
    }

    @Test
    void testSinkhornOptimalTransportSatisfiesBiMarginalConstraints() {
        double[] supply = {60.0, 40.0};
        double[] demand = {30.0, 45.0, 25.0};
        double[][] costs = {
                {2.0, 6.0, 9.0},
                {8.0, 3.0, 2.5}
        };

        SinkhornOptimalTransportServiceImpl.SinkhornOutcome sol =
                SinkhornOptimalTransportServiceImpl.solveSinkhorn(supply, demand, costs, 1.5);

        assertTrue(sol.marginalErrorL1() < 1e-4, "Sinkhorn L1 marginal error must be tight, got " + sol.marginalErrorL1());
        double row0 = sol.planKg()[0][0] + sol.planKg()[0][1] + sol.planKg()[0][2];
        double col1 = sol.planKg()[0][1] + sol.planKg()[1][1];
        assertEquals(60.0, row0, 0.2);
        assertEquals(45.0, col1, 0.2);
    }

    @Test
    void testFloydWarshallFindsShorterRelayPathAndOptimalGraphCenter() {
        double[][] adj = {
                {0.0, 4.0, 20.0},
                {4.0, 0.0, 5.0},
                {20.0, 5.0, 0.0}
        };

        FloydWarshallStoreNetworkServiceImpl.FloydOutcome fw =
                FloydWarshallStoreNetworkServiceImpl.solveFloydWarshall(adj);

        assertEquals(9.0, fw.dist()[0][2], 1e-6, "Relay 0 -> 1 -> 2 (9 min) beats direct congested edge (20 min)");
        assertEquals(1, fw.centerIndex(), "Middle relay hub 1 has lowest eccentricity (5.0)");
        assertEquals(List.of(0, 1, 2), FloydWarshallStoreNetworkServiceImpl.reconstructPath(fw.nextHop(), 0, 2));
    }

    @Test
    void testIrlsLogisticCalibratorLearnsSeparableNoShowRiskWithHighAuc() {
        double[][] x = {
                {1, 1.0, 0.9, 1.0},
                {1, 1.0, 0.8, 1.0},
                {1, 0.9, 0.85, 0.9},
                {1, 0.0, 0.1, 0.0},
                {1, 0.1, 0.2, 0.0},
                {1, 0.0, 0.15, 0.1}
        };
        double[] y = {1.0, 1.0, 1.0, 0.0, 0.0, 0.0};

        LogisticNoShowCalibratorServiceImpl.IrlsFitOutcome fit =
                LogisticNoShowCalibratorServiceImpl.fitLogisticIrls(x, y, 0.5);

        assertTrue(fit.rocAuc() >= 0.95, "Expected crisp separation AUC >= 0.95, got " + fit.rocAuc());
        double pHigh = LogisticNoShowCalibratorServiceImpl.predictProbability(fit.weights(), new double[]{1, 1.0, 0.9, 1.0});
        double pLow = LogisticNoShowCalibratorServiceImpl.predictProbability(fit.weights(), new double[]{1, 0.0, 0.1, 0.0});
        assertTrue(pHigh > 0.75 && pLow < 0.25);
    }

    @Test
    void testLevenbergMarquardtFitsBaristaPowerLawLearningCurveAccurately() {
        // Exact underlying curve: T(n) = 1.80 + 3.60 * n^(-0.55)
        double[] shifts = {1, 2, 3, 4, 6, 8, 12, 16};
        double[] obs = new double[shifts.length];
        for (int i = 0; i < shifts.length; i++) {
            obs[i] = 1.80 + 3.60 * Math.pow(shifts[i], -0.55);
        }

        BaristaLearningCurveServiceImpl.LmCurveFit fit =
                BaristaLearningCurveServiceImpl.fitLevenbergMarquardt(shifts, obs);

        assertTrue(fit.rmse() < 0.05, "Levenberg-Marquardt RMSE should fit noiseless power-law within <0.05 min, got " + fit.rmse());
        assertEquals(1.80, fit.tMin(), 0.20);
        assertEquals(0.55, fit.b(), 0.12);
    }
}

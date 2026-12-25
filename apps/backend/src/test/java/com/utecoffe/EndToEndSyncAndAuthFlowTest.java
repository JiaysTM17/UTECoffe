package com.utecoffe;

import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.controller.mvc.AuthMvcController;
import com.utecoffe.dto.request.RegisterRequest;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Payment;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.PaymentRepository;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.MoMoPaymentService;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.VnPayService;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EndToEndSyncAndAuthFlowTest {

    @Test
    @DisplayName("MVC /auth/register form handler registers valid user and redirects to login")
    void testMvcRegisterSuccess() {
        AuthMvcController controller = new AuthMvcController();
        AuthService authService = mock(AuthService.class);
        ReflectionTestUtils.setField(controller, "authService", authService);

        RegisterRequest req = new RegisterRequest("Nguyen Van A", "newuser@utecoffe.vn", "0901234567", "Secret@2026");
        when(authService.register(req)).thenReturn(User.builder().id(10L).email("newuser@utecoffe.vn").build());

        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(req, "registerForm");
        ExtendedModelMap model = new ExtendedModelMap();
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String view = controller.processRegister(req, binding, model, redirect);
        assertEquals("redirect:/auth/login", view);
        assertEquals("true", redirect.getAttribute("registered"));
        verify(authService, times(1)).register(req);
    }

    @Test
    @DisplayName("MVC /auth/register surfaces duplicate email and validation errors on form view")
    void testMvcRegisterValidationAndDuplicateErrors() {
        AuthMvcController controller = new AuthMvcController();
        AuthService authService = mock(AuthService.class);
        ReflectionTestUtils.setField(controller, "authService", authService);

        RegisterRequest req = new RegisterRequest("Nguyen Van A", "admin@utecoffe.vn", "0901234567", "Secret@2026");
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Email da ton tai"));

        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(req, "registerForm");
        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.processRegister(req, binding, model, new RedirectAttributesModelMap());
        assertEquals("customer/register", view);
        assertEquals("Email da ton tai", model.getAttribute("errorMessage"));

        BeanPropertyBindingResult badBinding = new BeanPropertyBindingResult(req, "registerForm");
        badBinding.addError(new ObjectError("registerForm", "Mat khau phai co toi thieu 6 ky tu"));
        ExtendedModelMap model2 = new ExtendedModelMap();
        String view2 = controller.processRegister(req, badBinding, model2, new RedirectAttributesModelMap());
        assertEquals("customer/register", view2);
        assertEquals("Mat khau phai co toi thieu 6 ky tu", model2.getAttribute("errorMessage"));
    }

    @Test
    @DisplayName("PaymentRestController /momo/return verifies signature, marks PAID, and rejects malformed amounts")
    void testMoMoReturnAndMalformedAmounts() throws Exception {
        PaymentRestController controller = new PaymentRestController();
        OrderService orderService = mock(OrderService.class);
        MoMoPaymentService momoService = mock(MoMoPaymentService.class);
        VnPayService vnpayService = mock(VnPayService.class);
        PaymentRepository paymentRepo = mock(PaymentRepository.class);
        OrderNotificationService notifier = mock(OrderNotificationService.class);

        ReflectionTestUtils.setField(controller, "orderService", orderService);
        ReflectionTestUtils.setField(controller, "moMoPaymentService", momoService);
        ReflectionTestUtils.setField(controller, "vnPayService", vnpayService);
        ReflectionTestUtils.setField(controller, "paymentRepository", paymentRepo);
        ReflectionTestUtils.setField(controller, "notificationService", notifier);

        Order pendingOrder = Order.builder()
                .id(77L)
                .orderCode("UTE-261202-0077")
                .finalAmount(BigDecimal.valueOf(65000))
                .status(OrderStatus.PENDING)
                .build();
        Payment payment = Payment.builder().id(88L).order(pendingOrder).status(PaymentStatus.UNPAID).build();

        when(orderService.getOrderByCode("UTE-261202-0077")).thenReturn(pendingOrder);
        when(paymentRepo.findWithLockByOrderId(77L)).thenReturn(Optional.of(payment));
        when(momoService.verifySignature(any())).thenReturn(true);

        MockHttpServletResponse respOk = new MockHttpServletResponse();
        controller.momoReturn(Map.of(
                "orderId", "UTE-261202-0077",
                "resultCode", "0",
                "amount", "65000",
                "transId", "MOMO-TX-1"
        ), respOk);
        assertEquals("/orders/tracking/UTE-261202-0077?payment=success", respOk.getRedirectedUrl());
        assertEquals(PaymentStatus.PAID, payment.getStatus());

        // Malformed numeric amount must fail safely instead of bypassing validation
        MockHttpServletResponse respBadAmt = new MockHttpServletResponse();
        controller.momoReturn(Map.of(
                "orderId", "UTE-261202-0077",
                "resultCode", "0",
                "amount", "NaN_TAMPER"
        ), respBadAmt);
        assertEquals("/orders/tracking/UTE-261202-0077?payment=amount_mismatch", respBadAmt.getRedirectedUrl());

        when(vnpayService.verifyCallback(any())).thenReturn(true);
        MockHttpServletResponse respVnpBad = new MockHttpServletResponse();
        controller.vnpayCallback(Map.of(
                "vnp_TxnRef", "UTE-261202-0077",
                "vnp_ResponseCode", "00",
                "vnp_Amount", "INVALID"
        ), respVnpBad);
        assertEquals("/orders/tracking/UTE-261202-0077?payment=amount_mismatch", respVnpBad.getRedirectedUrl());
    }

    @Test
    @DisplayName("MVC /auth/quick-login authenticates allowlisted trial roles and blocks unknown keys or disabled mode")
    void testMvcQuickTrialLoginAllowlistAndDisabledGuard() {
        try {
            AuthMvcController controller = new AuthMvcController();
            UserDetailsService uds = mock(UserDetailsService.class);
            ReflectionTestUtils.setField(controller, "userDetailsService", uds);
            ReflectionTestUtils.setField(controller, "quickLoginEnabled", true);

            UserDetails bronzeUser = org.springframework.security.core.userdetails.User
                    .withUsername("phuong.bronze@utecoffe.vn").password("unused").roles("CUSTOMER").build();
            UserDetails baristaUser = org.springframework.security.core.userdetails.User
                    .withUsername("barista.thuduc@utecoffe.vn").password("unused").roles("BARISTA").build();
            UserDetails adminUser = org.springframework.security.core.userdetails.User
                    .withUsername("admin@utecoffe.vn").password("unused").roles("ADMIN").build();

            when(uds.loadUserByUsername("phuong.bronze@utecoffe.vn")).thenReturn(bronzeUser);
            when(uds.loadUserByUsername("barista.thuduc@utecoffe.vn")).thenReturn(baristaUser);
            when(uds.loadUserByUsername("admin@utecoffe.vn")).thenReturn(adminUser);

            MockHttpServletRequest reqBronze = new MockHttpServletRequest();
            MockHttpServletResponse respBronze = new MockHttpServletResponse();
            assertEquals("redirect:/", controller.quickLogin("bronze", reqBronze, respBronze));
            Object ctxObj = reqBronze.getSession(false).getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            assertNotNull(ctxObj);
            assertEquals("phuong.bronze@utecoffe.vn", ((SecurityContext) ctxObj).getAuthentication().getName());

            assertEquals("redirect:/barista/kds", controller.quickLogin("barista", new MockHttpServletRequest(), new MockHttpServletResponse()));
            assertEquals("redirect:/admin/dashboard", controller.quickLogin("admin", new MockHttpServletRequest(), new MockHttpServletResponse()));

            // Unknown account key must be rejected cleanly
            assertEquals("redirect:/auth/login?error=true", controller.quickLogin("hacker", new MockHttpServletRequest(), new MockHttpServletResponse()));
            verify(uds, never()).loadUserByUsername("hacker");

            // Disabled toggle rejects all quick login attempts
            ReflectionTestUtils.setField(controller, "quickLoginEnabled", false);
            assertEquals("redirect:/auth/login?error=true", controller.quickLogin("admin", new MockHttpServletRequest(), new MockHttpServletResponse()));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}

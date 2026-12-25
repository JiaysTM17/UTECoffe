package com.utecoffe;

import com.utecoffe.controller.api.OrderRestController;
import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.controller.api.ReservationRestController;
import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.controller.mvc.BaristaController;
import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.controller.mvc.MenuController;
import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.ExecutiveAnalyticsDto;
import com.utecoffe.dto.response.InventoryOptimizationDto;
import com.utecoffe.dto.response.KdsPriorityOrderDto;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.ReservationStatus;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.AnalyticsServiceImpl;
import com.utecoffe.service.impl.InventoryServiceImpl;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FullstackHardeningAuditTest {

    @Mock private OrderService orderService;
    @Mock private AuthService authService;
    @Mock private TableReservationService reservationService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderNotificationService notificationService;

    @Mock private StoreInventoryRepository storeInventoryRepository;
    @Mock private InventoryLogRepository inventoryLogRepository;
    @Mock private RecipeRepository recipeRepository;
    @Mock private OrderItemRepository orderItemRepository;

    @Mock private OrderRepository orderRepository;
    @Mock private StoreRepository storeRepository;

    @Mock private ProductRepository productRepository;
    @Mock private ProductSizeRepository productSizeRepository;
    @Mock private ToppingRepository toppingRepository;

    @InjectMocks private OrderRestController orderRestController;
    @InjectMocks private ReservationRestController reservationRestController;
    @InjectMocks private InventoryServiceImpl inventoryService;
    @InjectMocks private AnalyticsServiceImpl analyticsService;

    @AfterEach
    void cleanupAuthContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testGetOrderByCodeReturnsDetachedMaskedCopyWithoutMutatingEntity() {
        User owner = User.builder().id(10L).email("member@utecoffe.vn").build();
        Order managedOrder = Order.builder()
                .id(77L)
                .orderCode("UTE-261225-0077")
                .user(owner)
                .status(OrderStatus.PREPARING)
                .recipientName("Nguyen Van Real")
                .recipientPhone("0909123456")
                .deliveryAddress("123 Vo Van Ngan, Thu Duc")
                .finalAmount(BigDecimal.valueOf(85000))
                .build();
        when(orderService.getOrderByCode("UTE-261225-0077")).thenReturn(managedOrder);

        ResponseEntity<ApiResponse<Order>> resp = orderRestController.getOrderByCode("UTE-261225-0077", null);
        assertEquals(200, resp.getStatusCode().value());
        Order returned = resp.getBody().getData();
        assertNotSame(managedOrder, returned);
        assertEquals("Thành viên UTECoffe", returned.getRecipientName());
        assertEquals("******3456", returned.getRecipientPhone());
        assertNull(returned.getUser());
        // Original managed JPA entity must remain untouched so Hibernate Open-in-View never flushes masked values
        assertEquals("Nguyen Van Real", managedOrder.getRecipientName());
        assertEquals("0909123456", managedOrder.getRecipientPhone());
        assertEquals("123 Vo Van Ngan, Thu Duc", managedOrder.getDeliveryAddress());
        assertNotNull(managedOrder.getUser());
    }

    @Test
    void testGetStoreReservationsReturnsDetachedMaskedCopiesWithoutMutatingEntities() {
        User owner = User.builder().id(5L).email("vip@utecoffe.vn").build();
        TableReservation managedRes = TableReservation.builder()
                .id(19L)
                .user(owner)
                .status(ReservationStatus.CONFIRMED)
                .note("Private anniversary phone 0901112222")
                .guestCount(4)
                .build();
        when(reservationService.getStoreReservations(1L)).thenReturn(List.of(managedRes));

        UserDetails otherCustomer = org.springframework.security.core.userdetails.User
                .withUsername("other@utecoffe.vn").password("x").authorities("ROLE_CUSTOMER").build();

        ResponseEntity<ApiResponse<List<TableReservation>>> resp =
                reservationRestController.getStoreReservations(1L, otherCustomer);
        assertEquals(200, resp.getStatusCode().value());
        TableReservation masked = resp.getBody().getData().get(0);
        assertNotSame(managedRes, masked);
        assertNull(masked.getNote());
        assertNull(masked.getUser());
        assertEquals("Private anniversary phone 0901112222", managedRes.getNote());
        assertEquals(owner, managedRes.getUser());
    }

    @Test
    void testVerifyVietQrHandlesMissingOrderAndEnforcesOwnerCheckForAuthenticatedCallers() {
        PaymentRestController paymentController = new PaymentRestController();
        ReflectionTestUtils.setField(paymentController, "orderService", orderService);
        ReflectionTestUtils.setField(paymentController, "authService", authService);
        ReflectionTestUtils.setField(paymentController, "paymentRepository", paymentRepository);
        ReflectionTestUtils.setField(paymentController, "notificationService", notificationService);

        when(orderService.getOrderByCode("MISSING")).thenReturn(null);
        var missingResp = paymentController.verifyVietQr("MISSING");
        assertEquals(404, missingResp.getStatusCode().value());

        User owner = User.builder().id(10L).email("owner@utecoffe.vn").build();
        User attacker = User.builder().id(99L).email("attacker@utecoffe.vn").build();
        Order memberOrder = Order.builder().id(55L).orderCode("ORD-MEMBER").user(owner).status(OrderStatus.PENDING).build();
        when(orderService.getOrderByCode("ORD-MEMBER")).thenReturn(memberOrder);
        when(authService.getByEmail("attacker@utecoffe.vn")).thenReturn(attacker);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "attacker@utecoffe.vn",
                        "pw",
                        List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));

        var forbiddenResp = paymentController.verifyVietQr("ORD-MEMBER");
        assertEquals(403, forbiddenResp.getStatusCode().value());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void testInventoryBatchLoadsRecipesInSingleQueryInsteadOfNPlusOne() {
        Store store = Store.builder().id(1L).name("Flagship").build();
        Order order = Order.builder().id(123L).store(store).build();
        Product p1 = Product.builder().id(1L).name("Espresso").build();
        Product p2 = Product.builder().id(2L).name("Matcha").build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica").build();

        OrderItem oi1 = OrderItem.builder().product(p1).quantity(2).build();
        OrderItem oi2 = OrderItem.builder().product(p2).quantity(1).build();

        when(orderItemRepository.findByOrderId(123L)).thenReturn(List.of(oi1, oi2));
        when(recipeRepository.findByProductIdIn(List.of(1L, 2L))).thenReturn(List.of(
                Recipe.builder().product(p1).ingredient(bean).quantityRequired(BigDecimal.valueOf(18)).build(),
                Recipe.builder().product(p2).ingredient(bean).quantityRequired(BigDecimal.valueOf(5)).build()
        ));
        when(storeInventoryRepository.findByStoreIdAndIngredientId(1L, 10L))
                .thenReturn(Optional.of(StoreInventory.builder().currentStock(BigDecimal.valueOf(50)).build()));

        assertTrue(inventoryService.verifyStockForOrder(order));
        verify(recipeRepository, times(1)).findByProductIdIn(List.of(1L, 2L));
        verify(recipeRepository, never()).findByProductId(anyLong());
    }

    @Test
    void testCartControllerBatchLoadsToppingsInSingleQuery() {
        CartController cartController = new CartController();
        ReflectionTestUtils.setField(cartController, "productRepository", productRepository);
        ReflectionTestUtils.setField(cartController, "productSizeRepository", productSizeRepository);
        ReflectionTestUtils.setField(cartController, "toppingRepository", toppingRepository);
        ReflectionTestUtils.setField(cartController, "couponRepository", mock(CouponRepository.class));
        ReflectionTestUtils.setField(cartController, "orderRepository", orderRepository);
        ReflectionTestUtils.setField(cartController, "couponOptimizationService", mock(CouponOptimizationService.class));
        ReflectionTestUtils.setField(cartController, "marketBasketAnalysisService", mock(MarketBasketAnalysisService.class));

        Product drink = Product.builder().id(1L).name("Oolong Macchiato").basePrice(BigDecimal.valueOf(50000)).isAvailable(true).build();
        Topping t1 = Topping.builder().id(11L).name("Trân châu trắng").price(BigDecimal.valueOf(8000)).isAvailable(true).build();
        Topping t2 = Topping.builder().id(12L).name("Kem cheese").price(BigDecimal.valueOf(12000)).isAvailable(true).build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(drink));
        when(productSizeRepository.findByProductId(1L)).thenReturn(List.of(
                ProductSize.builder().id(2L).sizeName("M").extraPrice(BigDecimal.valueOf(5000)).build()
        ));
        when(toppingRepository.findAllById(anyCollection())).thenReturn(List.of(t1, t2));

        MockHttpSession session = new MockHttpSession();
        var resp = cartController.addToCart(1L, "M", 100, 100, 2, List.of(11L, 12L), null, session);

        assertEquals(200, resp.getStatusCode().value());
        assertEquals(BigDecimal.valueOf(150000), resp.getBody().get("totalAmount")); // (50k + 5k + 8k + 12k) * 2
        verify(toppingRepository, times(1)).findAllById(anyCollection());
        verify(toppingRepository, never()).findById(anyLong());
    }

    @Test
    void testAnalyticsSinglePassStoreAggregationMatchesExpectedRevenue() {
        Store s1 = Store.builder().id(1L).name("S1").build();
        Store s2 = Store.builder().id(2L).name("S2").build();
        Order o1 = Order.builder().id(1L).store(s1).status(OrderStatus.COMPLETED).orderType(OrderType.DINE_IN)
                .finalAmount(BigDecimal.valueOf(120000)).createdAt(LocalDateTime.now()).build();
        Order o2 = Order.builder().id(2L).store(s2).status(OrderStatus.COMPLETED).orderType(OrderType.DELIVERY)
                .finalAmount(BigDecimal.valueOf(80000)).createdAt(LocalDateTime.now()).build();

        when(storeRepository.findAll()).thenReturn(List.of(s1, s2));
        when(orderRepository.findAll()).thenReturn(List.of(o1, o2));

        ExecutiveAnalyticsDto dto = analyticsService.getExecutiveAnalytics();
        assertEquals(BigDecimal.valueOf(200000), dto.getTotalRevenue());
        assertEquals(2, dto.getStorePerformances().size());
        assertEquals(60.0, dto.getStorePerformances().get(0).getRevenueSharePercentage());
        assertEquals(40.0, dto.getStorePerformances().get(1).getRevenueSharePercentage());
    }

    @Test
    void testMvcWebSyncEndpointsForReviewsKdsAndInventoryOptimization() {
        MenuController menuController = new MenuController();
        ReviewService reviewService = mock(ReviewService.class);
        ReflectionTestUtils.setField(menuController, "reviewService", reviewService);
        ReflectionTestUtils.setField(menuController, "authService", authService);

        ReviewRequest req = new ReviewRequest();
        req.setProductId(1L);
        req.setRating(5);
        req.setComment("Rất thơm vị cam!");

        var unauth = menuController.submitWebReview(req, null);
        assertEquals(401, unauth.getStatusCode().value());

        BaristaController baristaController = new BaristaController();
        KdsDispatchService kdsDispatchService = mock(KdsDispatchService.class);
        ReflectionTestUtils.setField(baristaController, "kdsDispatchService", kdsDispatchService);
        when(kdsDispatchService.getOptimizedQueue(1L)).thenReturn(List.of(
                KdsPriorityOrderDto.builder().orderId(99L).priorityScore(42.5).build()
        ));
        var kdsResp = baristaController.getKdsQueueOptimization(1L);
        assertEquals(200, kdsResp.getStatusCode().value());
        assertEquals(1, kdsResp.getBody().getData().size());

        AdminDashboardController adminController = new AdminDashboardController();
        InventoryOptimizationService invOptSvc = mock(InventoryOptimizationService.class);
        ReflectionTestUtils.setField(adminController, "inventoryOptimizationService", invOptSvc);
        when(invOptSvc.analyzeStoreInventory(null)).thenReturn(List.of(
                InventoryOptimizationDto.builder().ingredientName("Arabica").sku("BEAN-01").build()
        ));
        var invResp = adminController.getAdminInventoryOptimization(null);
        assertEquals(200, invResp.getStatusCode().value());
        assertEquals(1, invResp.getBody().getData().size());
    }

    @Test
    void testReviewSerializationRedactsUserPiiFields() throws Exception {
        User reviewer = User.builder()
                .id(44L)
                .fullName("Minh Tran")
                .email("secret.email@utecoffe.vn")
                .phoneNumber("0909888777")
                .passwordHash("bcrypt_hash_never_serialize")
                .status(true)
                .build();
        Review review = Review.builder()
                .id(88L)
                .user(reviewer)
                .rating(5)
                .comment("Cà phê rất cân bằng vị cam chanh")
                .isApproved(true)
                .build();

        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(review);
        assertTrue(json.contains("Minh Tran"));
        assertFalse(json.contains("secret.email@utecoffe.vn"), "Public review JSON must never expose reviewer email");
        assertFalse(json.contains("0909888777"), "Public review JSON must never expose reviewer phone");
        assertFalse(json.contains("bcrypt_hash"), "Public review JSON must never expose passwordHash");
    }

    @Test
    void testJwtTokenProviderHandlesShortSecretSafelyAndUtecoffeApplicationEnablesAsync() {
        assertTrue(UtecoffeApplication.class.isAnnotationPresent(org.springframework.scheduling.annotation.EnableAsync.class),
                "Application must enable @EnableAsync so @Async EmailService does not block DB transactions");

        com.utecoffe.security.JwtTokenProvider provider = new com.utecoffe.security.JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret", "short-env-secret");
        ReflectionTestUtils.setField(provider, "jwtExpirationInMs", 60000L);

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("test@utecoffe.vn").password("x").authorities("ROLE_CUSTOMER").build();
        var auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        String token = provider.generateToken(auth);
        assertTrue(provider.validateToken(token));
        assertEquals("test@utecoffe.vn", provider.getUsernameFromJwt(token));
    }

    @Test
    void testExcelExportNeutralizesFormulaInjectionAndHandlesLargeBatchCleanly() throws Exception {
        var excelService = new com.utecoffe.service.impl.ExcelExportServiceImpl();
        List<Order> batch = new ArrayList<>();
        Store store = Store.builder().id(1L).name("=cmd|'/C calc'!A0 Flagship").build();
        for (int i = 0; i < 160; i++) {
            batch.add(Order.builder()
                    .id((long) (i + 1))
                    .orderCode("UTE-261225-" + String.format("%04d", i))
                    .recipientName("+SUM(1,2)")
                    .recipientPhone("0901234567")
                    .store(store)
                    .orderType(OrderType.DINE_IN)
                    .status(OrderStatus.COMPLETED)
                    .finalAmount(BigDecimal.valueOf(65000))
                    .createdAt(LocalDateTime.now())
                    .build());
        }
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        excelService.exportOrdersToExcel(batch, baos);
        assertTrue(baos.size() > 2000);
        assertEquals("'=cmd|'/C calc'!A0 Flagship", com.utecoffe.service.impl.ExcelExportServiceImpl.sanitizeExcelCell("=cmd|'/C calc'!A0 Flagship"));
    }

    @Test
    void testTtlCacheManagerExpiresAndEnforcesBoundsCleanly() throws Exception {
        var manager = new com.utecoffe.config.AsyncAndCacheConfig.TtlConcurrentMapCacheManager(50L, 16, "catalog_test");
        var cache = manager.getCache("catalog_test");
        assertNotNull(cache);
        cache.put("k1", "espresso");
        assertEquals("espresso", cache.get("k1", String.class));

        Thread.sleep(75L);
        assertNull(cache.get("k1"), "Cached entry should expire cleanly after TTL elapses");
    }

    @Test
    void testRequestCorrelationFilterSetsSanitizedRequestIdAndClearsMdc() throws Exception {
        var filter = new com.utecoffe.config.RequestCorrelationFilter();
        var req = new org.springframework.mock.web.MockHttpServletRequest("GET", "/api/products");
        req.addHeader("X-Request-Id", "req-123\r\n/../../evil");
        var res = new org.springframework.mock.web.MockHttpServletResponse();
        jakarta.servlet.FilterChain chain = mock(jakarta.servlet.FilterChain.class);

        filter.doFilter(req, res, chain);

        String respId = res.getHeader("X-Request-Id");
        assertNotNull(respId);
        assertFalse(respId.contains("\n") || respId.contains("/") || respId.contains("."));
        assertNull(org.slf4j.MDC.get("requestId"), "MDC must always be cleared after request finishes");

        assertEquals("/reservation?success=true",
                com.utecoffe.config.RequestCorrelationFilter.toRelativeInternalRedirect(
                        "https://utecoffe-platform.onrender.com/reservation?success=true", "localhost"));
        assertEquals("https://sandbox.vnpayment.vn/pay?id=1",
                com.utecoffe.config.RequestCorrelationFilter.toRelativeInternalRedirect(
                        "https://sandbox.vnpayment.vn/pay?id=1", "utecoffe-platform.onrender.com"));
    }

    @Test
    void testStartupConfigValidatorRejectsInvalidPortAndAcceptsValidConfig() {
        var env = new org.springframework.mock.env.MockEnvironment();
        var validator = new com.utecoffe.config.StartupConfigValidator(env);
        ReflectionTestUtils.setField(validator, "serverPort", 99999);
        assertThrows(IllegalStateException.class, () -> validator.run(null));

        ReflectionTestUtils.setField(validator, "serverPort", 8080);
        ReflectionTestUtils.setField(validator, "jwtSecret", "dev-secret");
        assertDoesNotThrow(() -> validator.run(null));
    }

    @Test
    void testCloudinaryRetriesTransientIoFailureWithTimeoutAndFailsFastOnValidation() throws Exception {
        var cloudinary = mock(com.cloudinary.Cloudinary.class);
        var uploader = mock(com.cloudinary.Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);

        var service = new com.utecoffe.service.impl.CloudinaryServiceImpl();
        ReflectionTestUtils.setField(service, "cloudinary", cloudinary);

        // Minimal valid PNG magic-byte header
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 1};
        var pngFile = new org.springframework.mock.web.MockMultipartFile("file", "latte.png", "image/png", pngBytes);

        when(uploader.upload(any(byte[].class), anyMap()))
                .thenThrow(new java.io.IOException("Transient timeout"))
                .thenReturn(Map.of("secure_url", "https://res.cloudinary.com/utecoffe/image/upload/latte.png"));

        String url = service.uploadFile(pngFile, "products");
        assertEquals("https://res.cloudinary.com/utecoffe/image/upload/latte.png", url);
        verify(uploader, times(2)).upload(any(byte[].class), argThat(opts -> Integer.valueOf(15000).equals(opts.get("timeout"))));
    }

    @Test
    void testBaristaKdsDefaultsToAllStoresAndBlocksCrossBranchAction() {
        var controller = new BaristaController();
        var orderSvc = mock(OrderService.class);
        var storeSvc = mock(StoreService.class);
        ReflectionTestUtils.setField(controller, "orderService", orderSvc);
        ReflectionTestUtils.setField(controller, "storeService", storeSvc);

        Store s1 = Store.builder().id(1L).name("UTECoffe Thủ Đức").isActive(true).build();
        Store s2 = Store.builder().id(2L).name("UTECoffe Quận 1").isActive(true).build();
        Order o1 = Order.builder().id(11L).orderCode("UTE-1").store(s1).status(OrderStatus.PENDING).orderType(OrderType.DINE_IN).build();
        Order o2 = Order.builder().id(12L).orderCode("UTE-2").store(s2).status(OrderStatus.PREPARING).orderType(OrderType.TAKE_AWAY).build();

        when(storeSvc.getAllActiveStores()).thenReturn(List.of(s1, s2));
        when(orderSvc.getKdsOrdersForAllStores()).thenReturn(List.of(o1, o2));

        var allModel = new org.springframework.ui.ExtendedModelMap();
        String viewAll = controller.kdsScreen(null, allModel);
        assertEquals("barista/kds", viewAll);
        assertEquals(Boolean.TRUE, allModel.getAttribute("isAllStoresMode"));
        assertNull(allModel.getAttribute("store"));
        assertEquals(2, ((List<?>) allModel.getAttribute("activeOrders")).size());

        when(storeSvc.getStoreById(2L)).thenReturn(s2);
        when(orderSvc.getKdsOrdersForStore(2L)).thenReturn(List.of(o2));
        var storeModel = new org.springframework.ui.ExtendedModelMap();
        controller.kdsScreen(2L, storeModel);
        assertEquals(Boolean.FALSE, storeModel.getAttribute("isAllStoresMode"));
        assertEquals(s2, storeModel.getAttribute("store"));

        // Attempting to update order from Store 1 while KDS is scoped to Store 2 must fail with 409
        when(orderSvc.getOrderById(11L)).thenReturn(o1);
        var mismatchResp = controller.updateStatus(11L, OrderStatus.PREPARING, 2L, null);
        assertEquals(409, mismatchResp.getStatusCode().value());
        verify(orderSvc, never()).updateOrderStatus(eq(11L), any(), any());
    }

    @Test
    void testAdminCreateStoreInitializesTablesInventoryAndPosOrderSync() {
        var controller = new AdminDashboardController();
        var storeRepo = mock(StoreRepository.class);
        var tableRepo = mock(StoreTableRepository.class);
        var ingredientRepo = mock(IngredientRepository.class);
        var invRepo = mock(StoreInventoryRepository.class);
        var userRepo = mock(UserRepository.class);
        var orderSvc = mock(OrderService.class);

        ReflectionTestUtils.setField(controller, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(controller, "storeTableRepository", tableRepo);
        ReflectionTestUtils.setField(controller, "ingredientRepository", ingredientRepo);
        ReflectionTestUtils.setField(controller, "storeInventoryRepository", invRepo);
        ReflectionTestUtils.setField(controller, "userRepository", userRepo);
        ReflectionTestUtils.setField(controller, "orderService", orderSvc);

        Ingredient arabica = Ingredient.builder().id(1L).name("Cà phê Arabica").minThreshold(BigDecimal.valueOf(5000)).build();
        when(ingredientRepo.findAll()).thenReturn(List.of(arabica));
        when(storeRepo.save(any(Store.class))).thenAnswer(inv -> {
            Store st = inv.getArgument(0);
            st.setId(4L);
            return st;
        });

        String view = controller.createStore("UTECoffe Quận 7", "105 Nguyễn Thị Thập, Q.7", "02837778888", "07:00", "22:30", 10.74, 106.71);
        assertEquals("redirect:/admin/stores?success=create", view);
        verify(tableRepo, times(4)).save(any(StoreTable.class));
        verify(invRepo, times(1)).save(any(StoreInventory.class));

        // Recording an in-store POS order links matched customer and completes through unified OrderService
        User member = User.builder().id(22L).email("member@utecoffe.vn").fullName("Tran Van B").phoneNumber("0909888777").build();
        when(userRepo.findByEmailOrPhoneNumber("member@utecoffe.vn", "member@utecoffe.vn")).thenReturn(Optional.of(member));
        Order created = Order.builder().id(501L).orderCode("UTE-POS-501").user(member).status(OrderStatus.PENDING).build();
        when(orderSvc.createOrder(any(), eq(22L))).thenReturn(created);
        when(orderSvc.updateOrderStatus(eq(501L), any(), any())).thenReturn(created);

        String posView = controller.createInStoreOrder(4L, 1L, 2, OrderType.DINE_IN, "member@utecoffe.vn", null, null, null,
                new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap());
        assertEquals("redirect:/admin/orders?success=pos_created", posView);
        verify(orderSvc).updateOrderStatus(eq(501L), eq(OrderStatus.PREPARING), anyString());
        verify(orderSvc).updateOrderStatus(eq(501L), eq(OrderStatus.COMPLETED), anyString());
    }
}

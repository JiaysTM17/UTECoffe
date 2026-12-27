package com.utecoffe;

import com.utecoffe.controller.mvc.AdminDashboardController;
import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.controller.mvc.CustomErrorController;
import com.utecoffe.controller.mvc.MenuController;
import com.utecoffe.controller.mvc.ProfileMvcController;
import com.utecoffe.controller.mvc.StoreMvcController;
import com.utecoffe.dto.cart.CartViewDto;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.entity.*;
import com.utecoffe.enums.DiscountType;
import com.utecoffe.enums.InventoryTransactionType;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.PaymentMethod;
import com.utecoffe.enums.ReservationStatus;
import com.utecoffe.repository.*;
import com.utecoffe.service.*;
import com.utecoffe.service.impl.OrderServiceImpl;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QaPassRegressionTest {

    @Test
    @DisplayName("Size M + Oat Milk preserves canonical ProductSize ID and surcharge across Cart -> PlaceOrder")
    void testSizeAndMilkSurchargePreservedOnCheckout() {
        CartController controller = new CartController();
        ProductRepository productRepo = mock(ProductRepository.class);
        ProductSizeRepository sizeRepo = mock(ProductSizeRepository.class);
        ToppingRepository toppingRepo = mock(ToppingRepository.class);
        OrderService orderService = mock(OrderService.class);
        StoreService storeService = mock(StoreService.class);
        OrderNotificationService notifier = mock(OrderNotificationService.class);
        CouponRepository couponRepo = mock(CouponRepository.class);
        UserCouponRepository userCouponRepo = mock(UserCouponRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);

        ReflectionTestUtils.setField(controller, "productRepository", productRepo);
        ReflectionTestUtils.setField(controller, "productSizeRepository", sizeRepo);
        ReflectionTestUtils.setField(controller, "toppingRepository", toppingRepo);
        ReflectionTestUtils.setField(controller, "orderService", orderService);
        ReflectionTestUtils.setField(controller, "storeService", storeService);
        ReflectionTestUtils.setField(controller, "notificationService", notifier);
        ReflectionTestUtils.setField(controller, "couponRepository", couponRepo);
        ReflectionTestUtils.setField(controller, "userCouponRepository", userCouponRepo);
        ReflectionTestUtils.setField(controller, "orderRepository", orderRepo);

        Category coffeeCat = Category.builder().id(1L).name("Ca Phe").slug("ca-phe-dac-san").isActive(true).build();
        Product caPheMuoi = Product.builder()
                .id(3L)
                .name("Ca Phe Muoi Hoang Gia")
                .slug("ca-phe-muoi-hoang-gia")
                .category(coffeeCat)
                .basePrice(BigDecimal.valueOf(52000))
                .isAvailable(true)
                .build();
        ProductSize legacyReg = ProductSize.builder().id(101L).product(caPheMuoi).sizeName("Regular (M)").extraPrice(BigDecimal.ZERO).build();
        ProductSize sizeM = ProductSize.builder().id(102L).product(caPheMuoi).sizeName("M").extraPrice(BigDecimal.valueOf(10000)).build();
        Topping oatMilk = Topping.builder().id(55L).name("Sữa Yến Mạch Oatly").price(BigDecimal.valueOf(12000)).isAvailable(true).build();

        when(productRepo.findById(3L)).thenReturn(Optional.of(caPheMuoi));
        when(sizeRepo.findByProductId(3L)).thenReturn(List.of(legacyReg, sizeM));
        when(toppingRepo.findFirstByNameIgnoreCase("Sữa Yến Mạch Oatly")).thenReturn(Optional.of(oatMilk));
        when(toppingRepo.findAllById(any())).thenReturn(List.of(oatMilk));
        when(orderService.createOrder(any(), any())).thenAnswer(inv -> {
            OrderCreateRequest req = inv.getArgument(0);
            assertEquals(1, req.getItems().size());
            assertEquals(102L, req.getItems().get(0).getProductSizeId());
            assertEquals(List.of(55L), req.getItems().get(0).getToppingIds());
            return Order.builder().id(99L).orderCode("ORD-TEST-102").finalAmount(BigDecimal.valueOf(148000)).build();
        });

        MockHttpSession session = new MockHttpSession();
        var addResp = controller.addToCart(3L, "M", "100", "100", 2, null, "oat", null, null, null, session);
        assertEquals(200, addResp.getStatusCode().value());
        Map<String, Object> body = addResp.getBody();
        assertNotNull(body);
        assertEquals(true, body.get("success"));
        assertEquals(0, BigDecimal.valueOf(148000).compareTo((BigDecimal) body.get("totalAmount")));

        String redirect = controller.placeOrder(1L, OrderType.TAKE_AWAY, PaymentMethod.COD,
                "Test User", null, "0901234567", null, null, null, null,
                null, new MockHttpServletRequest(), session);
        assertEquals("redirect:/orders/tracking/ORD-TEST-102?payment=cod", redirect);
        verify(orderService, times(1)).createOrder(any(), any());
    }

    @Test
    @DisplayName("FREESHIP waives delivery fee without subtracting discount from drink subtotal")
    void testFreeshipDoesNotDiscountDrinks() {
        OrderServiceImpl orderService = new OrderServiceImpl();
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        ProductRepository productRepo = mock(ProductRepository.class);
        ProductSizeRepository sizeRepo = mock(ProductSizeRepository.class);
        ToppingRepository toppingRepo = mock(ToppingRepository.class);
        CouponRepository couponRepo = mock(CouponRepository.class);
        UserCouponRepository userCouponRepo = mock(UserCouponRepository.class);
        OrderTrackingRepository trackingRepo = mock(OrderTrackingRepository.class);
        PaymentRepository paymentRepo = mock(PaymentRepository.class);

        ReflectionTestUtils.setField(orderService, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderService, "orderItemRepository", itemRepo);
        ReflectionTestUtils.setField(orderService, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(orderService, "productRepository", productRepo);
        ReflectionTestUtils.setField(orderService, "productSizeRepository", sizeRepo);
        ReflectionTestUtils.setField(orderService, "toppingRepository", toppingRepo);
        ReflectionTestUtils.setField(orderService, "couponRepository", couponRepo);
        ReflectionTestUtils.setField(orderService, "userCouponRepository", userCouponRepo);
        ReflectionTestUtils.setField(orderService, "orderTrackingRepository", trackingRepo);
        ReflectionTestUtils.setField(orderService, "paymentRepository", paymentRepo);

        Store store = Store.builder().id(1L).name("UTECoffe Thu Duc").isActive(true).build();
        Product p = Product.builder().id(1L).name("Latte").basePrice(BigDecimal.valueOf(60000)).isAvailable(true).build();
        Coupon freeship = Coupon.builder()
                .id(2L)
                .code("FREESHIP")
                .discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(30000))
                .minOrderValue(BigDecimal.valueOf(100000))
                .usageLimit(5000)
                .usedCount(0)
                .isActive(true)
                .build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(orderRepo.findAllById(any())).thenReturn(List.of());
        when(orderRepo.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(500L);
            return o;
        });
        when(productRepo.findAllById(any())).thenReturn(List.of(p));
        when(itemRepo.save(any(OrderItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(couponRepo.findWithLockByCodeAndIsActiveTrue("FREESHIP")).thenReturn(Optional.of(freeship));
        when(couponRepo.save(any(Coupon.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderCreateRequest.OrderItemRequest itemReq = new OrderCreateRequest.OrderItemRequest();
        itemReq.setProductId(1L);
        itemReq.setQuantity(2); // 120,000 VND (< 150k, normally 15k delivery fee)

        OrderCreateRequest req = new OrderCreateRequest();
        req.setStoreId(1L);
        req.setOrderType(OrderType.DELIVERY);
        req.setPaymentMethod(PaymentMethod.COD);
        req.setRecipientName("Khach Test");
        req.setRecipientPhone("0901234567");
        req.setDeliveryAddress("01 Vo Van Ngan");
        req.setCouponCode("FREESHIP");
        req.setItems(List.of(itemReq));

        Order saved = orderService.createOrder(req, null);
        assertEquals(0, BigDecimal.valueOf(120000).compareTo(saved.getSubtotal()));
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getShippingFee()));
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getDiscountAmount()));
        assertEquals(0, BigDecimal.valueOf(120000).compareTo(saved.getFinalAmount()));
    }

    @Test
    @DisplayName("Reservation redirect passes resId+code so page reload restores real reservation from DB")
    void testReservationReloadByIdAndCode() {
        StoreMvcController controller = new StoreMvcController();
        StoreService storeService = mock(StoreService.class);
        TableReservationService resService = mock(TableReservationService.class);
        ReflectionTestUtils.setField(controller, "storeService", storeService);
        ReflectionTestUtils.setField(controller, "reservationService", resService);

        Store st = Store.builder().id(1L).name("UTECoffe Flagship Thu Duc").isActive(true).build();
        StoreTable tb = StoreTable.builder().id(5L).tableNumber("VIP-03").build();
        TableReservation res = TableReservation.builder()
                .id(77L)
                .store(st)
                .storeTable(tb)
                .reservationTime(LocalDateTime.of(2026, 12, 30, 19, 30))
                .guestCount(4)
                .note("Khách: Nguyen An | SĐT: 0901234567 | Khu vực: VIP")
                .status(ReservationStatus.CONFIRMED)
                .createdAt(LocalDateTime.of(2026, 12, 26, 10, 0))
                .build();

        when(storeService.getAllActiveStores()).thenReturn(List.of(st));
        when(resService.getReservationById(77L)).thenReturn(res);
        when(resService.createReservationWithZone(any(), any(), any())).thenReturn(res);

        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();
        String postView = controller.handleReservation(1L, "2026-12-30", "19:30", 4, null, null, null,
                "Nguyen An", "0901234567", "VIP", null, redirectAttrs);
        assertEquals("redirect:/reservation?resId=77&code=" + res.getReservationCode(), postView);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.reservation(77L, res.getReservationCode(), model);
        assertEquals("customer/reservation", view);
        assertSame(res, model.getAttribute("confirmedReservation"));
        assertEquals("VIP-03", model.getAttribute("tableNumber"));
        assertEquals("UTECoffe Flagship Thu Duc", model.getAttribute("storeName"));
        assertEquals("Nguyen An", model.getAttribute("customerName"));
    }

    @Test
    @DisplayName("Access denied view returns 403 status cleanly without admin/barista chrome")
    void testAccessDeniedControllerReturns403() {
        CustomErrorController controller = new CustomErrorController();
        MockHttpServletResponse resp = new MockHttpServletResponse();
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.accessDenied(resp, model);
        assertEquals("error/403", view);
        assertEquals(403, resp.getStatus());
        assertEquals(403, model.getAttribute("errorCode"));
    }

    @Test
    @DisplayName("Customer MVC order cancellation verifies auth, ownership, and updates status")
    void testCustomerCancelOrderMvc() {
        CartController controller = new CartController();
        OrderService orderService = mock(OrderService.class);
        AuthService authService = mock(AuthService.class);
        OrderNotificationService notifier = mock(OrderNotificationService.class);
        ReflectionTestUtils.setField(controller, "orderService", orderService);
        ReflectionTestUtils.setField(controller, "authService", authService);
        ReflectionTestUtils.setField(controller, "notificationService", notifier);

        var unauth = controller.cancelOrderFromTracking("ORD-123", "Changed mind", null);
        assertEquals(401, unauth.getStatusCode().value());

        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername("minh@utecoffe.vn").password("x").roles("CUSTOMER").build();
        User u = User.builder().id(88L).email("minh@utecoffe.vn").build();
        Order pending = Order.builder().id(300L).orderCode("ORD-123").status(OrderStatus.PENDING).build();
        Order cancelled = Order.builder().id(300L).orderCode("ORD-123").status(OrderStatus.CANCELLED).build();

        when(authService.getByEmail("minh@utecoffe.vn")).thenReturn(u);
        when(orderService.getOrderByCode("ORD-123")).thenReturn(pending);
        when(orderService.cancelOrder(300L, 88L, "Dat nham mon")).thenReturn(cancelled);

        var okResp = controller.cancelOrderFromTracking("ORD-123", "Dat nham mon", principal);
        assertEquals(200, okResp.getStatusCode().value());
        assertEquals(true, okResp.getBody().get("success"));
        assertEquals("CANCELLED", okResp.getBody().get("status"));
    }

    @Test
    @DisplayName("Admin review reply persists adminReply and Profile GET /profile/update redirects safely")
    void testAdminReviewReplyAndProfileGetRedirect() {
        AdminDashboardController admin = new AdminDashboardController();
        ReviewRepository reviewRepo = mock(ReviewRepository.class);
        ReflectionTestUtils.setField(admin, "reviewRepository", reviewRepo);

        Review rev = Review.builder().id(11L).rating(5).comment("Tuyet voi").build();
        when(reviewRepo.findById(11L)).thenReturn(Optional.of(rev));
        when(reviewRepo.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        var replyResp = admin.replyReview(11L, "Cam on quy khach!");
        assertEquals(200, replyResp.getStatusCode().value());
        assertEquals("Cam on quy khach!", rev.getAdminReply());
        assertNotNull(rev.getRepliedAt());

        ProfileMvcController profile = new ProfileMvcController();
        assertEquals("redirect:/profile", profile.redirectProfileUpdate());
    }

    @Test
    @DisplayName("Order tracking and KDS hydrate item toppings and Menu returns 404 for unknown slug")
    void testOrderToppingsHydratedAndStrictMenu404() {
        OrderServiceImpl orderService = new OrderServiceImpl();
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        OrderItemToppingRepository oitRepo = mock(OrderItemToppingRepository.class);
        PaymentRepository paymentRepo = mock(PaymentRepository.class);

        ReflectionTestUtils.setField(orderService, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderService, "orderItemRepository", itemRepo);
        ReflectionTestUtils.setField(orderService, "orderItemToppingRepository", oitRepo);
        ReflectionTestUtils.setField(orderService, "paymentRepository", paymentRepo);

        Order ord = Order.builder().id(10L).orderCode("UTE-HYD-10").status(OrderStatus.PENDING).build();
        OrderItem oi = OrderItem.builder().id(20L).order(ord).quantity(1).build();
        Topping oat = Topping.builder().id(30L).name("Sữa Yến Mạch Oatly").price(BigDecimal.valueOf(12000)).build();
        OrderItemTopping oit = OrderItemTopping.builder().id(40L).orderItem(oi).topping(oat).quantity(1).build();

        when(orderRepo.findByOrderCode("UTE-HYD-10")).thenReturn(Optional.of(ord));
        when(itemRepo.findByOrderId(10L)).thenReturn(List.of(oi));
        when(oitRepo.findByOrderItemIdInWithTopping(List.of(20L))).thenReturn(List.of(oit));
        when(paymentRepo.findByOrderId(10L)).thenReturn(Optional.empty());

        Order fetched = orderService.getOrderByCode("UTE-HYD-10");
        assertNotNull(fetched.getItems());
        assertEquals(1, fetched.getItems().size());
        assertEquals(1, fetched.getItems().get(0).getToppings().size());
        assertEquals("Sữa Yến Mạch Oatly", fetched.getItems().get(0).getToppings().get(0).getTopping().getName());

        MenuController menuCtrl = new MenuController();
        ProductService prodSvc = mock(ProductService.class);
        ReflectionTestUtils.setField(menuCtrl, "productService", prodSvc);
        when(prodSvc.findBySlugStrict("non-existent-slug-999")).thenReturn(null);

        MockHttpServletResponse resp = new MockHttpServletResponse();
        ExtendedModelMap model = new ExtendedModelMap();
        String view = menuCtrl.productDetail("non-existent-slug-999", resp, model);
        assertEquals("error/404", view);
        assertEquals(404, resp.getStatus());

        Category catCoffee = Category.builder().id(1L).name("Ca Phe").slug("ca-phe-dac-san").isActive(true).build();
        when(prodSvc.getAllCategories()).thenReturn(List.of(catCoffee));
        when(prodSvc.getProductsByCategory(1L)).thenReturn(List.of(Product.builder().id(9L).name("Espresso").category(catCoffee).build()));
        ExtendedModelMap menuModel = new ExtendedModelMap();
        String menuView = menuCtrl.menu(null, "ca-phe-dac-san", menuModel);
        assertEquals("customer/menu", menuView);
        assertEquals(1L, menuModel.getAttribute("selectedCategoryId"));
    }

    @Test
    @DisplayName("Admin inventory loads StoreInventory and InventoryLog with formatted timestamps safely")
    void testAdminInventoryWithNonEmptyLogsAndFormattedCreatedAt() {
        AdminDashboardController admin = new AdminDashboardController();
        StoreInventoryRepository invRepo = mock(StoreInventoryRepository.class);
        InventoryLogRepository logRepo = mock(InventoryLogRepository.class);
        IngredientRepository ingRepo = mock(IngredientRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        RecipeRepository recipeRepo = mock(RecipeRepository.class);

        ReflectionTestUtils.setField(admin, "storeInventoryRepository", invRepo);
        ReflectionTestUtils.setField(admin, "inventoryLogRepository", logRepo);
        ReflectionTestUtils.setField(admin, "ingredientRepository", ingRepo);
        ReflectionTestUtils.setField(admin, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(admin, "recipeRepository", recipeRepo);

        Store st = Store.builder().id(1L).name("UTECoffe Flagship Thu Duc").build();
        Ingredient ing = Ingredient.builder().id(10L).name("Hat Arabica Cau Dat").unit("g").build();
        StoreInventory si = StoreInventory.builder()
                .id(100L).store(st).ingredient(ing)
                .currentStock(BigDecimal.valueOf(80000))
                .safetyStock(BigDecimal.valueOf(5000))
                .build();
        InventoryLog log = InventoryLog.builder()
                .id(501L).store(st).ingredient(ing)
                .transactionType(InventoryTransactionType.EXPORT_ORDER)
                .quantityChange(BigDecimal.valueOf(-30))
                .note("Xuat nguyen lieu don #ORD-1001")
                .createdAt(LocalDateTime.of(2026, 12, 27, 14, 30))
                .build();

        when(invRepo.findAllWithStoreAndIngredient()).thenReturn(List.of(si));
        when(logRepo.findRecentWithDetails(any())).thenReturn(List.of(log));
        when(ingRepo.findAll()).thenReturn(List.of(ing));
        when(storeRepo.findAll()).thenReturn(List.of(st));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = admin.inventory(model);
        assertEquals("admin/inventory", view);
        assertEquals(List.of(log), model.getAttribute("logs"));
        assertEquals("27/12/2026 14:30", log.getFormattedCreatedAt());
    }
}

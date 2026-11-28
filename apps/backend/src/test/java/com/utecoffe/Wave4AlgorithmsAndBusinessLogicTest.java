package com.utecoffe;

import com.utecoffe.controller.mvc.CartController;
import com.utecoffe.controller.mvc.ProfileMvcController;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.request.ReservationRequest;
import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.*;
import com.utecoffe.repository.*;
import com.utecoffe.security.CustomUserDetailsService;
import com.utecoffe.service.InventoryService;
import com.utecoffe.service.LoyaltyService;
import com.utecoffe.service.impl.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ConcurrentModel;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class Wave4AlgorithmsAndBusinessLogicTest {

    // =========================================================================
    // 1. WAGNER-WHITIN EXACT O(T^2) DP ROASTERY LOT-SIZING & KKT ALLOCATION
    // =========================================================================

    @Test
    @DisplayName("Wagner-Whitin DP satisfies Zero-Inventory Ordering theorem, beats naive daily setups, and KKT conserves mass")
    void testWagnerWhitinLotSizingAndKktAllocation() {
        double[] demands = {18.0, 20.0, 19.0, 22.0, 28.0, 34.0, 31.0};
        var ww = RoasteryBatchSchedulingServiceImpl.solveWagnerWhitin(demands, 680_000.0, 9_500.0, 90.0);

        assertTrue(ww.zioVerified(), "Wagner-Whitin solution must satisfy Zero-Inventory Ordering property");
        assertTrue(ww.totalOptimalCostVnd() < ww.naiveDailyCostVnd(),
                "Multi-day lot pooling must strictly reduce total setup + holding cost vs firing roaster daily");
        double totalProduced = Arrays.stream(ww.batchQuantitiesKg()).sum();
        double totalDemanded = Arrays.stream(demands).sum();
        assertEquals(totalDemanded, totalProduced, 1e-6, "Exact demand conservation across horizon");

        // KKT Water-Filling equalizes marginal cover across stores and conserves batch mass
        double[] stocks = {2.0, 12.0, 5.0};
        double[] burns = {8.0, 6.0, 7.0};
        double[] alloc = RoasteryBatchSchedulingServiceImpl.allocateByKktWaterFilling(stocks, burns, 35.0);
        assertEquals(35.0, Arrays.stream(alloc).sum(), 1e-3);
        assertTrue(alloc[0] > alloc[1], "Under-stocked high-burn store receives strictly larger KKT allocation");

        RoasteryBatchSchedulingServiceImpl svc = new RoasteryBatchSchedulingServiceImpl(
                mock(StoreRepository.class), mock(StoreInventoryRepository.class), mock(IngredientRepository.class));
        RoasteryLotSizingPlanDto plan = svc.optimizeRoasteryLotSizing(10, 85.0);
        assertEquals(10, plan.getSchedule().size());
        assertTrue(plan.isZeroInventoryOrderingVerified());
        assertTrue(plan.getTotalGreenBeanInputKg() > plan.getTotalRoastedDemandKg(), "Green input accounts for 15.5% roast shrinkage");
    }

    // =========================================================================
    // 2. GALLEGO-VAN RYZIN MARKDOWN DP & BAYESIAN PRICE ELASTICITY
    // =========================================================================

    @Test
    @DisplayName("Gallego-van Ryzin DP applies deeper markdown when perishable inventory is high and closing time is near")
    void testGallegoVanRyzinMarkdownMonotonicityAndElasticity() {
        // Scarce inventory (2 croissants left, 6 hours to close) -> full price (multiplier 1.0)
        var scarce = BayesianPriceElasticityServiceImpl.solveGallegoVanRyzinMarkdown(2, 6, 55_000, 16_000, 0.25, 2.2);
        // Surplus inventory (18 croissants left, 1 hour to close) -> deeper clearance markdown (< 1.0)
        var surplus = BayesianPriceElasticityServiceImpl.solveGallegoVanRyzinMarkdown(18, 1, 55_000, 16_000, 0.14, 2.2);

        assertTrue(surplus.optimalMultiplier() < scarce.optimalMultiplier(),
                "End-of-day surplus must trigger steeper optimal markdown than scarce early-day stock");

        StoreRepository storeRepo = mock(StoreRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        RecipeRepository recipeRepo = mock(RecipeRepository.class);
        OrderItemRepository oiRepo = mock(OrderItemRepository.class);

        Store store = Store.builder().id(1L).name("UTECoffe Thủ Đức").closingTime("22:00").isActive(true).build();
        Category pastryCat = Category.builder().id(2L).name("Bánh Ngọt").slug("banh-ngot-thu-cong").build();
        Product croissant = Product.builder().id(10L).name("Croissant Bơ Pháp").category(pastryCat)
                .basePrice(BigDecimal.valueOf(55_000)).isAvailable(true).build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(croissant));

        BayesianPriceElasticityServiceImpl svc = new BayesianPriceElasticityServiceImpl(prodRepo, recipeRepo, oiRepo, storeRepo);
        ElasticityMarkdownPlanDto lateEvening = svc.optimizeStoreMarkdownAndElasticity(1L, 21);
        assertEquals(1, lateEvening.getRemainingHoursToClose());
        assertEquals(1, lateEvening.getPolicies().size());
        assertTrue(lateEvening.getPolicies().get(0).getRecommendedDynamicPriceVnd()
                .compareTo(lateEvening.getPolicies().get(0).getBomUnitCostVnd()) > 0, "Markdown never violates BOM cost floor");
    }

    // =========================================================================
    // 3. BATEMAN CAFFEINE PHARMACOKINETICS & SLEEP-SAFE RECOMMENDER
    // =========================================================================

    @Test
    @DisplayName("Bateman oral absorption-elimination curve peaks then decays, protecting bedtime sleep threshold")
    void testBatemanPharmacokineticsAndSleepBudget() {
        double ke = Math.log(2.0) / 5.0;
        double m0 = CaffeinePharmacokineticsServiceImpl.computeBatemanActiveMassMg(150.0, 0.0, 2.77, ke);
        double mPeak = CaffeinePharmacokineticsServiceImpl.computeBatemanActiveMassMg(150.0, 1.0, 2.77, ke);
        double mLate = CaffeinePharmacokineticsServiceImpl.computeBatemanActiveMassMg(150.0, 10.0, 2.77, ke);

        assertEquals(0.0, m0, 1e-9);
        assertTrue(mPeak > 110.0 && mPeak < 150.0);
        assertTrue(mLate < mPeak * 0.35, "Hepatic CYP1A2 clearance eliminates >65% after 2 half-lives");

        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository oiRepo = mock(OrderItemRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);

        Product coldBrew = Product.builder().id(1L).name("Cold Brew Đặc Sản").basePrice(BigDecimal.valueOf(65000)).isAvailable(true).build();
        Product herbalTea = Product.builder().id(2L).name("Trà Thảo Mộc Hoa Cúc").basePrice(BigDecimal.valueOf(55000)).isAvailable(true).build();
        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(coldBrew, herbalTea));

        Order afternoonOrder = Order.builder().id(50L).status(OrderStatus.COMPLETED)
                .createdAt(LocalDate.now().atTime(17, 30)).build();
        when(orderRepo.findByUserIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(afternoonOrder));
        when(oiRepo.findByOrderId(50L)).thenReturn(List.of(
                OrderItem.builder().product(coldBrew).quantity(2).build() // ~370 mg late afternoon!
        ));

        CaffeinePharmacokineticsServiceImpl svc = new CaffeinePharmacokineticsServiceImpl(orderRepo, oiRepo, prodRepo);
        CaffeinePharmacokineticsDto report = svc.analyzeCaffeineProfileAndRecommend(7L, 20, 23, 5.0);

        assertEquals(0.0, report.getRemainingSleepSafeCaffeineBudgetMg(), 1e-6, "Late 370mg load exhausts bedtime caffeine budget");
        assertEquals("Trà Thảo Mộc Hoa Cúc", report.getRecommendedBeverages().get(0).getProductName());
    }

    // =========================================================================
    // 4. HUFF PROBABILISTIC RETAIL GRAVITY & WEISZFELD EXPANSION LOCATOR
    // =========================================================================

    @Test
    @DisplayName("Huff capture probabilities sum to 1.0, decay with distance, and Weiszfeld locates optimal expansion hub")
    void testHuffGravityAndWeiszfeldLocator() {
        double[] probs = SpatialHuffGravityServiceImpl.computeHuffCaptureProbabilities(
                10.80, 106.72,
                new double[]{10.801, 10.900},
                new double[]{106.721, 106.820},
                new double[]{5.0, 5.0},
                1.15, 1.75, 1.5
        );
        double sum = Arrays.stream(probs).sum();
        assertEquals(1.0, sum, 1e-9, "Huff probabilities + outside competitor share must sum to 1.0");
        assertTrue(probs[0] > probs[1], "Closer store of equal attractiveness captures strictly higher share");

        double[] median = SpatialHuffGravityServiceImpl.computeWeiszfeldMedian(
                new double[]{10.70, 10.80, 10.90},
                new double[]{106.60, 106.70, 106.80},
                new double[]{1.0, 10.0, 1.0}
        );
        assertEquals(10.80, median[0], 0.02);
        assertEquals(106.70, median[1], 0.02);

        SpatialHuffGravityServiceImpl svc = new SpatialHuffGravityServiceImpl(
                mock(StoreRepository.class), mock(StoreTableRepository.class), mock(OrderRepository.class));
        SpatialHuffCatchmentDto dto = svc.evaluateCatchmentAndOptimalExpansion(1.15, 1.75);
        assertNotNull(dto.getOptimalNextFlagshipSite());
        assertTrue(dto.getOptimalNextFlagshipSite().getNetIncrementalDailyCups() > 0);
    }

    // =========================================================================
    // 5. GRAPH FRAUD-RING COLLUSION DETECTOR (UNION-FIND + PERSONALIZED PAGERANK)
    // =========================================================================

    @Test
    @DisplayName("Graph fraud detector links burner accounts sharing phone/address and propagates PageRank risk")
    void testGraphFraudRingDetectionAndPageRankPropagation() {
        assertTrue(GraphFraudRingDetectionServiceImpl.computeAddressJaccardSimilarity(
                "Số 01 Võ Văn Ngân, Phường Linh Chiểu, Thủ Đức",
                "1 Vo Van Ngan, Linh Chieu, TP. Thu Duc") >= 0.72);

        OrderRepository orderRepo = mock(OrderRepository.class);
        AuditLogRepository auditRepo = mock(AuditLogRepository.class);

        User burner1 = User.builder().id(101L).email("burner1@mail.com").build();
        User burner2 = User.builder().id(102L).email("burner2@mail.com").build();
        User honest = User.builder().id(103L).email("honest@mail.com").build();

        Order o1 = Order.builder().id(1L).orderCode("ORD-1").user(burner1)
                .status(OrderStatus.CANCELLED).appliedCouponCode("UTE2026")
                .recipientPhone("0988777666").deliveryAddress("15 Võ Văn Ngân, Linh Chiểu, Thủ Đức").build();
        Order o2 = Order.builder().id(2L).orderCode("ORD-2").user(burner2)
                .status(OrderStatus.PENDING).appliedCouponCode("UTE2026")
                .recipientPhone("+84 988 777 666").deliveryAddress("15 Vo Van Ngan, Linh Chieu, Thu Duc").build();
        Order o3 = Order.builder().id(3L).orderCode("ORD-3").user(honest)
                .status(OrderStatus.COMPLETED)
                .recipientPhone("0911222333").deliveryAddress("200 Nguyễn Huệ, Quận 1").build();

        when(orderRepo.findAll()).thenReturn(List.of(o1, o2, o3));
        when(auditRepo.findAll()).thenReturn(List.of());

        GraphFraudRingDetectionServiceImpl svc = new GraphFraudRingDetectionServiceImpl(orderRepo, auditRepo);
        FraudRingGraphReportDto report = svc.detectCollusionFraudRings(100);

        assertTrue(report.isPageRankConverged());
        assertEquals(1, report.getSuspiciousCollusionRingsCount());
        assertEquals(2, report.getDetectedRings().get(0).getMemberCount());

        double burner2Risk = report.getTopRiskNodes().stream()
                .filter(n -> n.getNodeId().equals("USER-102"))
                .findFirst().orElseThrow().getPersonalizedPageRankScore();
        double honestRisk = report.getTopRiskNodes().stream()
                .filter(n -> n.getNodeId().equals("USER-103"))
                .findFirst().orElseThrow().getPersonalizedPageRankScore();
        assertTrue(burner2Risk > honestRisk, "Guilt-by-association PageRank elevates accomplice burner2 above isolated honest user");
    }

    // =========================================================================
    // 6. VNPAY TIMEZONE (ASIA/HO_CHI_MINH), CONSTANT-TIME HMAC & VIETQR EMVCO
    // =========================================================================

    @Test
    @DisplayName("VnPay uses Asia/Ho_Chi_Minh UTC+7 timezone, verifies valid HMAC, and blocks blank/tampered hashes")
    void testVnPayTimezoneHmacAndVietQrEmvCo() {
        VnPayServiceImpl vnpay = new VnPayServiceImpl();
        ReflectionTestUtils.setField(vnpay, "tmnCode", "UTECOF01");
        ReflectionTestUtils.setField(vnpay, "hashSecret", "SECRET_HASH_KEY_VNPAY_2026_SANDBOX_KEY");
        ReflectionTestUtils.setField(vnpay, "payUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(vnpay, "returnUrl", "http://localhost:8080/api/payments/vnpay/callback");

        Order order = Order.builder().id(1L).orderCode("UTE-261128-9999").finalAmount(BigDecimal.valueOf(85_000)).build();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader("X-Forwarded-For")).thenReturn("203.113.152.1, 10.0.0.1");

        String url = vnpay.createPaymentUrl(order, req);
        Map<String, String> parsed = new HashMap<>();
        String queryPart = url.substring(url.indexOf('?') + 1);
        for (String kv : queryPart.split("&")) {
            int eq = kv.indexOf('=');
            parsed.put(URLDecoder.decode(kv.substring(0, eq), StandardCharsets.US_ASCII),
                    URLDecoder.decode(kv.substring(eq + 1), StandardCharsets.US_ASCII));
        }

        // Verify Asia/Ho_Chi_Minh date prefix (must NOT be 14h behind from POSIX Etc/GMT+7 bug)
        SimpleDateFormat vnFmt = new SimpleDateFormat("yyyyMMddHH");
        vnFmt.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
        String expectedHourPrefix = vnFmt.format(new Date());
        assertEquals(expectedHourPrefix, parsed.get("vnp_CreateDate").substring(0, 10));
        assertEquals("203.113.152.1", parsed.get("vnp_IpAddr"), "Must extract single client IP from X-Forwarded-For");

        assertTrue(vnpay.verifyCallback(parsed), "Untampered VNPAY query must verify cleanly");
        Map<String, String> tampered = new HashMap<>(parsed);
        tampered.put("vnp_Amount", "100000"); // tampered from 8500000
        assertFalse(vnpay.verifyCallback(tampered));

        Map<String, String> emptySig = new HashMap<>(parsed);
        emptySig.put("vnp_SecureHash", "   ");
        assertFalse(vnpay.verifyCallback(emptySig));

        // VietQR EMVCo sanitizes Vietnamese diacritics & truncates Tag 59 <= 25 chars
        VietQrServiceImpl vietQr = new VietQrServiceImpl();
        ReflectionTestUtils.setField(vietQr, "accountName", "CÀ PHÊ ĐẶC SẢN UTECOFFE THỦ ĐỨC SÀI GÒN VIỆT NAM");
        ReflectionTestUtils.setField(vietQr, "accountNo", "108868686868");
        ReflectionTestUtils.setField(vietQr, "bankBin", "970415");
        String emv = vietQr.generateEmvCoPayload(order);
        assertTrue(emv.contains("6304"));
        String withoutCrc = emv.substring(0, emv.length() - 4);
        assertEquals(VietQrServiceImpl.calculateCrc16(withoutCrc), emv.substring(emv.length() - 4));
    }

    // =========================================================================
    // 7. ORDER SUGAR/ICE PERSISTENCE, SHIPPING PARITY, GUEST COUPON REFUND & ANTI-SPOOFING
    // =========================================================================

    @Test
    @DisplayName("Order persists sugar/ice levels, enforces 150k Free-Ship parity, restores guest coupon quota, and blocks review spoofing")
    void testOrderCartParityGuestCouponRestoreAndSecurityFixes() {
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        OrderItemToppingRepository itemTopRepo = mock(OrderItemToppingRepository.class);
        OrderTrackingRepository trackRepo = mock(OrderTrackingRepository.class);
        PaymentRepository payRepo = mock(PaymentRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        CouponRepository couponRepo = mock(CouponRepository.class);
        UserCouponRepository ucRepo = mock(UserCouponRepository.class);
        InventoryService invSvc = mock(InventoryService.class);
        LoyaltyService loySvc = mock(LoyaltyService.class);

        OrderServiceImpl orderSvc = new OrderServiceImpl();
        ReflectionTestUtils.setField(orderSvc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(orderSvc, "orderItemRepository", itemRepo);
        ReflectionTestUtils.setField(orderSvc, "orderItemToppingRepository", itemTopRepo);
        ReflectionTestUtils.setField(orderSvc, "orderTrackingRepository", trackRepo);
        ReflectionTestUtils.setField(orderSvc, "paymentRepository", payRepo);
        ReflectionTestUtils.setField(orderSvc, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(orderSvc, "productRepository", prodRepo);
        ReflectionTestUtils.setField(orderSvc, "couponRepository", couponRepo);
        ReflectionTestUtils.setField(orderSvc, "userCouponRepository", ucRepo);
        ReflectionTestUtils.setField(orderSvc, "inventoryService", invSvc);
        ReflectionTestUtils.setField(orderSvc, "loyaltyService", loySvc);

        Store store = Store.builder().id(1L).name("UTECoffe").isActive(true).build();
        Product geisha = Product.builder().id(1L).name("Geisha Pour Over").basePrice(BigDecimal.valueOf(80_000)).isAvailable(true).build();
        Coupon promo = Coupon.builder().id(5L).code("SUMMER10K").discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(10_000)).usageLimit(10).usedCount(4).isActive(true).build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(prodRepo.findById(1L)).thenReturn(Optional.of(geisha));
        when(couponRepo.findWithLockByCodeAndIsActiveTrue("SUMMER10K")).thenReturn(Optional.of(promo));
        when(orderRepo.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));

        List<OrderItem> savedItems = new ArrayList<>();
        when(itemRepo.save(any(OrderItem.class))).thenAnswer(i -> {
            OrderItem oi = i.getArgument(0);
            savedItems.add(oi);
            return oi;
        });

        OrderCreateRequest req = new OrderCreateRequest();
        req.setStoreId(1L);
        req.setOrderType(OrderType.DELIVERY);
        req.setPaymentMethod(PaymentMethod.COD);
        req.setDeliveryAddress("01 Võ Văn Ngân, Thủ Đức");
        req.setRecipientPhone("0909123456");
        req.setCouponCode("SUMMER10K");

        OrderCreateRequest.OrderItemRequest itemReq = new OrderCreateRequest.OrderItemRequest();
        itemReq.setProductId(1L);
        itemReq.setQuantity(2); // 160,000 VND >= 150,000 -> Free shipping (0 VND)!
        itemReq.setSugarLevel(30);
        itemReq.setIceLevel(0);
        req.setItems(List.of(itemReq));

        Order guestOrder = orderSvc.createOrder(req, null);
        guestOrder.setId(888L);

        assertEquals(30, savedItems.get(0).getSugarLevel());
        assertEquals(0, savedItems.get(0).getIceLevel());
        assertEquals(0, BigDecimal.ZERO.compareTo(guestOrder.getShippingFee()), "Orders >= 150,000 VND receive Free Shipping");
        assertEquals(0, BigDecimal.valueOf(150_000).compareTo(guestOrder.getFinalAmount())); // 160k - 10k + 0 ship
        assertEquals(5, promo.getUsedCount(), "Guest order incremented coupon usedCount from 4 to 5");
        assertEquals("SUMMER10K", guestOrder.getAppliedCouponCode());

        // Cancel guest order -> must restore coupon usedCount back to 4!
        when(orderRepo.findById(888L)).thenReturn(Optional.of(guestOrder));
        orderSvc.cancelOrder(888L, null, "Khách đổi ý");
        assertEquals(4, promo.getUsedCount(), "Cancelling guest order must restore coupon quota from 5 back to 4");

        // CartController: exhausted coupon rejected in applyVoucher
        CartController cartCtrl = new CartController();
        Coupon exhausted = Coupon.builder().id(9L).code("SOLD_OUT_CODE").usageLimit(5).usedCount(5).isActive(true).build();
        when(couponRepo.findByCodeAndIsActiveTrue("SOLD_OUT_CODE")).thenReturn(Optional.of(exhausted));
        ReflectionTestUtils.setField(cartCtrl, "couponRepository", couponRepo);
        HttpSession session = mock(HttpSession.class);
        ResponseEntity<Map<String, Object>> voucherResp = cartCtrl.applyVoucher("SOLD_OUT_CODE", null, session);
        assertEquals(Boolean.FALSE, voucherResp.getBody().get("success"));

        // ReviewServiceImpl: cross-product verified-purchase spoofing rejected
        ReviewServiceImpl revSvc = new ReviewServiceImpl();
        Product otherProd = Product.builder().id(99L).name("Matcha Latte").build();
        User u = User.builder().id(1L).fullName("Test User").build();
        Order foreignItemOrder = Order.builder().id(700L).user(u).status(OrderStatus.COMPLETED).build();
        UserRepository uRepo = mock(UserRepository.class);
        when(uRepo.findById(1L)).thenReturn(Optional.of(u));
        when(prodRepo.findById(99L)).thenReturn(Optional.of(otherProd));
        when(orderRepo.findById(700L)).thenReturn(Optional.of(foreignItemOrder));
        when(itemRepo.findByOrderId(700L)).thenReturn(List.of(OrderItem.builder().product(geisha).quantity(1).build()));

        ReflectionTestUtils.setField(revSvc, "userRepository", uRepo);
        ReflectionTestUtils.setField(revSvc, "productRepository", prodRepo);
        ReflectionTestUtils.setField(revSvc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(revSvc, "orderItemRepository", itemRepo);
        ReflectionTestUtils.setField(revSvc, "reviewRepository", mock(ReviewRepository.class));

        ReviewRequest spoofReq = new ReviewRequest();
        spoofReq.setProductId(99L);
        spoofReq.setOrderId(700L);
        spoofReq.setRating(5);
        spoofReq.setComment("Spoofed verified badge");
        assertThrows(IllegalArgumentException.class, () -> revSvc.addReview(spoofReq, 1L));

        // ProfileMvcController: unauthenticated access redirects to login without leaking DB users
        ProfileMvcController profileCtrl = new ProfileMvcController();
        UserRepository spyUserRepo = mock(UserRepository.class);
        ReflectionTestUtils.setField(profileCtrl, "userRepository", spyUserRepo);
        assertEquals("redirect:/auth/login", profileCtrl.profile(null, new ConcurrentModel()));
        verify(spyUserRepo, never()).findAll();

        // CustomUserDetailsService: case-insensitive email login
        CustomUserDetailsService uds = new CustomUserDetailsService();
        Role customerRole = Role.builder().name(RoleName.ROLE_CUSTOMER).build();
        User dbUser = User.builder().email("member@utecoffe.vn").passwordHash("hashed").status(true).role(customerRole).build();
        when(spyUserRepo.findByEmailOrPhoneNumber("member@utecoffe.vn", "member@utecoffe.vn")).thenReturn(Optional.of(dbUser));
        ReflectionTestUtils.setField(uds, "userRepository", spyUserRepo);
        UserDetails loaded = uds.loadUserByUsername("  Member@UTECoffe.VN  ");
        assertEquals("member@utecoffe.vn", loaded.getUsername());
    }
}

package com.utecoffe;

import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.request.ReservationRequest;
import com.utecoffe.dto.request.ReviewRequest;
import com.utecoffe.dto.response.*;
import com.utecoffe.entity.*;
import com.utecoffe.enums.*;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import com.utecoffe.service.LoyaltyService;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.impl.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EnterpriseUpgradesAndLogicTest {

    // =========================================================================
    // 1. WORKFORCE SCHEDULING (ERLANG-C TAIL-PROBABILITY STAFFING)
    // =========================================================================

    @Test
    @DisplayName("Erlang-C probability increases with load and SLA staffing guarantees rho <= 0.88 & tail wait <= alpha")
    void testErlangCAndWorkforceScheduleOptimization() {
        double cLowLoad = WorkforceSchedulingServiceImpl.computeErlangC(3, 1.2);
        double cHighLoad = WorkforceSchedulingServiceImpl.computeErlangC(3, 2.5);
        assertTrue(cHighLoad > cLowLoad, "Higher offered traffic must increase queueing probability");
        assertTrue(cLowLoad > 0.0 && cHighLoad < 1.0);

        var solved = WorkforceSchedulingServiceImpl.solveMinServersForSla(0.85, 0.45, 5.0, 0.10);
        assertTrue(solved.servers() >= 3);
        assertTrue(solved.rho() <= 0.88);
        assertTrue(solved.tailExceedProb() <= 0.10);

        StoreRepository storeRepo = mock(StoreRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        Store flagship = Store.builder().id(1L).name("UTECoffe Flagship").build();
        when(storeRepo.findById(1L)).thenReturn(Optional.of(flagship));
        when(orderRepo.findAll()).thenReturn(List.of());
        when(itemRepo.findAll()).thenReturn(List.of());

        WorkforceSchedulingServiceImpl svc = new WorkforceSchedulingServiceImpl(storeRepo, orderRepo, itemRepo);
        WorkforceSchedulePlanDto plan = svc.optimizeStoreShiftRoster(1L, 5.0, 0.10);

        assertEquals(4, plan.getShiftBlocks().size());
        assertTrue(plan.getTotalShiftHeadcountSlots() >= 12);
        assertTrue(plan.getOverallSlaCompliancePercent() >= 90.0);
        assertTrue(plan.getEstimatedDailyLaborCostVnd().signum() > 0);
    }

    // =========================================================================
    // 2. PERISHABLE INVENTORY (WEIBULL SURVIVAL + COFFEE DEGASSING + PERISHABLE EOQ)
    // =========================================================================

    @Test
    @DisplayName("Weibull survival decays monotonically, coffee degassing peaks days 6-18, and perishable EOQ < classic EOQ")
    void testPerishableInventoryWeibullDegassingAndPoConsolidation() {
        double freshDay1 = PerishableInventoryRoutingServiceImpl.computeWeibullSurvivalPercent(1.0, 6.5, 2.2);
        double freshDay6 = PerishableInventoryRoutingServiceImpl.computeWeibullSurvivalPercent(6.0, 6.5, 2.2);
        assertTrue(freshDay1 > freshDay6);

        double cupDay1 = PerishableInventoryRoutingServiceImpl.computeCoffeeDegassingCuppingScore(1.0);
        double cupDay10 = PerishableInventoryRoutingServiceImpl.computeCoffeeDegassingCuppingScore(10.0);
        double cupDay45 = PerishableInventoryRoutingServiceImpl.computeCoffeeDegassingCuppingScore(45.0);
        assertTrue(cupDay10 > cupDay1, "Beans at day 10 post-roast outperform freshly roasted CO2-heavy day 1 beans");
        assertTrue(cupDay10 > cupDay45, "Beans oxidize after 45 days");

        double classicEoq = PerishableInventoryRoutingServiceImpl.computePerishableEoq(10_000, 220_000, 9_000, 0);
        double perishEoq = PerishableInventoryRoutingServiceImpl.computePerishableEoq(10_000, 220_000, 9_000, 180_000);
        assertTrue(perishEoq < classicEoq, "High spoilage hazard shrinks optimal batch size to prevent waste");

        StoreRepository storeRepo = mock(StoreRepository.class);
        StoreInventoryRepository invRepo = mock(StoreInventoryRepository.class);
        IngredientRepository ingRepo = mock(IngredientRepository.class);
        SupplierRepository supRepo = mock(SupplierRepository.class);

        Store store = Store.builder().id(1L).name("UTECoffe Thủ Đức").build();
        Ingredient milk = Ingredient.builder().id(1L).name("Sữa Tươi Thanh Trùng Barista").sku("MILK-01").unit("ml")
                .currentCostPrice(BigDecimal.valueOf(45)).minThreshold(BigDecimal.valueOf(2000)).build();
        Ingredient beans = Ingredient.builder().id(2L).name("Hạt Arabica Cầu Đất").sku("BEAN-01").unit("gram")
                .currentCostPrice(BigDecimal.valueOf(450)).minThreshold(BigDecimal.valueOf(3000)).build();

        StoreInventory invMilk = StoreInventory.builder().store(store).ingredient(milk)
                .currentStock(BigDecimal.valueOf(150)).safetyStock(BigDecimal.valueOf(500))
                .lastRestockedAt(LocalDateTime.now().minusDays(6)).build();
        StoreInventory invBeans = StoreInventory.builder().store(store).ingredient(beans)
                .currentStock(BigDecimal.valueOf(400)).safetyStock(BigDecimal.valueOf(800))
                .lastRestockedAt(LocalDateTime.now().minusDays(2)).build();

        Supplier dairySup = Supplier.builder().id(10L).name("Dalat Dairy Cold-Chain").isActive(true).build();
        Supplier roastSup = Supplier.builder().id(11L).name("Cầu Đất Specialty Roastery").isActive(true).build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(invRepo.findByStoreId(1L)).thenReturn(List.of(invMilk, invBeans));
        when(supRepo.findAll()).thenReturn(List.of(dairySup, roastSup));

        PerishableInventoryRoutingServiceImpl svc = new PerishableInventoryRoutingServiceImpl(storeRepo, invRepo, ingRepo, supRepo);
        PerishableInventoryPlanDto plan = svc.optimizePerishableReplenishment(1L);

        assertEquals(2, plan.getTotalIngredientsEvaluated());
        assertEquals(2, plan.getAutoPoItemsCount());
        assertEquals(2, plan.getRecommendedPurchaseOrders().size());
        assertTrue(plan.getTotalEstimatedPurchaseOrderVnd().signum() > 0);
    }

    // =========================================================================
    // 3. CONTEXTUAL HYBRID RECOMMENDER (CF + CIRCADIAN + UCB1)
    // =========================================================================

    @Test
    @DisplayName("Circadian recommender prioritizes Espresso in morning and Herbal Tea in evening")
    void testContextualHybridRecommenderShiftsByHour() {
        Category catCoffee = Category.builder().id(1L).name("Cà Phê Đặc Sản").slug("ca-phe-dac-san").build();
        Category catTea = Category.builder().id(2L).name("Trà Thủ Công").slug("tra-thu-cong").build();

        Product espresso = Product.builder().id(1L).name("Espresso Signature UTECoffe").slug("espresso-signature-utecoffe")
                .category(catCoffee).basePrice(BigDecimal.valueOf(45000)).isAvailable(true).isFeatured(true).build();
        Product lotusTea = Product.builder().id(2L).name("Trà Oolong Sen Vàng Cố Đô").slug("tra-oolong-sen-vang-co-do")
                .category(catTea).basePrice(BigDecimal.valueOf(55000)).isAvailable(true).isFeatured(true).build();

        assertTrue(ContextualRecommendationServiceImpl.computeCircadianFit(espresso, 8)
                > ContextualRecommendationServiceImpl.computeCircadianFit(espresso, 21));
        assertTrue(ContextualRecommendationServiceImpl.computeCircadianFit(lotusTea, 21)
                > ContextualRecommendationServiceImpl.computeCircadianFit(espresso, 21));

        ProductRepository prodRepo = mock(ProductRepository.class);
        OrderRepository ordRepo = mock(OrderRepository.class);
        OrderItemRepository oiRepo = mock(OrderItemRepository.class);
        ReviewRepository revRepo = mock(ReviewRepository.class);
        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(espresso, lotusTea));
        when(prodRepo.findAll()).thenReturn(List.of(espresso, lotusTea));
        when(oiRepo.findAll()).thenReturn(List.of());
        when(revRepo.findAll()).thenReturn(List.of());

        TasteProfileServiceImpl tasteSvc = new TasteProfileServiceImpl(prodRepo);
        ContextualRecommendationServiceImpl recSvc = new ContextualRecommendationServiceImpl(prodRepo, ordRepo, oiRepo, revRepo, tasteSvc);

        List<ContextualRecommendationDto> morning = recSvc.recommendForContext(null, 8, 2);
        List<ContextualRecommendationDto> evening = recSvc.recommendForContext(null, 21, 2);

        assertEquals("espresso-signature-utecoffe", morning.get(0).getProductSlug());
        assertEquals("tra-oolong-sen-vang-co-do", evening.get(0).getProductSlug());
    }

    // =========================================================================
    // 4. MENU ENGINEERING MATRIX (KASAVANA-SMITH + BOM COGS)
    // =========================================================================

    @Test
    @DisplayName("Kasavana-Smith matrix computes BOM COGS and classifies STAR, PLOWHORSE, PUZZLE, DOG")
    void testMenuEngineeringPortfolioClassification() {
        ProductRepository prodRepo = mock(ProductRepository.class);
        RecipeRepository recipeRepo = mock(RecipeRepository.class);
        OrderItemRepository oiRepo = mock(OrderItemRepository.class);
        ReviewRepository revRepo = mock(ReviewRepository.class);

        Product starGeisha = Product.builder().id(1L).name("Pour Over Geisha").slug("geisha").basePrice(BigDecimal.valueOf(120000)).isAvailable(true).build();
        Product plowAmericano = Product.builder().id(2L).name("Americano Đá").slug("americano").basePrice(BigDecimal.valueOf(39000)).isAvailable(true).build();
        Product puzzleCake = Product.builder().id(3L).name("Basque Cheesecake").slug("cheesecake").basePrice(BigDecimal.valueOf(95000)).isAvailable(true).build();
        Product dogSyrup = Product.builder().id(4L).name("Soda Thường").slug("soda").basePrice(BigDecimal.valueOf(35000)).isAvailable(true).build();

        when(prodRepo.findByIsAvailableTrue()).thenReturn(List.of(starGeisha, plowAmericano, puzzleCake, dogSyrup));

        Ingredient bean = Ingredient.builder().id(1L).currentCostPrice(BigDecimal.valueOf(1000)).build();
        when(recipeRepo.findByProductId(1L)).thenReturn(List.of(Recipe.builder().product(starGeisha).ingredient(bean).quantityRequired(BigDecimal.valueOf(20)).build())); // COGS 20k, Margin 100k
        when(recipeRepo.findByProductId(2L)).thenReturn(List.of(Recipe.builder().product(plowAmericano).ingredient(bean).quantityRequired(BigDecimal.valueOf(18)).build())); // COGS 18k, Margin 21k
        when(recipeRepo.findByProductId(3L)).thenReturn(List.of(Recipe.builder().product(puzzleCake).ingredient(bean).quantityRequired(BigDecimal.valueOf(20)).build())); // COGS 20k, Margin 75k
        when(recipeRepo.findByProductId(4L)).thenReturn(List.of(Recipe.builder().product(dogSyrup).ingredient(bean).quantityRequired(BigDecimal.valueOf(18)).build())); // COGS 18k, Margin 17k

        Order okOrder = Order.builder().id(10L).status(OrderStatus.COMPLETED).build();
        when(oiRepo.findAll()).thenReturn(List.of(
                OrderItem.builder().order(okOrder).product(starGeisha).quantity(30).build(),
                OrderItem.builder().order(okOrder).product(plowAmericano).quantity(35).build(),
                OrderItem.builder().order(okOrder).product(puzzleCake).quantity(4).build(),
                OrderItem.builder().order(okOrder).product(dogSyrup).quantity(3).build()
        ));
        when(revRepo.findAll()).thenReturn(List.of());

        MenuEngineeringServiceImpl svc = new MenuEngineeringServiceImpl(prodRepo, recipeRepo, oiRepo, revRepo);
        MenuEngineeringReportDto report = svc.analyzeMenuPortfolio(1L);

        assertEquals(4, report.getTotalMenuItemsAnalyzed());
        assertEquals(1, report.getStarsCount());
        assertEquals(1, report.getPlowhorsesCount());
        assertEquals(1, report.getPuzzlesCount());
        assertEquals(1, report.getDogsCount());
    }

    // =========================================================================
    // 5. RESERVATION YIELD (INTERVAL GRAPH COLORING + BETA-BINOMIAL NO-SHOW)
    // =========================================================================

    @Test
    @DisplayName("Interval Graph Coloring computes exact peak table concurrency and smart slot yield plan")
    void testIntervalGraphColoringAndNoShowSlotYield() {
        // Three overlapping intervals [600, 689], [630, 719], [650, 739] + one non-overlapping [800, 889] -> chromatic number = 3
        List<long[]> intervals = List.of(
                new long[]{600, 689},
                new long[]{630, 719},
                new long[]{650, 739},
                new long[]{800, 889}
        );
        assertEquals(3, ReservationYieldServiceImpl.computeIntervalChromaticNumber(intervals));

        List<TableReservation> flakyHistory = List.of(
                TableReservation.builder().status(ReservationStatus.CANCELLED).build(),
                TableReservation.builder().status(ReservationStatus.CANCELLED).build(),
                TableReservation.builder().status(ReservationStatus.CANCELLED).build()
        );
        List<TableReservation> reliableHistory = List.of(
                TableReservation.builder().status(ReservationStatus.COMPLETED).build(),
                TableReservation.builder().status(ReservationStatus.COMPLETED).build(),
                TableReservation.builder().status(ReservationStatus.COMPLETED).build()
        );
        assertTrue(ReservationYieldServiceImpl.estimateNoShowProbability(flakyHistory, 48.0, 6)
                > ReservationYieldServiceImpl.estimateNoShowProbability(reliableHistory, 2.0, 2));

        StoreRepository storeRepo = mock(StoreRepository.class);
        StoreTableRepository tableRepo = mock(StoreTableRepository.class);
        TableReservationRepository resRepo = mock(TableReservationRepository.class);
        Store store = Store.builder().id(1L).name("UTECoffe Flagship").build();
        StoreTable t1 = StoreTable.builder().id(1L).store(store).tableNumber("VIP-01").capacity(4).isActive(true).build();
        StoreTable t2 = StoreTable.builder().id(2L).store(store).tableNumber("VIP-02").capacity(6).isActive(true).build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(tableRepo.findByStoreIdAndIsActiveTrue(1L)).thenReturn(List.of(t1, t2));
        when(resRepo.findByStoreId(1L)).thenReturn(List.of());

        ReservationYieldServiceImpl yieldSvc = new ReservationYieldServiceImpl(storeRepo, tableRepo, resRepo);
        LocalDateTime desired = LocalDateTime.now().plusDays(1).withHour(18).withMinute(30).withSecond(0).withNano(0);
        ReservationYieldPlanDto plan = yieldSvc.optimizeReservationSlots(1L, 4, desired, null);

        assertTrue(plan.isDesiredSlotAvailable());
        assertFalse(plan.getRecommendedSlots().isEmpty());
        assertEquals(0, plan.getRecommendedSlots().get(0).getOffsetMinutesFromDesired());
    }

    // =========================================================================
    // 6. MULTIPLE-CHOICE 0/1 KNAPSACK VOUCHER STACKING & USER ELIGIBILITY
    // =========================================================================

    @Test
    @DisplayName("Multiple-Choice 0/1 Knapsack stacks primary + freeship + bonus vouchers without duplicating primary group")
    void testMultiGroupCouponKnapsackAndFirstOrderGate() {
        CouponRepository couponRepo = mock(CouponRepository.class);
        OrderRepository orderRepo = mock(OrderRepository.class);
        UserCouponRepository ucRepo = mock(UserCouponRepository.class);
        LoyaltyCardRepository cardRepo = mock(LoyaltyCardRepository.class);

        LocalDateTime s = LocalDateTime.now().minusDays(2);
        LocalDateTime e = LocalDateTime.now().plusDays(5);

        Coupon primary20 = Coupon.builder().id(1L).code("UTE20").title("Giảm 20%").discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(20)).minOrderValue(BigDecimal.valueOf(100000))
                .maxDiscountAmount(BigDecimal.valueOf(50000)).startDate(s).endDate(e).isActive(true).build();
        Coupon primary30k = Coupon.builder().id(2L).code("UTE30K").title("Giảm 30K").discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(30000)).minOrderValue(BigDecimal.valueOf(80000)).startDate(s).endDate(e).isActive(true).build();
        Coupon freeship = Coupon.builder().id(3L).code("FREESHIP").title("Miễn phí giao").discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(20000)).minOrderValue(BigDecimal.valueOf(50000)).startDate(s).endDate(e).isActive(true).build();
        Coupon bonus10k = Coupon.builder().id(4L).code("BONUS_TOPPING").title("Tặng Topping 10K").discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(10000)).minOrderValue(BigDecimal.valueOf(50000)).startDate(s).endDate(e).isActive(true).build();
        Coupon newbie = Coupon.builder().id(5L).code("UTE2026").title("Chào bạn mới").discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(BigDecimal.valueOf(45000)).minOrderValue(BigDecimal.valueOf(50000)).startDate(s).endDate(e).isActive(true).build();

        when(couponRepo.findByCode("UTE20")).thenReturn(Optional.of(primary20));
        when(couponRepo.findByCode("UTE30K")).thenReturn(Optional.of(primary30k));
        when(couponRepo.findByCode("FREESHIP")).thenReturn(Optional.of(freeship));
        when(couponRepo.findByCode("BONUS_TOPPING")).thenReturn(Optional.of(bonus10k));
        when(couponRepo.findByCode("UTE2026")).thenReturn(Optional.of(newbie));

        // Returning customer already has 1 completed order -> UTE2026 must be excluded!
        when(orderRepo.findByUserIdOrderByCreatedAtDesc(77L)).thenReturn(List.of(
                Order.builder().id(9L).status(OrderStatus.COMPLETED).subtotal(BigDecimal.valueOf(90000)).build()
        ));

        CouponOptimizationServiceImpl svc = new CouponOptimizationServiceImpl(couponRepo);
        ReflectionTestUtils.setField(svc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(svc, "userCouponRepository", ucRepo);
        ReflectionTestUtils.setField(svc, "loyaltyCardRepository", cardRepo);

        CouponKnapsackResultDto res = svc.findOptimalCouponCombinationForUser(
                BigDecimal.valueOf(200_000),
                BigDecimal.valueOf(20_000),
                List.of("UTE20", "UTE20", "UTE30K", "FREESHIP", "BONUS_TOPPING", "UTE2026"),
                77L
        );

        // Picks UTE20 (40k) + FREESHIP (20k) + BONUS_TOPPING (10k) = 70,000 VND; excludes UTE2026 and UTE30K
        assertEquals(0, BigDecimal.valueOf(70_000).compareTo(res.getMaxDiscountAmount()));
        assertTrue(res.getOptimalCouponCodes().containsAll(List.of("UTE20", "FREESHIP", "BONUS_TOPPING")));
        assertFalse(res.getOptimalCouponCodes().contains("UTE2026"));
        assertFalse(res.getOptimalCouponCodes().contains("UTE30K"));
    }

    // =========================================================================
    // 7. HARDENED ORDER, TOPPING SUBTOTAL, PAYMENT/REFUND & LOYALTY TIER LOGIC
    // =========================================================================

    @Test
    @DisplayName("OrderService validates unavailable product, cross-product size, topping subtotal sync, channel transition, and auto-refund")
    void testOrderServiceHardenedBusinessInvariants() {
        OrderRepository orderRepo = mock(OrderRepository.class);
        OrderItemRepository itemRepo = mock(OrderItemRepository.class);
        OrderItemToppingRepository itemTopRepo = mock(OrderItemToppingRepository.class);
        OrderTrackingRepository trackRepo = mock(OrderTrackingRepository.class);
        PaymentRepository payRepo = mock(PaymentRepository.class);
        RefundRepository refRepo = mock(RefundRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        ProductRepository prodRepo = mock(ProductRepository.class);
        ProductSizeRepository sizeRepo = mock(ProductSizeRepository.class);
        ToppingRepository topRepo = mock(ToppingRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        CouponRepository couponRepo = mock(CouponRepository.class);
        UserCouponRepository ucRepo = mock(UserCouponRepository.class);
        InventoryService invSvc = mock(InventoryService.class);
        LoyaltyService loySvc = mock(LoyaltyService.class);

        OrderServiceImpl svc = new OrderServiceImpl();
        ReflectionTestUtils.setField(svc, "orderRepository", orderRepo);
        ReflectionTestUtils.setField(svc, "orderItemRepository", itemRepo);
        ReflectionTestUtils.setField(svc, "orderItemToppingRepository", itemTopRepo);
        ReflectionTestUtils.setField(svc, "orderTrackingRepository", trackRepo);
        ReflectionTestUtils.setField(svc, "paymentRepository", payRepo);
        ReflectionTestUtils.setField(svc, "refundRepository", refRepo);
        ReflectionTestUtils.setField(svc, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(svc, "productRepository", prodRepo);
        ReflectionTestUtils.setField(svc, "productSizeRepository", sizeRepo);
        ReflectionTestUtils.setField(svc, "toppingRepository", topRepo);
        ReflectionTestUtils.setField(svc, "userRepository", userRepo);
        ReflectionTestUtils.setField(svc, "couponRepository", couponRepo);
        ReflectionTestUtils.setField(svc, "userCouponRepository", ucRepo);
        ReflectionTestUtils.setField(svc, "inventoryService", invSvc);
        ReflectionTestUtils.setField(svc, "loyaltyService", loySvc);

        Store store = Store.builder().id(1L).name("UTECoffe").isActive(true).build();
        when(storeRepo.findById(1L)).thenReturn(Optional.of(store));
        when(orderRepo.save(any(Order.class))).thenAnswer(i -> i.getArgument(0));
        when(itemRepo.save(any(OrderItem.class))).thenAnswer(i -> i.getArgument(0));

        // 1) Unavailable product rejected
        Product soldOut = Product.builder().id(99L).name("Geisha Sold Out").basePrice(BigDecimal.valueOf(90000)).isAvailable(false).build();
        when(prodRepo.findById(99L)).thenReturn(Optional.of(soldOut));

        OrderCreateRequest badReq = new OrderCreateRequest();
        badReq.setStoreId(1L);
        OrderCreateRequest.OrderItemRequest badItem = new OrderCreateRequest.OrderItemRequest();
        badItem.setProductId(99L);
        badItem.setQuantity(1);
        badReq.setItems(List.of(badItem));
        assertThrows(IllegalStateException.class, () -> svc.createOrder(badReq, null));

        // 2) Cross-product size injection rejected
        Product drinkA = Product.builder().id(1L).name("Latte").basePrice(BigDecimal.valueOf(50000)).isAvailable(true).build();
        Product drinkB = Product.builder().id(2L).name("Tea").basePrice(BigDecimal.valueOf(40000)).isAvailable(true).build();
        ProductSize foreignSize = ProductSize.builder().id(500L).product(drinkB).sizeName("L").extraPrice(BigDecimal.ZERO).build();
        when(prodRepo.findById(1L)).thenReturn(Optional.of(drinkA));
        when(sizeRepo.findById(500L)).thenReturn(Optional.of(foreignSize));

        OrderCreateRequest crossSizeReq = new OrderCreateRequest();
        crossSizeReq.setStoreId(1L);
        OrderCreateRequest.OrderItemRequest crossItem = new OrderCreateRequest.OrderItemRequest();
        crossItem.setProductId(1L);
        crossItem.setProductSizeId(500L);
        crossItem.setQuantity(1);
        crossSizeReq.setItems(List.of(crossItem));
        assertThrows(IllegalArgumentException.class, () -> svc.createOrder(crossSizeReq, null));

        // 3) Persisted OrderItem.subtotal equals Order.subtotal when toppings (with duplicate IDs) are included
        ProductSize validSize = ProductSize.builder().id(10L).product(drinkA).sizeName("L").extraPrice(BigDecimal.valueOf(10000)).build();
        Topping foam = Topping.builder().id(7L).name("Kem Muối").price(BigDecimal.valueOf(12000)).isAvailable(true).build();
        when(sizeRepo.findById(10L)).thenReturn(Optional.of(validSize));
        when(topRepo.findById(7L)).thenReturn(Optional.of(foam));

        List<OrderItem> capturedItems = new ArrayList<>();
        when(itemRepo.save(any(OrderItem.class))).thenAnswer(inv -> {
            OrderItem oi = inv.getArgument(0);
            capturedItems.add(oi);
            return oi;
        });

        OrderCreateRequest goodReq = new OrderCreateRequest();
        goodReq.setStoreId(1L);
        goodReq.setOrderType(OrderType.TAKE_AWAY);
        goodReq.setPaymentMethod(PaymentMethod.COD);
        OrderCreateRequest.OrderItemRequest goodItem = new OrderCreateRequest.OrderItemRequest();
        goodItem.setProductId(1L);
        goodItem.setProductSizeId(10L);
        goodItem.setQuantity(2);
        goodItem.setToppingIds(List.of(7L, 7L)); // duplicate ID deduplicated -> 1x 12,000 per cup
        goodReq.setItems(List.of(goodItem));

        Order created = svc.createOrder(goodReq, null);
        // Per cup: (50,000 + 10,000 + 12,000) * 2 = 144,000 VND
        assertEquals(0, BigDecimal.valueOf(144_000).compareTo(created.getSubtotal()));
        assertEquals(0, BigDecimal.valueOf(144_000).compareTo(capturedItems.get(0).getSubtotal()));

        // 4) TAKE_AWAY order cannot transition to DELIVERING
        Order takeAwayReady = Order.builder().id(20L).orderCode("UTE-TA").orderType(OrderType.TAKE_AWAY).status(OrderStatus.READY).build();
        when(orderRepo.findById(20L)).thenReturn(Optional.of(takeAwayReady));
        assertThrows(IllegalStateException.class, () -> svc.updateOrderStatus(20L, OrderStatus.DELIVERING, "Shipper"));

        // 5) Cancelling a PAID order marks Payment REFUNDED and creates a Refund record
        Order paidPending = Order.builder().id(21L).orderCode("UTE-PAID").orderType(OrderType.DELIVERY).status(OrderStatus.CONFIRMED).build();
        Payment paidPayment = Payment.builder().id(88L).order(paidPending).status(PaymentStatus.PAID).amount(BigDecimal.valueOf(120000)).build();
        when(orderRepo.findById(21L)).thenReturn(Optional.of(paidPending));
        when(payRepo.findByOrderId(21L)).thenReturn(Optional.of(paidPayment));
        when(refRepo.existsByPaymentId(88L)).thenReturn(false);

        svc.updateOrderStatus(21L, OrderStatus.CANCELLED, "Hết nguyên liệu");
        assertEquals(PaymentStatus.REFUNDED, paidPayment.getStatus());
        verify(refRepo, times(1)).save(any(Refund.class));
    }

    // =========================================================================
    // 8. RESERVATION SECURITY, CROSS-STORE GUARD & ACTIVE SEATED PROTECTION
    // =========================================================================

    @Test
    @DisplayName("Reservation keeps guest user null, blocks cross-store table, and preserves occupied flag for seated party")
    void testReservationGuestIsolationAndActiveSeatedSafety() {
        TableReservationRepository resRepo = mock(TableReservationRepository.class);
        StoreRepository storeRepo = mock(StoreRepository.class);
        StoreTableRepository tableRepo = mock(StoreTableRepository.class);
        UserRepository userRepo = mock(UserRepository.class);

        TableReservationServiceImpl svc = new TableReservationServiceImpl();
        ReflectionTestUtils.setField(svc, "reservationRepository", resRepo);
        ReflectionTestUtils.setField(svc, "storeRepository", storeRepo);
        ReflectionTestUtils.setField(svc, "tableRepository", tableRepo);
        ReflectionTestUtils.setField(svc, "userRepository", userRepo);

        Store store1 = Store.builder().id(1L).name("Store 1").isActive(true).build();
        Store store2 = Store.builder().id(2L).name("Store 2").isActive(true).build();
        StoreTable t1Store1 = StoreTable.builder().id(10L).store(store1).tableNumber("BAR-01").capacity(4).isActive(true).isOccupied(true).build();
        StoreTable t2Store2 = StoreTable.builder().id(20L).store(store2).tableNumber("BAR-99").capacity(4).isActive(true).isOccupied(false).build();

        when(storeRepo.findById(1L)).thenReturn(Optional.of(store1));
        when(resRepo.findByStoreId(1L)).thenReturn(List.of());
        when(tableRepo.findByStoreIdAndIsActiveTrue(1L)).thenReturn(List.of(t1Store1));
        when(resRepo.save(any(TableReservation.class))).thenAnswer(i -> i.getArgument(0));

        // Guest reservation does NOT call userRepo.findAll() and keeps user == null
        ReservationRequest guestReq = new ReservationRequest();
        guestReq.setStoreId(1L);
        guestReq.setGuestCount(2);
        guestReq.setReservationTime(LocalDateTime.now().plusHours(4));
        TableReservation guestRes = svc.createReservation(guestReq, null);
        assertNull(guestRes.getUser());
        verify(userRepo, never()).findAll();

        // Cross-store table ID rejected
        when(tableRepo.findById(20L)).thenReturn(Optional.of(t2Store2));
        ReservationRequest crossStoreReq = new ReservationRequest();
        crossStoreReq.setStoreId(1L);
        crossStoreReq.setTableId(20L);
        crossStoreReq.setGuestCount(2);
        assertThrows(IllegalArgumentException.class, () -> svc.createReservation(crossStoreReq, null));

        // Cancelling a future booking does NOT mark table unoccupied while another reservation is SEATED on that table
        TableReservation seatedNow = TableReservation.builder()
                .id(501L).store(store1).storeTable(t1Store1).status(ReservationStatus.SEATED).build();
        TableReservation futureBooking = TableReservation.builder()
                .id(502L).store(store1).storeTable(t1Store1).status(ReservationStatus.CONFIRMED)
                .reservationTime(LocalDateTime.now().plusHours(5)).build();
        when(resRepo.findById(502L)).thenReturn(Optional.of(futureBooking));
        when(resRepo.findByStoreId(1L)).thenReturn(List.of(seatedNow, futureBooking));

        svc.cancelReservation(502L, null, "Đổi lịch");
        assertTrue(t1Store1.getIsOccupied(), "Physical table must stay occupied while party #501 is actively seated");
    }

    // =========================================================================
    // 9. WILSON REVIEW CONFIDENCE & KDS PARALLEL STATION QUEUEING
    // =========================================================================

    @Test
    @DisplayName("Wilson lower bound ranks 100/100 above 2/2, and KDS parallel stations isolate Pastry from Pour-Over backlog")
    void testWilsonScoreAndParallelStationKdsScheduling() {
        double wSmall = ReviewServiceImpl.computeWilsonLowerBound(2, 2);
        double wLarge = ReviewServiceImpl.computeWilsonLowerBound(100, 100);
        assertTrue(wLarge > wSmall, "100 positive reviews have much higher 95% Wilson confidence than 2 reviews");

        OrderService orderSvc = mock(OrderService.class);
        OrderItemRepository oiRepo = mock(OrderItemRepository.class);
        LoyaltyCardRepository cardRepo = mock(LoyaltyCardRepository.class);
        KdsDispatchServiceImpl kds = new KdsDispatchServiceImpl(orderSvc, oiRepo, cardRepo);

        Product pourOver = Product.builder().id(1L).name("Pour Over V60").build();
        Product croissant = Product.builder().id(2L).name("Croissant Bơ Pháp").build();

        Order heavyPour1 = Order.builder().id(1L).orderCode("PO-1").orderType(OrderType.DINE_IN).createdAt(LocalDateTime.now().minusMinutes(15)).build();
        Order heavyPour2 = Order.builder().id(2L).orderCode("PO-2").orderType(OrderType.DINE_IN).createdAt(LocalDateTime.now().minusMinutes(14)).build();
        Order quickPastry = Order.builder().id(3L).orderCode("PA-1").orderType(OrderType.TAKE_AWAY).createdAt(LocalDateTime.now().minusMinutes(1)).build();

        when(orderSvc.getKdsOrdersForStore(1L)).thenReturn(List.of(heavyPour1, heavyPour2, quickPastry));
        when(oiRepo.findByOrderId(1L)).thenReturn(List.of(OrderItem.builder().product(pourOver).quantity(3).build())); // 720s on POUR_OVER_BAR
        when(oiRepo.findByOrderId(2L)).thenReturn(List.of(OrderItem.builder().product(pourOver).quantity(3).build())); // 720s on POUR_OVER_BAR
        when(oiRepo.findByOrderId(3L)).thenReturn(List.of(OrderItem.builder().product(croissant).quantity(1).build())); // 60s on PASTRIES

        List<KdsPriorityOrderDto> queue = kds.getOptimizedQueue(1L);
        KdsPriorityOrderDto pastryTicket = queue.stream().filter(q -> q.getOrderId().equals(3L)).findFirst().orElseThrow();
        assertEquals("PASTRIES", pastryTicket.getRecommendedStation());
        assertEquals(1, pastryTicket.getEstimatedWaitEtaMinutes(), "Pastry station has its own server and completes in 1 min without waiting on Pour-Over!");
    }
}

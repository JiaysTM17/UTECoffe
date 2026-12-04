package com.utecoffe;

import com.utecoffe.controller.api.PaymentRestController;
import com.utecoffe.entity.*;
import com.utecoffe.enums.InventoryTransactionType;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.*;
import com.utecoffe.security.RateLimiterService;
import com.utecoffe.service.MoMoPaymentService;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.VietQrService;
import com.utecoffe.service.VnPayService;
import com.utecoffe.service.impl.InventoryServiceImpl;
import com.utecoffe.websocket.OrderNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Wave14To19HardeningTest {

    @Mock private StoreInventoryRepository storeInventoryRepository;
    @Mock private InventoryLogRepository inventoryLogRepository;
    @Mock private RecipeRepository recipeRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @InjectMocks private InventoryServiceImpl inventoryService;

    @Mock private OrderService orderService;
    @Mock private VietQrService vietQrService;
    @Mock private VnPayService vnPayService;
    @Mock private MoMoPaymentService moMoPaymentService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private OrderNotificationService notificationService;
    @InjectMocks private PaymentRestController paymentRestController;

    @Test
    void testVerifyStockAggregatesCumulativeDemandAcrossMultipleItems() {
        Store store = Store.builder().id(1L).name("Q1").build();
        Order order = Order.builder().id(10L).orderCode("UTE-TEST-1").store(store).build();

        Ingredient milk = Ingredient.builder().id(20L).name("Fresh Milk").build();
        Product p1 = Product.builder().id(1L).name("Latte").build();
        Product p2 = Product.builder().id(2L).name("Matcha").build();

        OrderItem item1 = OrderItem.builder().product(p1).quantity(1).build();
        OrderItem item2 = OrderItem.builder().product(p2).quantity(1).build();

        when(orderItemRepository.findByOrderId(10L)).thenReturn(List.of(item1, item2));
        when(recipeRepository.findByProductId(1L)).thenReturn(List.of(
                Recipe.builder().product(p1).ingredient(milk).quantityRequired(BigDecimal.valueOf(80)).build()
        ));
        when(recipeRepository.findByProductId(2L)).thenReturn(List.of(
                Recipe.builder().product(p2).ingredient(milk).quantityRequired(BigDecimal.valueOf(80)).build()
        ));
        // Store only has 100ml: enough for each item individually (80 <= 100), but NOT cumulative (160 > 100)
        when(storeInventoryRepository.findByStoreIdAndIngredientId(1L, 20L)).thenReturn(Optional.of(
                StoreInventory.builder().store(store).ingredient(milk).currentStock(BigDecimal.valueOf(100)).build()
        ));

        assertFalse(inventoryService.verifyStockForOrder(order),
                "Cumulative demand 160ml > 100ml must return false");
    }

    @Test
    void testDeductStockLocksIngredientsInAscendingIdOrder() {
        Store store = Store.builder().id(1L).name("Q1").build();
        Order order = Order.builder().id(11L).orderCode("UTE-TEST-2").store(store).build();

        Ingredient ingHigh = Ingredient.builder().id(50L).name("Sugar").build();
        Ingredient ingLow = Ingredient.builder().id(5L).name("Espresso").build();
        Product p = Product.builder().id(1L).name("Iced Coffee").build();
        OrderItem item = OrderItem.builder().product(p).quantity(1).build();

        when(inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(11L, InventoryTransactionType.EXPORT_ORDER))
                .thenReturn(false);
        when(orderItemRepository.findByOrderId(11L)).thenReturn(List.of(item));
        // Recipe returns 50L before 5L
        when(recipeRepository.findByProductId(1L)).thenReturn(List.of(
                Recipe.builder().product(p).ingredient(ingHigh).quantityRequired(BigDecimal.TEN).build(),
                Recipe.builder().product(p).ingredient(ingLow).quantityRequired(BigDecimal.TEN).build()
        ));
        when(storeInventoryRepository.findWithLockByStoreIdAndIngredientId(1L, 5L)).thenReturn(Optional.of(
                StoreInventory.builder().store(store).ingredient(ingLow).currentStock(BigDecimal.valueOf(100)).build()
        ));
        when(storeInventoryRepository.findWithLockByStoreIdAndIngredientId(1L, 50L)).thenReturn(Optional.of(
                StoreInventory.builder().store(store).ingredient(ingHigh).currentStock(BigDecimal.valueOf(100)).build()
        ));

        inventoryService.deductStockForOrder(order);

        InOrder inOrder = inOrder(storeInventoryRepository);
        inOrder.verify(storeInventoryRepository).findWithLockByStoreIdAndIngredientId(1L, 5L);
        inOrder.verify(storeInventoryRepository).findWithLockByStoreIdAndIngredientId(1L, 50L);
    }

    @Test
    void testVnPayCallbackSanitizesRedirectAndGuardsRefundedPayment() throws Exception {
        // 1. Malicious vnp_TxnRef must be sanitized (no open redirect)
        when(vnPayService.verifyCallback(anyMap())).thenReturn(false);
        MockHttpServletResponse evilResp = new MockHttpServletResponse();
        paymentRestController.vnpayCallback(Map.of("vnp_TxnRef", "../../evil.com", "vnp_ResponseCode", "24"), evilResp);
        assertEquals("/orders/tracking/?payment=failed", evilResp.getRedirectedUrl());

        // 2. REFUNDED payment must never be overwritten back to PAID
        Order order = Order.builder().id(99L).orderCode("UTE-261204-0001")
                .status(OrderStatus.CONFIRMED).finalAmount(BigDecimal.valueOf(50000)).build();
        Payment refunded = Payment.builder().id(1L).order(order).status(PaymentStatus.REFUNDED).build();

        when(vnPayService.verifyCallback(anyMap())).thenReturn(true);
        when(orderService.getOrderByCode("UTE-261204-0001")).thenReturn(order);
        when(paymentRepository.findWithLockByOrderId(99L)).thenReturn(Optional.of(refunded));

        MockHttpServletResponse refundResp = new MockHttpServletResponse();
        paymentRestController.vnpayCallback(
                Map.of("vnp_TxnRef", "UTE-261204-0001", "vnp_ResponseCode", "00", "vnp_Amount", "5000000"),
                refundResp);
        assertEquals("/orders/tracking/UTE-261204-0001?payment=refunded", refundResp.getRedirectedUrl());
        assertEquals(PaymentStatus.REFUNDED, refunded.getStatus());
    }

    @Test
    void testRateLimiterReturnsRetryAfterMetadata() {
        RateLimiterService limiter = new RateLimiterService();
        RateLimiterService.AcquireResult first = limiter.tryAcquireWithMeta("ip:1.2.3.4", 1.0, 0.5);
        assertTrue(first.allowed());

        RateLimiterService.AcquireResult blocked = limiter.tryAcquireWithMeta("ip:1.2.3.4", 1.0, 0.5);
        assertFalse(blocked.allowed());
        assertEquals(0, blocked.remainingTokens());
        assertTrue(blocked.retryAfterSeconds() >= 1L);
    }

    @Test
    void testIdempotencyLongKeyNormalizesConsistentlyAcrossCheckMarkAndFail() {
        com.utecoffe.service.impl.IdempotencyServiceImpl svc = new com.utecoffe.service.impl.IdempotencyServiceImpl();
        String longKey = "user:test@utecoffe.vn|POST|/api/orders|" + "x".repeat(220);

        var first = svc.checkAndLock(longKey, "hash-1");
        assertEquals(com.utecoffe.service.IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED, first.getAction());

        svc.markSuccess(longKey, 200, "{\"ok\":true}");
        var replay = svc.checkAndLock(longKey, "hash-1");
        assertEquals(com.utecoffe.service.IdempotencyService.IdempotencyCheckResult.Action.CACHED, replay.getAction());
        assertEquals("{\"ok\":true}", replay.getResponsePayload());

        String longKey2 = "user:test@utecoffe.vn|POST|/api/orders|" + "y".repeat(220);
        assertEquals(com.utecoffe.service.IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED,
                svc.checkAndLock(longKey2, "hash-2").getAction());
        svc.markFailed(longKey2);
        assertEquals(com.utecoffe.service.IdempotencyService.IdempotencyCheckResult.Action.ACQUIRED,
                svc.checkAndLock(longKey2, "hash-2").getAction());
    }
}

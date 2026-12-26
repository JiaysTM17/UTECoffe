package com.utecoffe.service.impl;

import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import com.utecoffe.aspect.Auditable;
import com.utecoffe.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private OrderItemToppingRepository orderItemToppingRepository;

    @Autowired
    private OrderTrackingRepository orderTrackingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductSizeRepository productSizeRepository;

    @Autowired
    private ToppingRepository toppingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private UserCouponRepository userCouponRepository;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private com.utecoffe.service.LoyaltyService loyaltyService;

    @Autowired(required = false)
    private com.utecoffe.service.EmailService emailService;

    @Autowired(required = false)
    private RefundRepository refundRepository;

    private static final int MAX_QTY_PER_LINE = 50;
    private static final java.security.SecureRandom CODE_RANDOM = new java.security.SecureRandom();

    /** Generates UTE-YYMMDD-XXXX and retries on collision (10k codes/day space). */
    private String generateUniqueOrderCode() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        for (int attempt = 0; attempt < 20; attempt++) {
            String code = "UTE-" + dateStr + "-" + String.format("%04d", CODE_RANDOM.nextInt(10000));
            if (orderRepository.findByOrderCode(code).isEmpty()) {
                return code;
            }
        }
        // Fallback with wider entropy space
        return "UTE-" + dateStr + "-" + Long.toString(System.nanoTime() % 1_000_000_000L, 36).toUpperCase();
    }

    /**
     * Discount = percentage (capped by maxDiscountAmount) or fixed value,
     * rounded to whole VND and never exceeding the subtotal.
     */
    public static BigDecimal computeCouponDiscount(Coupon coupon, BigDecimal subtotal) {
        if (coupon == null || subtotal == null || subtotal.signum() <= 0 || coupon.getDiscountValue() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount;
        if (coupon.getDiscountType() == com.utecoffe.enums.DiscountType.PERCENTAGE) {
            BigDecimal pct = coupon.getDiscountValue().min(BigDecimal.valueOf(100)).max(BigDecimal.ZERO);
            discount = subtotal.multiply(pct).divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.HALF_UP);
            if (coupon.getMaxDiscountAmount() != null && coupon.getMaxDiscountAmount().signum() > 0
                    && discount.compareTo(coupon.getMaxDiscountAmount()) > 0) {
                discount = coupon.getMaxDiscountAmount();
            }
        } else {
            discount = coupon.getDiscountValue().max(BigDecimal.ZERO);
        }
        return discount.min(subtotal);
    }

    @Override
    @Transactional
    @Auditable(action = "CREATE_ORDER", entityName = "Order")
    public Order createOrder(OrderCreateRequest request, Long userId) {
        if (request == null || request.getStoreId() == null) {
            throw new IllegalArgumentException("Vui lòng chọn chi nhánh đặt hàng");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng trống, không thể tạo đơn hàng");
        }
        int totalOrderCups = 0;
        for (OrderCreateRequest.OrderItemRequest it : request.getItems()) {
            if (it == null || it.getProductId() == null) {
                throw new IllegalArgumentException("Sản phẩm trong đơn hàng không hợp lệ");
            }
            if (it.getQuantity() == null || it.getQuantity() < 1 || it.getQuantity() > MAX_QTY_PER_LINE) {
                throw new IllegalArgumentException("Số lượng mỗi món phải từ 1 đến " + MAX_QTY_PER_LINE);
            }
            totalOrderCups += it.getQuantity();
        }
        if (totalOrderCups > 200) {
            throw new IllegalArgumentException("Đơn hàng vượt quá giới hạn 200 phần tự động. Vui lòng liên hệ bộ phận Tiệc & Doanh Nghiệp (1900 2026).");
        }
        if (request.getRecipientPhone() != null && !request.getRecipientPhone().isBlank()) {
            String digitsOnly = request.getRecipientPhone().replaceAll("[\\s\\-\\.\\+()]", "");
            if (!digitsOnly.matches("^\\d{8,15}$")) {
                throw new IllegalArgumentException("Số điện thoại người nhận không hợp lệ");
            }
        }
        com.utecoffe.enums.OrderType resolvedOrderType = request.getOrderType() != null
                ? request.getOrderType()
                : com.utecoffe.enums.OrderType.TAKE_AWAY;
        com.utecoffe.enums.PaymentMethod resolvedPaymentMethod = request.getPaymentMethod() != null
                ? request.getPaymentMethod()
                : com.utecoffe.enums.PaymentMethod.COD;

        if (resolvedOrderType == com.utecoffe.enums.OrderType.DELIVERY
                && (request.getDeliveryAddress() == null || request.getDeliveryAddress().isBlank())) {
            throw new IllegalArgumentException("Đơn giao hàng bắt buộc phải có địa chỉ nhận");
        }

        Store store = storeRepository.findById(request.getStoreId())
                .orElseThrow(() -> new java.util.NoSuchElementException("Chi nhánh không tồn tại"));
        if (Boolean.FALSE.equals(store.getIsActive())) {
            throw new IllegalStateException("Chi nhánh " + store.getName() + " hiện đang tạm ngưng nhận đơn");
        }

        User user = (userId != null) ? userRepository.findById(userId).orElse(null) : null;

        String orderCode = generateUniqueOrderCode();

        BigDecimal subtotal = BigDecimal.ZERO;

        Order order = Order.builder()
                .orderCode(orderCode)
                .user(user)
                .store(store)
                .orderType(resolvedOrderType)
                .status(OrderStatus.PENDING)
                .deliveryAddress(request.getDeliveryAddress())
                .recipientName(request.getRecipientName())
                .recipientPhone(request.getRecipientPhone())
                .note(request.getNote())
                .subtotal(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .shippingFee(resolvedOrderType == com.utecoffe.enums.OrderType.DELIVERY ? BigDecimal.valueOf(15000) : BigDecimal.ZERO)
                .finalAmount(BigDecimal.ZERO)
                .build();

        Order savedOrder = orderRepository.save(order);

        // Batch-preload products, sizes, and toppings in 3 queries to eliminate N+1 inside the order item loop
        java.util.Set<Long> requestedProductIds = new java.util.LinkedHashSet<>();
        java.util.Set<Long> requestedSizeIds = new java.util.LinkedHashSet<>();
        java.util.Set<Long> requestedToppingIds = new java.util.LinkedHashSet<>();
        for (OrderCreateRequest.OrderItemRequest itemReq : request.getItems()) {
            requestedProductIds.add(itemReq.getProductId());
            if (itemReq.getProductSizeId() != null) {
                requestedSizeIds.add(itemReq.getProductSizeId());
            }
            if (itemReq.getToppingIds() != null) {
                for (Long tid : itemReq.getToppingIds()) {
                    if (tid != null) requestedToppingIds.add(tid);
                }
            }
        }
        java.util.Map<Long, Product> productMap = new java.util.HashMap<>();
        productRepository.findAllById(requestedProductIds).forEach(p -> productMap.put(p.getId(), p));
        java.util.Map<Long, ProductSize> sizeMap = new java.util.HashMap<>();
        if (!requestedSizeIds.isEmpty()) {
            productSizeRepository.findAllById(requestedSizeIds).forEach(s -> sizeMap.put(s.getId(), s));
        }
        java.util.Map<Long, Topping> toppingMap = new java.util.HashMap<>();
        if (!requestedToppingIds.isEmpty()) {
            toppingRepository.findAllById(requestedToppingIds).forEach(t -> toppingMap.put(t.getId(), t));
        }

        // Process items with strict product, size, and topping integrity checks
        for (OrderCreateRequest.OrderItemRequest itemReq : request.getItems()) {
            Product product = productMap.get(itemReq.getProductId());
            if (product == null) {
                product = productRepository.findById(itemReq.getProductId())
                        .orElseThrow(() -> new java.util.NoSuchElementException("Sản phẩm không tồn tại: " + itemReq.getProductId()));
            }

            if (Boolean.FALSE.equals(product.getIsAvailable())) {
                throw new IllegalStateException("Món '" + product.getName() + "' hiện đang tạm ngưng phục vụ");
            }
            if (product.getCategory() != null && Boolean.FALSE.equals(product.getCategory().getIsActive())) {
                throw new IllegalStateException("Danh mục của món '" + product.getName() + "' hiện đang tạm đóng");
            }

            ProductSize size = null;
            if (itemReq.getProductSizeId() != null) {
                size = sizeMap.get(itemReq.getProductSizeId());
                if (size == null) {
                    size = productSizeRepository.findById(itemReq.getProductSizeId())
                            .orElseThrow(() -> new IllegalArgumentException("Kích cỡ ly không tồn tại: " + itemReq.getProductSizeId()));
                }
                if (size.getProduct() != null && size.getProduct().getId() != null
                        && !size.getProduct().getId().equals(product.getId())) {
                    throw new IllegalArgumentException("Kích cỡ ly '" + size.getSizeName() + "' không thuộc sản phẩm '" + product.getName() + "'");
                }
            }

            BigDecimal unitPrice = product.getBasePrice() != null ? product.getBasePrice() : BigDecimal.ZERO;
            if (size != null && size.getExtraPrice() != null) {
                unitPrice = unitPrice.add(size.getExtraPrice().max(BigDecimal.ZERO));
            }

            BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity()));

            // Pre-validate and deduplicate toppings so OrderItem.subtotal is persisted accurately
            java.util.List<Topping> resolvedToppings = new java.util.ArrayList<>();
            if (itemReq.getToppingIds() != null && !itemReq.getToppingIds().isEmpty()) {
                java.util.Set<Long> uniqueToppingIds = new java.util.LinkedHashSet<>(itemReq.getToppingIds());
                for (Long toppingId : uniqueToppingIds) {
                    if (toppingId == null) continue;
                    Topping topping = toppingMap.get(toppingId);
                    if (topping == null) {
                        topping = toppingRepository.findById(toppingId)
                                .orElseThrow(() -> new IllegalArgumentException("Topping không tồn tại: " + toppingId));
                    }
                    if (Boolean.FALSE.equals(topping.getIsAvailable())) {
                        throw new IllegalStateException("Topping '" + topping.getName() + "' hiện đã tạm hết");
                    }
                    BigDecimal tPrice = topping.getPrice() != null ? topping.getPrice().max(BigDecimal.ZERO) : BigDecimal.ZERO;
                    itemSubtotal = itemSubtotal.add(tPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity())));
                    resolvedToppings.add(topping);
                }
            }

            int safeSugar = itemReq.getSugarLevel() != null
                    ? Math.max(0, Math.min(150, itemReq.getSugarLevel()))
                    : 100;
            int safeIce = itemReq.getIceLevel() != null
                    ? Math.max(0, Math.min(150, itemReq.getIceLevel()))
                    : 100;

            OrderItem orderItem = OrderItem.builder()
                    .order(savedOrder)
                    .product(product)
                    .productSize(size)
                    .unitPrice(unitPrice)
                    .quantity(itemReq.getQuantity())
                    .subtotal(itemSubtotal)
                    .sugarLevel(safeSugar)
                    .iceLevel(safeIce)
                    .note(itemReq.getNote())
                    .build();

            OrderItem savedItem = orderItemRepository.save(orderItem);

            for (Topping topping : resolvedToppings) {
                BigDecimal tPrice = topping.getPrice() != null ? topping.getPrice().max(BigDecimal.ZERO) : BigDecimal.ZERO;
                BigDecimal toppingSubtotal = tPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity()));
                OrderItemTopping itemTopping = OrderItemTopping.builder()
                        .orderItem(savedItem)
                        .topping(topping)
                        .unitPrice(tPrice)
                        .quantity(itemReq.getQuantity())
                        .subtotal(toppingSubtotal)
                        .build();
                orderItemToppingRepository.save(itemTopping);
            }

            subtotal = subtotal.add(itemSubtotal);
        }

        // Align shipping fee policy with Cart/Checkout: Delivery >= 150,000 VND gets Free Ship, else 15,000 VND
        if (resolvedOrderType == com.utecoffe.enums.OrderType.DELIVERY) {
            if (subtotal.compareTo(BigDecimal.valueOf(150_000)) >= 0 || subtotal.signum() == 0) {
                savedOrder.setShippingFee(BigDecimal.ZERO);
            } else {
                savedOrder.setShippingFee(BigDecimal.valueOf(15_000));
            }
        } else {
            savedOrder.setShippingFee(BigDecimal.ZERO);
        }

        // Coupon calculation & shipping privilege (with Pessimistic Row Lock against concurrent quota oversell)
        BigDecimal discount = BigDecimal.ZERO;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            String cleanCode = request.getCouponCode().trim().toUpperCase();
            Coupon coupon = couponRepository.findWithLockByCodeAndIsActiveTrue(cleanCode)
                    .or(() -> couponRepository.findByCodeAndIsActiveTrue(cleanCode))
                    .orElse(null);
            if (isCouponEligible(coupon, subtotal, LocalDateTime.now(), user != null ? user.getId() : null)) {
                if (cleanCode.startsWith("FREESHIP")) {
                    if (resolvedOrderType == com.utecoffe.enums.OrderType.DELIVERY) {
                        savedOrder.setShippingFee(BigDecimal.ZERO);
                    }
                    discount = BigDecimal.ZERO;
                } else {
                    discount = computeCouponDiscount(coupon, subtotal);
                }
                coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
                couponRepository.save(coupon);
                savedOrder.setAppliedCouponCode(coupon.getCode());

                if (user != null) {
                    Optional<UserCoupon> existingUc = userCouponRepository.findByUserIdAndCouponId(user.getId(), coupon.getId());
                    if (existingUc.isPresent()) {
                        UserCoupon uc = existingUc.get();
                        uc.setIsUsed(true);
                        uc.setUsedAt(LocalDateTime.now());
                        uc.setOrder(savedOrder);
                        userCouponRepository.save(uc);
                    } else {
                        UserCoupon userCoupon = UserCoupon.builder()
                                .user(user)
                                .coupon(coupon)
                                .order(savedOrder)
                                .isUsed(true)
                                .usedAt(LocalDateTime.now())
                                .build();
                        userCouponRepository.save(userCoupon);
                    }
                }
            } else if ("FREESHIP".equals(cleanCode) && subtotal.compareTo(BigDecimal.valueOf(50000)) >= 0) {
                savedOrder.setShippingFee(BigDecimal.ZERO);
            }
        }

        BigDecimal finalAmount = subtotal.subtract(discount).add(savedOrder.getShippingFee());
        if (finalAmount.compareTo(BigDecimal.ZERO) < 0) {
            finalAmount = BigDecimal.ZERO;
        }

        savedOrder.setSubtotal(subtotal);
        savedOrder.setDiscountAmount(discount);
        savedOrder.setFinalAmount(finalAmount);
        orderRepository.save(savedOrder);

        // Initial Payment record
        Payment payment = Payment.builder()
                .order(savedOrder)
                .paymentMethod(resolvedPaymentMethod)
                .status(PaymentStatus.UNPAID)
                .amount(finalAmount)
                .build();
        paymentRepository.save(payment);

        // Initial Tracking record with stock availability check
        boolean stockAvailable = true;
        try {
            stockAvailable = inventoryService.verifyStockForOrder(savedOrder);
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(OrderServiceImpl.class)
                    .warn("Stock availability check deferred for order {}: {}", savedOrder.getOrderCode(), ex.getMessage());
        }

        OrderTracking tracking = OrderTracking.builder()
                .order(savedOrder)
                .status(OrderStatus.PENDING)
                .message(stockAvailable ? "Đơn hàng đã được tạo thành công và chuyển đến quầy Barista" : "Đơn hàng đã ghi nhận, đang kiểm tra tồn kho nguyên liệu")
                .build();
        orderTrackingRepository.save(tracking);

        // Async email confirmation dispatch
        if (emailService != null) {
            emailService.sendOrderReceipt(savedOrder);
        }

        return savedOrder;
    }

    @Override
    public Order getOrderByCode(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new java.util.NoSuchElementException("Không tìm thấy đơn hàng: " + orderCode));
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        hydrateOrderItemToppings(items);
        order.setItems(items);
        paymentRepository.findByOrderId(order.getId()).ifPresent(p -> {
            if (p.getPaymentMethod() != null) {
                order.setPaymentMethod(p.getPaymentMethod().name());
            }
        });
        return order;
    }

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new java.util.NoSuchElementException("Không tìm thấy đơn hàng: " + id));
    }

    private Order getLockedOrderById(Long id) {
        return orderRepository.findWithLockById(id)
                .or(() -> orderRepository.findById(id))
                .orElseThrow(() -> new java.util.NoSuchElementException("Không tìm thấy đơn hàng: " + id));
    }

    @Override
    public List<Order> getUserOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public List<Order> getKdsOrdersForStore(Long storeId) {
        List<OrderStatus> kdsStatuses = Arrays.asList(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING);
        return hydrateKdsOrderItems(orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(storeId, kdsStatuses));
    }

    @Override
    public List<Order> getKdsOrdersForAllStores() {
        List<OrderStatus> kdsStatuses = Arrays.asList(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PREPARING);
        return hydrateKdsOrderItems(orderRepository.findByStatusInOrderByCreatedAtAsc(kdsStatuses));
    }

    private List<Order> hydrateKdsOrderItems(List<Order> orders) {
        if (orders == null || orders.isEmpty() || orderItemRepository == null) {
            return orders != null ? orders : Collections.emptyList();
        }
        List<Long> orderIds = orders.stream()
                .map(Order::getId)
                .filter(Objects::nonNull)
                .toList();
        if (orderIds.isEmpty()) {
            return orders;
        }
        List<OrderItem> allItems = orderItemRepository.findByOrderIdIn(orderIds);
        if (allItems == null || allItems.isEmpty()) {
            return orders;
        }
        hydrateOrderItemToppings(allItems);
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        for (OrderItem oi : allItems) {
            if (oi != null && oi.getOrder() != null && oi.getOrder().getId() != null) {
                itemsByOrder.computeIfAbsent(oi.getOrder().getId(), k -> new ArrayList<>()).add(oi);
            }
        }
        for (Order ord : orders) {
            if (ord != null && ord.getId() != null) {
                ord.setItems(itemsByOrder.getOrDefault(ord.getId(), Collections.emptyList()));
            }
        }
        return orders;
    }

    private void hydrateOrderItemToppings(List<OrderItem> items) {
        if (items == null || items.isEmpty() || orderItemToppingRepository == null) {
            return;
        }
        List<Long> itemIds = items.stream()
                .filter(Objects::nonNull)
                .map(OrderItem::getId)
                .filter(Objects::nonNull)
                .toList();
        if (itemIds.isEmpty()) {
            return;
        }
        List<OrderItemTopping> allToppings = orderItemToppingRepository.findByOrderItemIdInWithTopping(itemIds);
        if (allToppings == null || allToppings.isEmpty()) {
            return;
        }
        Map<Long, List<OrderItemTopping>> byItemId = new HashMap<>();
        for (OrderItemTopping oit : allToppings) {
            if (oit != null && oit.getOrderItem() != null && oit.getOrderItem().getId() != null) {
                byItemId.computeIfAbsent(oit.getOrderItem().getId(), k -> new ArrayList<>()).add(oit);
            }
        }
        for (OrderItem oi : items) {
            if (oi != null && oi.getId() != null) {
                oi.setToppings(byItemId.getOrDefault(oi.getId(), Collections.emptyList()));
            }
        }
    }

    private boolean isCouponEligible(Coupon coupon, BigDecimal subtotal, LocalDateTime now, Long userId) {
        if (coupon == null || !Boolean.TRUE.equals(coupon.getIsActive())) {
            return false;
        }
        if (coupon.getStartDate() != null && now.isBefore(coupon.getStartDate())) {
            return false;
        }
        if (coupon.getEndDate() != null && now.isAfter(coupon.getEndDate())) {
            return false;
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() != null
                && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            return false;
        }
        if (coupon.getMinOrderValue() != null && subtotal.compareTo(coupon.getMinOrderValue()) < 0) {
            return false;
        }

        // Special check: UTE2026 is strictly for first order only
        if ("UTE2026".equalsIgnoreCase(coupon.getCode())) {
            if (userId == null) {
                return false; // welcome voucher requires a registered account
            }
            List<Order> priorOrders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
            // Cancelled orders do not count as "purchases"; the order currently being created is still PENDING with zero subtotal
            boolean hasRealPurchase = priorOrders != null && priorOrders.stream()
                    .anyMatch(o -> o.getStatus() != OrderStatus.CANCELLED
                            && o.getSubtotal() != null && o.getSubtotal().signum() > 0);
            if (hasRealPurchase) {
                return false;
            }
        }

        // Loyalty tier gate for VIP/Tier-exclusive vouchers (DIAMOND_*, GOLD_*, VIP_*, SILVER_*)
        String upperCode = coupon.getCode() != null ? coupon.getCode().toUpperCase() : "";
        if (upperCode.startsWith("DIAMOND") || upperCode.startsWith("GOLD") || upperCode.startsWith("VIP_") || upperCode.startsWith("SILVER")) {
            if (userId == null || loyaltyService == null) {
                return false;
            }
            LoyaltyCard card = loyaltyService.getCardByUserId(userId);
            com.utecoffe.enums.LoyaltyTier tier = (card != null && card.getTier() != null)
                    ? card.getTier()
                    : com.utecoffe.enums.LoyaltyTier.BRONZE;
            int rank = switch (tier) {
                case DIAMOND -> 4;
                case GOLD -> 3;
                case SILVER -> 2;
                default -> 1;
            };
            if (upperCode.startsWith("DIAMOND") && rank < 4) return false;
            if ((upperCode.startsWith("GOLD") || upperCode.startsWith("VIP_")) && rank < 3) return false;
            if (upperCode.startsWith("SILVER") && rank < 2) return false;
        }

        // Per-user limit enforcement (default: 1 use per customer account)
        if (userId != null && coupon.getId() != null) {
            long usedByUser = userCouponRepository.countByUserIdAndCouponIdAndIsUsedTrue(userId, coupon.getId());
            if (usedByUser >= 1) {
                return false;
            }
        }
        return true;
    }

    @Override
    @Transactional
    @Auditable(action = "UPDATE_ORDER_STATUS", entityName = "Order")
    public Order updateOrderStatus(Long orderId, OrderStatus newStatus, String note) {
        Order order = getLockedOrderById(orderId);
        OrderStatus currentStatus = order.getStatus();

        if (currentStatus == newStatus) {
            return order; // No-op if status is unchanged
        }

        // Validate state transitions and channel-specific rules
        if (!isValidStatusTransition(currentStatus, newStatus)) {
            throw new IllegalStateException("Không thể chuyển trạng thái đơn hàng từ " + currentStatus + " sang " + newStatus);
        }
        if (newStatus == OrderStatus.DELIVERING
                && order.getOrderType() != null
                && order.getOrderType() != com.utecoffe.enums.OrderType.DELIVERY) {
            throw new IllegalStateException("Đơn hàng " + order.getOrderType() + " phục vụ tại quầy/tại bàn không thể chuyển sang trạng thái Đang giao hàng");
        }

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.CANCELLED && note != null && !note.isBlank()) {
            String trimmedReason = note.trim();
            order.setCancelReason(trimmedReason.length() > 250 ? trimmedReason.substring(0, 250) : trimmedReason);
        }
        Order updated = orderRepository.save(order);

        // If order moves to PREPARING, deduct ingredients BOM
        if (newStatus == OrderStatus.PREPARING) {
            inventoryService.deductStockForOrder(order);
        }

        // If order is COMPLETED, mark COD/counter payment as PAID & accumulate UTEClub loyalty points
        if (newStatus == OrderStatus.COMPLETED) {
            if (paymentRepository != null && order.getId() != null) {
                paymentRepository.findByOrderId(order.getId()).ifPresent(p -> {
                    if (p.getStatus() == PaymentStatus.UNPAID) {
                        p.setStatus(PaymentStatus.PAID);
                        p.setPaymentTime(LocalDateTime.now());
                        paymentRepository.save(p);
                    }
                });
            }
            loyaltyService.accumulatePointsForOrder(order);
        }

        // If order is CANCELLED, restore ingredients, reverse loyalty points, restore coupon, and reconcile Payment/Refund
        if (newStatus == OrderStatus.CANCELLED) {
            if (inventoryService != null) {
                inventoryService.restoreStockForOrder(order);
            }
            if (loyaltyService != null) {
                loyaltyService.reversePointsForOrder(order);
            }

            if (paymentRepository != null && order.getId() != null) {
                paymentRepository.findByOrderId(order.getId()).ifPresent(p -> {
                    if (p.getStatus() == PaymentStatus.PAID) {
                        p.setStatus(PaymentStatus.REFUNDED);
                        paymentRepository.save(p);
                        if (refundRepository != null && (p.getId() == null || !refundRepository.existsByPaymentId(p.getId()))) {
                            Refund refund = Refund.builder()
                                    .payment(p)
                                    .refundCode("REF-" + (order.getOrderCode() != null ? order.getOrderCode() : order.getId()))
                                    .amount(p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO)
                                    .reason(note != null && !note.isBlank() ? note : "Hoàn tiền tự động do hủy đơn đã thanh toán")
                                    .status("PENDING")
                                    .build();
                            refundRepository.save(refund);
                        }
                    } else if (p.getStatus() == PaymentStatus.UNPAID) {
                        p.setStatus(PaymentStatus.FAILED);
                        paymentRepository.save(p);
                    }
                });
            }

            boolean restoredViaUserCoupon = false;
            if (order.getUser() != null && userCouponRepository != null) {
                List<UserCoupon> userCoupons = userCouponRepository.findByUserId(order.getUser().getId());
                for (UserCoupon uc : userCoupons) {
                    if (uc.getOrder() != null && uc.getOrder().getId().equals(order.getId()) && Boolean.TRUE.equals(uc.getIsUsed())) {
                        uc.setIsUsed(false);
                        uc.setUsedAt(null);
                        userCouponRepository.save(uc);

                        Coupon rawC = uc.getCoupon();
                        Coupon lockedC = (rawC != null && rawC.getCode() != null)
                                ? couponRepository.findWithLockByCodeAndIsActiveTrue(rawC.getCode()).orElse(rawC)
                                : rawC;
                        if (lockedC != null && lockedC.getUsedCount() != null && lockedC.getUsedCount() > 0) {
                            lockedC.setUsedCount(lockedC.getUsedCount() - 1);
                            couponRepository.save(lockedC);
                        }
                        restoredViaUserCoupon = true;
                    }
                }
            }
            // Restore coupon quota for cancelled guest orders (where UserCoupon does not exist)
            if (!restoredViaUserCoupon && order.getAppliedCouponCode() != null && !order.getAppliedCouponCode().isBlank()) {
                String appliedCode = order.getAppliedCouponCode().trim().toUpperCase();
                couponRepository.findWithLockByCodeAndIsActiveTrue(appliedCode)
                        .or(() -> couponRepository.findByCode(appliedCode))
                        .ifPresent(lockedC -> {
                            if (lockedC.getUsedCount() != null && lockedC.getUsedCount() > 0) {
                                lockedC.setUsedCount(lockedC.getUsedCount() - 1);
                                couponRepository.save(lockedC);
                            }
                        });
                order.setAppliedCouponCode(null);
                orderRepository.save(order);
            }
        }

        String defaultMsg = switch (newStatus) {
            case CONFIRMED -> "Barista đã xác nhận đơn hàng và chuẩn bị nguyên liệu";
            case PREPARING -> "Thức uống đang được nghệ nhân Barista tỉ mỉ pha chế";
            case READY -> "Thức uống đã sẵn sàng tại quầy đón khách";
            case DELIVERING -> "Shipper đang giao thức uống đến tận tay bạn";
            case COMPLETED -> "Đơn hàng đã hoàn thành. Chúc bạn thưởng thức trọn vẹn hương vị UTECoffe!";
            case CANCELLED -> "Đơn hàng đã được hủy thành công";
            default -> "Đơn hàng đang được hệ thống xử lý";
        };

        OrderTracking tracking = OrderTracking.builder()
                .order(order)
                .status(newStatus)
                .message(note != null && !note.isBlank() ? note : defaultMsg)
                .build();
        orderTrackingRepository.save(tracking);

        return updated;
    }

    @Override
    @Transactional
    @Auditable(action = "CANCEL_ORDER", entityName = "Order")
    public Order cancelOrder(Long orderId, Long userId, String reason) {
        Order order = getLockedOrderById(orderId);

        // Strict bidirectional ownership check: prevent anonymous/unauthorized callers from cancelling a member's order
        if (order.getUser() != null) {
            if (userId == null || !order.getUser().getId().equals(userId)) {
                throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này");
            }
        } else if (userId != null) {
            throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này");
        }

        // Customer can only cancel when order is still in PENDING status
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Đơn hàng đã được xác nhận hoặc đang pha chế, không thể tự hủy. Vui lòng liên hệ hotline 1900 2026.");
        }

        String cancelReason = (reason != null && !reason.isBlank()) ? reason : "Khách hàng yêu cầu hủy đơn hàng";
        return updateOrderStatus(orderId, OrderStatus.CANCELLED, cancelReason);
    }

    @Override
    @Transactional
    public int autoExpireStaleUnpaidOrders(int maxAgeMinutes) {
        int safeMinutes = Math.max(15, maxAgeMinutes);
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(safeMinutes);
        if (paymentRepository == null) {
            return 0;
        }
        List<Order> candidates = orderRepository.findStalePendingOrders(OrderStatus.PENDING, cutoff);
        if (candidates == null || candidates.isEmpty()) {
            return 0;
        }
        List<Long> candidateIds = candidates.stream()
                .filter(o -> o != null && o.getId() != null && o.getStatus() == OrderStatus.PENDING
                        && o.getCreatedAt() != null && o.getCreatedAt().isBefore(cutoff))
                .map(Order::getId)
                .toList();
        if (candidateIds.isEmpty()) {
            return 0;
        }
        java.util.Map<Long, Payment> paymentByOrderId = new java.util.HashMap<>();
        List<Payment> batchPayments = paymentRepository.findByOrderIdIn(candidateIds);
        if (batchPayments != null) {
            for (Payment p : batchPayments) {
                if (p != null && p.getOrder() != null && p.getOrder().getId() != null) {
                    paymentByOrderId.put(p.getOrder().getId(), p);
                }
            }
        }
        int expired = 0;
        for (Order o : candidates) {
            if (o == null || o.getId() == null || o.getStatus() != OrderStatus.PENDING) continue;
            if (o.getCreatedAt() == null || !o.getCreatedAt().isBefore(cutoff)) continue;

            Payment p = paymentByOrderId.get(o.getId());
            if (p == null) {
                p = paymentRepository.findByOrderId(o.getId()).orElse(null);
            }
            if (p != null) {
                boolean isElectronicGateway = p.getPaymentMethod() != null
                        && p.getPaymentMethod() != com.utecoffe.enums.PaymentMethod.COD;
                if (isElectronicGateway && p.getStatus() == PaymentStatus.UNPAID) {
                    updateOrderStatus(o.getId(), OrderStatus.CANCELLED,
                            "Tự động hủy đơn thanh toán trực tuyến quá hạn " + safeMinutes + " phút chưa tất toán (giải phóng voucher)");
                    expired++;
                }
            }
        }
        return expired;
    }

    private boolean isValidStatusTransition(OrderStatus from, OrderStatus to) {
        if (from == null || to == null) return false;

        return switch (from) {
            case PENDING -> (to == OrderStatus.CONFIRMED || to == OrderStatus.PREPARING || to == OrderStatus.CANCELLED);
            case CONFIRMED -> (to == OrderStatus.PREPARING || to == OrderStatus.CANCELLED);
            case PREPARING -> (to == OrderStatus.READY || to == OrderStatus.DELIVERING || to == OrderStatus.COMPLETED || to == OrderStatus.CANCELLED);
            case READY -> (to == OrderStatus.DELIVERING || to == OrderStatus.COMPLETED || to == OrderStatus.CANCELLED);
            case DELIVERING -> (to == OrderStatus.COMPLETED || to == OrderStatus.CANCELLED);
            case COMPLETED, CANCELLED -> false; // Terminal states
        };
    }
}

package com.utecoffe.controller.mvc;

import com.utecoffe.dto.cart.CartItemViewDto;
import com.utecoffe.dto.cart.CartViewDto;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.response.CouponKnapsackResultDto;
import com.utecoffe.dto.response.CrossSellRecommendationDto;
import com.utecoffe.entity.*;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.PaymentMethod;
import com.utecoffe.repository.CouponRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.ProductSizeRepository;
import com.utecoffe.repository.ToppingRepository;
import com.utecoffe.repository.UserCouponRepository;
import com.utecoffe.service.*;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@Controller
public class CartController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CartController.class);
    private static final String CART_SESSION_KEY = "SESSION_CART";
    private final AtomicLong itemIdGenerator = new AtomicLong(1000);

    @Autowired
    private StoreService storeService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private UserCouponRepository userCouponRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductSizeRepository productSizeRepository;

    @Autowired
    private ToppingRepository toppingRepository;

    @Autowired
    private CouponOptimizationService couponOptimizationService;

    @Autowired
    private MarketBasketAnalysisService marketBasketAnalysisService;

    @Autowired
    private VietQrService vietQrService;

    @Autowired
    private VnPayService vnPayService;

    @Autowired
    private MoMoPaymentService moMoPaymentService;

    @Autowired
    private AuthService authService;

    @Autowired
    private OrderNotificationService notificationService;

    private CartViewDto getOrCreateCart(HttpSession session) {
        CartViewDto cart = (CartViewDto) session.getAttribute(CART_SESSION_KEY);
        if (cart == null) {
            cart = new CartViewDto();
            session.setAttribute(CART_SESSION_KEY, cart);
        }
        return cart;
    }

    private void recalculateCart(CartViewDto cart) {
        if (cart == null) return;

        BigDecimal subtotal = BigDecimal.ZERO;
        if (cart.getItems() != null) {
            for (CartItemViewDto item : cart.getItems()) {
                if (item.getUnitPrice() != null && item.getQuantity() != null) {
                    BigDecimal itemSubtotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                    item.setSubtotal(itemSubtotal);
                    subtotal = subtotal.add(itemSubtotal);
                }
            }
        }
        cart.setTotalAmount(subtotal);

        // Free shipping rule: orders >= 150,000 VND get free shipping (otherwise 15,000 VND)
        if (subtotal.compareTo(BigDecimal.valueOf(150000)) >= 0 || subtotal.compareTo(BigDecimal.ZERO) == 0) {
            cart.setShippingFee(BigDecimal.ZERO);
        } else {
            cart.setShippingFee(BigDecimal.valueOf(15000));
        }

        // 0/1 Knapsack Coupon Optimization
        if (couponOptimizationService != null) {
            List<String> userVouchers = List.of("UTE2026", "FREESHIP", "VIP_COFFEE_30", "WELCOME10");
            try {
                CouponKnapsackResultDto optimal = couponOptimizationService.findOptimalCouponCombination(subtotal, userVouchers);
                cart.setOptimalCoupon(optimal);
            } catch (Exception ex) {
                log.warn("Coupon knapsack optimization fallback: {}", ex.getMessage());
            }
        }

        // Apply selected voucher from Database or Fallback Rules
        BigDecimal discount = BigDecimal.ZERO;
        if (cart.getCouponCode() != null && !cart.getCouponCode().isBlank() && subtotal.signum() > 0) {
            String code = cart.getCouponCode().trim().toUpperCase();
            Optional<Coupon> optCoupon = (couponRepository != null)
                    ? couponRepository.findByCodeAndIsActiveTrue(code)
                    : Optional.empty();
            if (optCoupon.isPresent()) {
                Coupon coupon = optCoupon.get();
                LocalDateTime now = LocalDateTime.now();
                boolean validDate = (coupon.getStartDate() == null || !now.isBefore(coupon.getStartDate()))
                        && (coupon.getEndDate() == null || !now.isAfter(coupon.getEndDate()));
                boolean validMin = (coupon.getMinOrderValue() == null || subtotal.compareTo(coupon.getMinOrderValue()) >= 0);
                boolean validQuota = (coupon.getUsageLimit() == null || coupon.getUsedCount() == null
                        || coupon.getUsedCount() < coupon.getUsageLimit());

                if (validDate && validMin && validQuota) {
                    if (code.startsWith("FREESHIP")) {
                        cart.setShippingFee(BigDecimal.ZERO);
                        discount = BigDecimal.ZERO;
                    } else {
                        discount = com.utecoffe.service.impl.OrderServiceImpl.computeCouponDiscount(coupon, subtotal);
                    }
                }
            } else if ("UTE2026".equals(code)) {
                // 20% discount up to 50,000 VND
                discount = subtotal.multiply(BigDecimal.valueOf(0.20)).setScale(0, RoundingMode.HALF_UP);
                if (discount.compareTo(BigDecimal.valueOf(50000)) > 0) {
                    discount = BigDecimal.valueOf(50000);
                }
                discount = discount.min(subtotal);
            } else if ("FREESHIP".equals(code) && subtotal.compareTo(BigDecimal.valueOf(50000)) >= 0) {
                cart.setShippingFee(BigDecimal.ZERO);
                discount = BigDecimal.ZERO;
            }
        }
        BigDecimal cappedDiscount = discount.min(subtotal).max(BigDecimal.ZERO);
        cart.setDiscountAmount(cappedDiscount);

        // Apriori Market Basket Analysis Recommendations
        if (marketBasketAnalysisService != null
                && cart.getItems() != null && !cart.getItems().isEmpty()
                && cart.getItems().get(0) != null && cart.getItems().get(0).getProduct() != null) {
            try {
                Long firstProductId = cart.getItems().get(0).getProduct().getId();
                List<CrossSellRecommendationDto> recommendations =
                        marketBasketAnalysisService.getRecommendationsForProduct(firstProductId, 3);
                cart.setPairingRecommendations(recommendations);
            } catch (Exception ex) {
                log.warn("Market basket recommendation fallback: {}", ex.getMessage());
            }
        }

        BigDecimal finalAmount = subtotal.subtract(cappedDiscount).add(cart.getShippingFee());
        if (finalAmount.compareTo(BigDecimal.ZERO) < 0) {
            finalAmount = BigDecimal.ZERO;
        }
        cart.setFinalAmount(finalAmount);
    }

    private void seedDefaultItemIfEmpty(CartViewDto cart) {
        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            List<Product> products = productRepository.findByIsAvailableTrue();
            if (products == null || products.isEmpty()) {
                products = productRepository.findAll();
            }
            if (products != null && !products.isEmpty()) {
                Product defaultProduct = products.get(0);
                ProductSize matchedSize = null;
                if (productSizeRepository != null && defaultProduct.getId() != null) {
                    List<ProductSize> sizes = productSizeRepository.findByProductId(defaultProduct.getId());
                    if (sizes != null && !sizes.isEmpty()) {
                        matchedSize = sizes.stream()
                                .filter(s -> s.getSizeName() != null && s.getSizeName().trim().toUpperCase().startsWith("M"))
                                .findFirst()
                                .orElse(sizes.get(0));
                    }
                }
                ProductSize defaultSize = matchedSize != null ? matchedSize : ProductSize.builder()
                        .product(defaultProduct)
                        .sizeName("S (Tiêu chuẩn)")
                        .extraPrice(BigDecimal.ZERO)
                        .build();

                BigDecimal extra = defaultSize.getExtraPrice() != null ? defaultSize.getExtraPrice() : BigDecimal.ZERO;
                BigDecimal unitPrice = defaultProduct.getBasePrice().add(extra);
                CartItemViewDto defaultItem = CartItemViewDto.builder()
                        .id(itemIdGenerator.incrementAndGet())
                        .product(defaultProduct)
                        .productSize(defaultSize)
                        .quantity(1)
                        .sugarLevel(100)
                        .iceLevel(100)
                        .unitPrice(unitPrice)
                        .subtotal(unitPrice)
                        .build();

                if (cart.getItems() == null) {
                    cart.setItems(new ArrayList<>());
                }
                cart.getItems().add(defaultItem);
            }
        }
    }

    private boolean hasCompletedOrActiveOrders(Long userId) {
        if (userId == null) return false;
        if (orderRepository.existsByUserIdAndStatusNotAndSubtotalGreaterThan(
                userId, com.utecoffe.enums.OrderStatus.CANCELLED, BigDecimal.ZERO)) {
            return true;
        }
        List<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return orders != null && orders.stream()
                .anyMatch(o -> o.getStatus() != com.utecoffe.enums.OrderStatus.CANCELLED
                        && o.getSubtotal() != null && o.getSubtotal().signum() > 0);
    }

    @GetMapping("/cart")
    public String cart(
            @RequestParam(name = "applyVoucher", required = false) String applyVoucherParam,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model) {
        CartViewDto cart = getOrCreateCart(session);
        if (applyVoucherParam != null && !applyVoucherParam.isBlank()) {
            cart.setCouponCode(applyVoucherParam.trim().toUpperCase());
        }
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);
        model.addAttribute("cart", cart);

        boolean isNewUser = true;
        List<UserCoupon> userCoupons = Collections.emptyList();
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) {
                if (hasCompletedOrActiveOrders(user.getId())) {
                    isNewUser = false;
                }
                final boolean eligibleForWelcome = isNewUser;
                userCoupons = userCouponRepository.findByUserIdAndIsUsedFalse(user.getId()).stream()
                        .filter(uc -> uc != null && uc.getCoupon() != null
                                && (eligibleForWelcome || !"UTE2026".equalsIgnoreCase(uc.getCoupon().getCode())))
                        .toList();
            }
        }
        boolean hasFreeshipInWallet = userCoupons.stream()
                .anyMatch(uc -> uc.getCoupon() != null && "FREESHIP".equalsIgnoreCase(uc.getCoupon().getCode()));
        model.addAttribute("isNewUser", isNewUser);
        model.addAttribute("hasFreeshipInWallet", hasFreeshipInWallet);
        model.addAttribute("userCoupons", userCoupons);
        return "customer/cart";
    }

    public ResponseEntity<Map<String, Object>> addToCart(
            Long productId,
            String size,
            Object sugarParam,
            Object iceParam,
            Integer quantity,
            List<Long> toppingIds,
            String note,
            HttpSession session) {
        return addToCart(productId, size, sugarParam, iceParam, quantity, toppingIds, null, null, null, note, session);
    }

    @PostMapping("/cart/add")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addToCart(
            @RequestParam("productId") Long productId,
            @RequestParam(name = "size", defaultValue = "M") String size,
            @RequestParam(name = "sugar", defaultValue = "100") Object sugarParam,
            @RequestParam(name = "ice", defaultValue = "100") Object iceParam,
            @RequestParam(name = "quantity", defaultValue = "1") Integer quantity,
            @RequestParam(name = "toppingIds", required = false) List<Long> toppingIds,
            @RequestParam(name = "milk", required = false) String milk,
            @RequestParam(name = "pastryServe", required = false) String pastryServe,
            @RequestParam(name = "customToppings", required = false) String customToppings,
            @RequestParam(name = "note", required = false) String note,
            HttpSession session) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại: " + productId));
        if (Boolean.FALSE.equals(product.getIsAvailable())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Món '" + product.getName() + "' hiện đang tạm hết hàng"));
        }

        CartViewDto cart = getOrCreateCart(session);
        if (cart.getItems() == null) {
            cart.setItems(new ArrayList<>());
        }

        Integer sugar = 100;
        if (sugarParam != null) {
            String s = sugarParam.toString().replaceAll("[^0-9]", "");
            if (!s.isEmpty()) {
                try { sugar = Integer.parseInt(s); } catch (Exception ignored) {}
            }
        }

        Integer ice = 100;
        if (iceParam != null) {
            String s = iceParam.toString();
            if ("HOT".equalsIgnoreCase(s.trim())) {
                ice = 0;
            } else {
                String digits = s.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    try { ice = Integer.parseInt(digits); } catch (Exception ignored) {}
                }
            }
        }

        int finalQty = (quantity != null && quantity > 0) ? Math.min(quantity, 50) : 1;

        String normalizedSizeKey = (size != null && !size.isBlank()) ? size.trim().toUpperCase() : "S";
        boolean isTeaCategory = product.getCategory() != null
                && ("tra-thuong-hang".equalsIgnoreCase(product.getCategory().getSlug())
                || Long.valueOf(2L).equals(product.getCategory().getId()));
        boolean isPastryCategory = product.getCategory() != null
                && ("banh-ngot-thu-cong".equalsIgnoreCase(product.getCategory().getSlug())
                || Long.valueOf(3L).equals(product.getCategory().getId()));

        ProductSize matchedDbSize = null;
        if (productSizeRepository != null) {
            List<ProductSize> dbSizes = productSizeRepository.findByProductId(productId);
            if (dbSizes != null) {
                for (ProductSize ps : dbSizes) {
                    if (ps.getSizeName() != null && ps.getSizeName().trim().equalsIgnoreCase(normalizedSizeKey)) {
                        matchedDbSize = ps;
                        break;
                    }
                }
                if (matchedDbSize == null) {
                    for (ProductSize ps : dbSizes) {
                        String sn = ps.getSizeName() != null ? ps.getSizeName().trim().toUpperCase() : "";
                        if (!sn.isEmpty() && !sn.contains("REGULAR") && sn.startsWith(normalizedSizeKey)) {
                            matchedDbSize = ps;
                            break;
                        }
                    }
                }
            }
        }

        BigDecimal defaultExtra;
        if (isPastryCategory) {
            defaultExtra = "4".equals(normalizedSizeKey) ? BigDecimal.valueOf(90000)
                    : "2".equals(normalizedSizeKey) ? BigDecimal.valueOf(35000) : BigDecimal.ZERO;
        } else if (isTeaCategory) {
            defaultExtra = "L".equals(normalizedSizeKey) ? BigDecimal.valueOf(10000) : BigDecimal.ZERO;
        } else {
            defaultExtra = "L".equals(normalizedSizeKey) ? BigDecimal.valueOf(18000)
                    : "M".equals(normalizedSizeKey) ? BigDecimal.valueOf(10000) : BigDecimal.ZERO;
        }

        BigDecimal extraSize = matchedDbSize != null && matchedDbSize.getExtraPrice() != null
                ? matchedDbSize.getExtraPrice()
                : defaultExtra;

        ProductSize productSize = matchedDbSize != null ? matchedDbSize
                : (productSizeRepository != null
                        ? productSizeRepository.save(ProductSize.builder()
                                .product(product)
                                .sizeName(normalizedSizeKey)
                                .extraPrice(extraSize)
                                .build())
                        : ProductSize.builder()
                                .product(product)
                                .sizeName(normalizedSizeKey)
                                .extraPrice(extraSize)
                                .build());

        BigDecimal unitPrice = product.getBasePrice().add(extraSize);
        List<Long> resolvedToppingIds = new ArrayList<>();
        if (toppingIds != null) {
            resolvedToppingIds.addAll(toppingIds);
        }

        Map<String, String> customCodeToToppingName = Map.ofEntries(
                Map.entry("oat", "Sữa Yến Mạch Oatly"),
                Map.entry("almond", "Sữa Hạnh Nhân"),
                Map.entry("cheese", "Kem Cheese Macchiato"),
                Map.entry("jelly", "Thạch Cà Phê"),
                Map.entry("pearl", "Trân Châu Trắng"),
                Map.entry("shot", "Extra Double Shot"),
                Map.entry("golden-pearl", "Trân Châu Oolong"),
                Map.entry("aloe", "Thạch Nha Đam"),
                Map.entry("lotus-seed", "Hạt Sen Tây Hồ"),
                Map.entry("jasmine-jelly", "Thạch Hoa Nhài"),
                Map.entry("choco-sauce", "Sốt Socola Bỉ"),
                Map.entry("berry-jam", "Mứt Dâu Rừng"),
                Map.entry("whipping-cream", "Kem Tươi Whipping"),
                Map.entry("gelato-scoop", "Viên Gelato Vani")
        );
        List<String> optionKeys = new ArrayList<>();
        if (milk != null && !milk.isBlank()) {
            String mKey = milk.trim().toLowerCase();
            if (customCodeToToppingName.containsKey(mKey)) optionKeys.add(mKey);
        }
        if (customToppings != null && !customToppings.isBlank()) {
            for (String rawKey : customToppings.split(",")) {
                String k = rawKey != null ? rawKey.trim().toLowerCase() : "";
                if (customCodeToToppingName.containsKey(k)) optionKeys.add(k);
            }
        }
        for (String ok : optionKeys) {
            String tName = customCodeToToppingName.get(ok);
            if (tName != null && toppingRepository != null) {
                toppingRepository.findFirstByNameIgnoreCase(tName).ifPresent(t -> {
                    if (t.getId() != null) resolvedToppingIds.add(t.getId());
                });
            }
        }

        StringBuilder noteParts = new StringBuilder();
        if (note != null && !note.isBlank()) noteParts.append(note.trim());
        if (pastryServe != null && !pastryServe.isBlank()) {
            String serveLabel = "hot".equalsIgnoreCase(pastryServe) ? "Làm nóng giòn"
                    : "cold".equalsIgnoreCase(pastryServe) ? "Dùng lạnh tủ mát" : "Nhiệt độ phòng";
            if (!noteParts.isEmpty()) noteParts.append(" • ");
            noteParts.append(serveLabel);
        }
        note = noteParts.toString();

        List<Long> cleanToppingIds = new ArrayList<>();
        List<String> toppingNames = new ArrayList<>();
        if (!resolvedToppingIds.isEmpty()) {
            Set<Long> uniqueIds = new LinkedHashSet<>();
            for (Long tid : resolvedToppingIds) {
                if (tid != null) uniqueIds.add(tid);
            }
            if (!uniqueIds.isEmpty()) {
                Map<Long, Topping> toppingMap = new LinkedHashMap<>();
                toppingRepository.findAllById(uniqueIds).forEach(t -> {
                    if (t != null && t.getId() != null) {
                        toppingMap.put(t.getId(), t);
                    }
                });
                for (Long tid : uniqueIds) {
                    Topping t = toppingMap.get(tid);
                    if (t != null && !Boolean.FALSE.equals(t.getIsAvailable())) {
                        cleanToppingIds.add(t.getId());
                        toppingNames.add(t.getName());
                        if (t.getPrice() != null) {
                            unitPrice = unitPrice.add(t.getPrice().max(BigDecimal.ZERO));
                        }
                    }
                }
            }
        }
        Collections.sort(cleanToppingIds);

        String cleanNote = (note != null) ? note.trim() : "";
        if (cleanNote.length() > 250) {
            cleanNote = cleanNote.substring(0, 250);
        }

        CartItemViewDto newItem = CartItemViewDto.builder()
                .id(itemIdGenerator.incrementAndGet())
                .product(product)
                .productSize(productSize)
                .quantity(finalQty)
                .sugarLevel(sugar)
                .iceLevel(ice)
                .toppingIds(cleanToppingIds)
                .toppingNames(toppingNames)
                .unitPrice(unitPrice)
                .subtotal(unitPrice.multiply(BigDecimal.valueOf(finalQty)))
                .note(cleanNote.isEmpty() ? null : cleanNote)
                .build();

        boolean merged = false;
        if (cart.getItems() != null) {
            for (CartItemViewDto existing : cart.getItems()) {
                List<Long> existingToppings = existing.getToppingIds() != null
                        ? new ArrayList<>(existing.getToppingIds()) : Collections.emptyList();
                if (!existingToppings.isEmpty()) Collections.sort(existingToppings);
                String existingNote = existing.getNote() != null ? existing.getNote().trim() : "";
                if (existing.getProduct() != null && Objects.equals(existing.getProduct().getId(), product.getId())
                        && Objects.equals(existing.getSugarLevel(), sugar)
                        && Objects.equals(existing.getIceLevel(), ice)
                        && existing.getProductSize() != null
                        && Objects.equals(existing.getProductSize().getSizeName(), productSize.getSizeName())
                        && Objects.equals(existingToppings, cleanToppingIds)
                        && Objects.equals(existingNote, cleanNote)) {
                    existing.setQuantity(Math.min(50, existing.getQuantity() + finalQty));
                    existing.setSubtotal(existing.getUnitPrice().multiply(BigDecimal.valueOf(existing.getQuantity())));
                    merged = true;
                    break;
                }
            }
        }
        if (!merged) {
            cart.getItems().add(newItem);
        }
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("cartCount", cart.getItems().size());
        resp.put("cartItemCount", cart.getItems().stream().mapToInt(it -> it.getQuantity() != null ? it.getQuantity() : 0).sum());
        resp.put("totalAmount", cart.getTotalAmount());
        resp.put("finalAmount", cart.getFinalAmount());
        resp.put("message", "Đã thêm " + product.getName() + " vào giỏ hàng");
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/cart/update")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateCartQuantity(
            @RequestParam("itemId") Long itemId,
            @RequestParam("quantity") Integer quantity,
            HttpSession session) {

        CartViewDto cart = getOrCreateCart(session);
        if (cart.getItems() != null) {
            int safeQty = quantity != null ? Math.min(quantity, 50) : 0;
            if (safeQty <= 0) {
                cart.getItems().removeIf(it -> Objects.equals(it.getId(), itemId));
            } else {
                for (CartItemViewDto item : cart.getItems()) {
                    if (Objects.equals(item.getId(), itemId)) {
                        item.setQuantity(safeQty);
                        break;
                    }
                }
            }
        }
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("totalAmount", cart.getTotalAmount());
        resp.put("shippingFee", cart.getShippingFee());
        resp.put("discountAmount", cart.getDiscountAmount());
        resp.put("finalAmount", cart.getFinalAmount());
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/cart/remove/{itemId}")
    public String removeCartItem(@PathVariable("itemId") Long itemId, HttpSession session) {
        CartViewDto cart = getOrCreateCart(session);
        if (cart.getItems() != null) {
            cart.getItems().removeIf(it -> Objects.equals(it.getId(), itemId));
        }
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear-voucher")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> clearVoucher(HttpSession session) {
        CartViewDto cart = getOrCreateCart(session);
        cart.setCouponCode(null);
        cart.setDiscountAmount(BigDecimal.ZERO);
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("discountAmount", cart.getDiscountAmount());
        resp.put("finalAmount", cart.getFinalAmount());
        resp.put("shippingFee", cart.getShippingFee());
        resp.put("message", "Đã bỏ mã ưu đãi.");
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/cart/apply-voucher")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> applyVoucher(
            @RequestParam(name = "code", required = false, defaultValue = "") String code,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session) {
        CartViewDto cart = getOrCreateCart(session);
        String cleanCode = code != null ? code.trim().toUpperCase() : "";

        if (cleanCode.isEmpty()) {
            return clearVoucher(session);
        }

        // Validate UTE2026: only for new customers (0 non-cancelled past orders)
        if ("UTE2026".equals(cleanCode)) {
            if (userDetails != null) {
                User user = authService.getByEmail(userDetails.getUsername());
                if (user != null && hasCompletedOrActiveOrders(user.getId())) {
                    Map<String, Object> err = new HashMap<>();
                    err.put("success", false);
                    err.put("message", "Mã UTE2026 chỉ áp dụng cho đơn hàng đầu tiên của thành viên mới!");
                    return ResponseEntity.ok(err);
                }
            }
        }

        // Validate coupon existence, dates, quota, and minimum order value
        recalculateCart(cart);
        BigDecimal currentSubtotal = cart.getTotalAmount() != null ? cart.getTotalAmount() : BigDecimal.ZERO;
        Optional<Coupon> optCoupon = couponRepository.findByCodeAndIsActiveTrue(cleanCode);
        boolean isSystemCode = "UTE2026".equals(cleanCode) || "FREESHIP".equals(cleanCode);
        if (optCoupon.isEmpty() && !isSystemCode) {
            Map<String, Object> err = new HashMap<>();
            err.put("success", false);
            err.put("message", "Mã ưu đãi '" + cleanCode + "' không tồn tại hoặc đã tạm ngưng.");
            return ResponseEntity.ok(err);
        }
        if (optCoupon.isPresent()) {
            Coupon coupon = optCoupon.get();
            LocalDateTime now = LocalDateTime.now();
            if (coupon.getStartDate() != null && now.isBefore(coupon.getStartDate())) {
                return ResponseEntity.ok(Map.of("success", false, "message", "Mã ưu đãi '" + cleanCode + "' chưa đến thời gian mở hiệu lực."));
            }
            if (coupon.getEndDate() != null && now.isAfter(coupon.getEndDate())) {
                return ResponseEntity.ok(Map.of("success", false, "message", "Mã ưu đãi '" + cleanCode + "' đã hết hạn sử dụng."));
            }
            if (coupon.getUsageLimit() != null && coupon.getUsedCount() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
                return ResponseEntity.ok(Map.of("success", false, "message", "Mã ưu đãi '" + cleanCode + "' đã hết lượt sử dụng."));
            }
            if (coupon.getMinOrderValue() != null && currentSubtotal.compareTo(coupon.getMinOrderValue()) < 0) {
                java.text.NumberFormat vnFmt = java.text.NumberFormat.getInstance(java.util.Locale.forLanguageTag("vi-VN"));
                return ResponseEntity.ok(Map.of(
                        "success", false,
                        "message", "Đơn hàng tối thiểu từ " + vnFmt.format(coupon.getMinOrderValue()) + "đ để áp dụng mã '" + cleanCode + "'."
                ));
            }
        } else if ("FREESHIP".equals(cleanCode) && currentSubtotal.compareTo(BigDecimal.valueOf(50000)) < 0) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Đơn hàng tối thiểu từ 50.000đ để áp dụng mã FREESHIP."));
        }

        if (cleanCode.startsWith("FREESHIP") && currentSubtotal.compareTo(BigDecimal.valueOf(150000)) >= 0) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "Đơn hàng từ 150.000₫ đã được miễn phí vận chuyển tự động! Hãy chọn ưu đãi giảm trực tiếp khác trong Ví Voucher của bạn."
            ));
        }

        cart.setCouponCode(cleanCode);
        recalculateCart(cart);
        session.setAttribute(CART_SESSION_KEY, cart);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("discountAmount", cart.getDiscountAmount());
        resp.put("finalAmount", cart.getFinalAmount());
        resp.put("shippingFee", cart.getShippingFee());
        resp.put("message", cleanCode.startsWith("FREESHIP")
                ? "Đã áp dụng mã FREESHIP (Miễn phí vận chuyển 15.000đ cho đơn Giao Tận Nơi)"
                : "Đã áp dụng thành công mã " + cleanCode);
        return ResponseEntity.ok(resp);
    }

    @GetMapping({"/checkout", "/cart/checkout"})
    public String checkout(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model) {
        CartViewDto cart = getOrCreateCart(session);
        seedDefaultItemIfEmpty(cart);
        recalculateCart(cart);

        boolean isNewUser = true;
        List<UserCoupon> userCoupons = Collections.emptyList();
        User currentUser = null;
        if (userDetails != null) {
            currentUser = authService.getByEmail(userDetails.getUsername());
            if (currentUser != null) {
                if (hasCompletedOrActiveOrders(currentUser.getId())) {
                    isNewUser = false;
                }
                final boolean eligibleForWelcome = isNewUser;
                userCoupons = userCouponRepository.findByUserIdAndIsUsedFalse(currentUser.getId()).stream()
                        .filter(uc -> uc != null && uc.getCoupon() != null
                                && (eligibleForWelcome || !"UTE2026".equalsIgnoreCase(uc.getCoupon().getCode())))
                        .toList();
            }
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("isNewUser", isNewUser);
        model.addAttribute("userCoupons", userCoupons);
        model.addAttribute("cart", cart);
        model.addAttribute("stores", storeService.getAllActiveStores());
        return "customer/checkout";
    }

    @PostMapping("/checkout/place-order")
    public String placeOrder(
            @RequestParam(name = "storeId", defaultValue = "1") Long storeId,
            @RequestParam(name = "orderType", defaultValue = "DELIVERY") OrderType orderType,
            @RequestParam(name = "paymentMethod", defaultValue = "COD") PaymentMethod paymentMethod,
            @RequestParam(name = "recipientName", required = false) String recipientName,
            @RequestParam(name = "customerName", required = false) String customerName,
            @RequestParam(name = "recipientPhone", required = false) String recipientPhone,
            @RequestParam(name = "customerPhone", required = false) String customerPhone,
            @RequestParam(name = "deliveryAddress", required = false) String deliveryAddress,
            @RequestParam(name = "note", required = false) String note,
            @RequestParam(name = "couponCode", required = false) String couponCode,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request,
            HttpSession session) {

        CartViewDto cart = getOrCreateCart(session);
        seedDefaultItemIfEmpty(cart);
        recalculateCart(cart);

        String finalName = recipientName != null && !recipientName.isBlank() ? recipientName
                : (customerName != null && !customerName.isBlank() ? customerName : "Khách Hàng UTE");
        String finalPhone = recipientPhone != null && !recipientPhone.isBlank() ? recipientPhone
                : (customerPhone != null && !customerPhone.isBlank() ? customerPhone : "0900000000");

        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }

        // Build OrderCreateRequest
        List<OrderCreateRequest.OrderItemRequest> orderItems = new ArrayList<>();
        if (cart.getItems() != null) {
            for (CartItemViewDto it : cart.getItems()) {
                if (it == null || it.getProduct() == null || it.getProduct().getId() == null) {
                    continue;
                }
                OrderCreateRequest.OrderItemRequest reqItem = new OrderCreateRequest.OrderItemRequest();
                reqItem.setProductId(it.getProduct().getId());
                if (it.getProductSize() != null && it.getProductSize().getId() != null) {
                    reqItem.setProductSizeId(it.getProductSize().getId());
                }
                reqItem.setQuantity(it.getQuantity() != null && it.getQuantity() > 0 ? it.getQuantity() : 1);
                reqItem.setSugarLevel(it.getSugarLevel() != null ? it.getSugarLevel() : 100);
                reqItem.setIceLevel(it.getIceLevel() != null ? it.getIceLevel() : 100);
                reqItem.setToppingIds(it.getToppingIds());
                reqItem.setNote(it.getNote());
                orderItems.add(reqItem);
            }
        }
        if (orderItems.isEmpty()) {
            return "redirect:/cart?error=empty";
        }

        OrderCreateRequest createRequest = new OrderCreateRequest();
        createRequest.setStoreId(storeId != null && storeId > 0 ? storeId : 1L);
        createRequest.setOrderType(orderType != null ? orderType : OrderType.DELIVERY);
        createRequest.setPaymentMethod(paymentMethod != null ? paymentMethod : PaymentMethod.COD);
        createRequest.setRecipientName(finalName);
        createRequest.setRecipientPhone(finalPhone);
        createRequest.setDeliveryAddress(deliveryAddress != null && !deliveryAddress.isBlank()
                ? deliveryAddress.trim() : "Nhận tại cửa hàng UTECoffe");
        createRequest.setNote(note);
        String resolvedCoupon = (couponCode != null && !couponCode.isBlank())
                ? couponCode.trim().toUpperCase()
                : cart.getCouponCode();
        createRequest.setCouponCode(resolvedCoupon);
        createRequest.setItems(orderItems);

        Order order = orderService.createOrder(createRequest, userId);
        if (notificationService != null) {
            notificationService.notifyNewOrderToKds(order);
        }

        // Reset cart in session
        session.removeAttribute(CART_SESSION_KEY);

        // In-App Simulated QR Payment - Keep customer 100% on UTECoffe website!
        String methodCode = paymentMethod != null ? paymentMethod.name().toLowerCase() : "vietqr";
        if (paymentMethod == PaymentMethod.COD) {
            return "redirect:/orders/tracking/" + order.getOrderCode() + "?payment=cod";
        } else {
            return "redirect:/orders/tracking/" + order.getOrderCode() + "?payment=" + methodCode + "&showQr=true";
        }
    }

    @GetMapping("/orders/tracking/{orderCode}")
    public String orderTracking(
            @PathVariable("orderCode") String orderCode,
            @RequestParam(name = "payment", required = false) String paymentParam,
            @RequestParam(name = "showQr", required = false) Boolean showQr,
            Model model) {
        Order order = orderService.getOrderByCode(orderCode);
        model.addAttribute("order", order);

        String vietQrUrl = vietQrService.generateVietQrUrl(order);
        model.addAttribute("vietQrUrl", vietQrUrl);

        boolean isElectronicPayment = order.getPaymentMethod() != null && !"COD".equalsIgnoreCase(order.getPaymentMethod());
        boolean displayQr = Boolean.TRUE.equals(showQr) || (isElectronicPayment && "PENDING".equalsIgnoreCase(String.valueOf(order.getStatus())));
        model.addAttribute("showQr", displayQr);
        model.addAttribute("paymentParam", paymentParam != null ? paymentParam : (order.getPaymentMethod() != null ? order.getPaymentMethod().toLowerCase() : "vietqr"));

        return "customer/order-tracking";
    }

    @PostMapping("/orders/cancel/{orderCode}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cancelOrderFromTracking(
            @PathVariable("orderCode") String orderCode,
            @RequestParam(name = "reason", required = false, defaultValue = "Khách hàng yêu cầu hủy đơn") String reason,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "message", "Vui lòng đăng nhập tài khoản để hủy đơn hàng"));
        }
        try {
            Order order = orderService.getOrderByCode(orderCode.trim());
            User user = authService.getByEmail(userDetails.getUsername());
            Long userId = user != null ? user.getId() : null;
            Order cancelled = orderService.cancelOrder(order.getId(), userId, reason);
            if (notificationService != null) {
                notificationService.notifyOrderStatusChanged(cancelled, "Đơn hàng #" + cancelled.getOrderCode() + " đã bị hủy.");
            }
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "status", cancelled.getStatus().name(),
                    "message", "Đã hủy đơn hàng #" + cancelled.getOrderCode() + " thành công."));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Không tìm thấy đơn hàng hoặc không thể hủy lúc này."));
        }
    }
}

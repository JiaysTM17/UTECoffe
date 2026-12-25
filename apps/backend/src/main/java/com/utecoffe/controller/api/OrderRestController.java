package com.utecoffe.controller.api;

import com.utecoffe.aspect.Idempotent;
import com.utecoffe.dto.request.OrderCreateRequest;
import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.User;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.OrderService;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderRestController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuthService authService;

    @Autowired
    private OrderNotificationService notificationService;

    @Autowired
    private com.utecoffe.service.DeliveryOptimizationService deliveryOptimizationService;

    @Autowired
    private com.utecoffe.service.CouponOptimizationService couponOptimizationService;

    @Autowired
    private com.utecoffe.repository.CouponRepository couponRepository;

    @GetMapping("/optimal-coupons")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CouponKnapsackResultDto>> getOptimalCoupons(
            @RequestParam("subtotal") java.math.BigDecimal subtotal,
            @RequestParam(value = "shippingFee", defaultValue = "0") java.math.BigDecimal shippingFee,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (subtotal == null || subtotal.signum() < 0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Giá trị tạm tính không hợp lệ"));
        }
        java.math.BigDecimal safeShipping = (shippingFee != null && shippingFee.signum() > 0)
                ? shippingFee : java.math.BigDecimal.ZERO;

        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        List<com.utecoffe.entity.Coupon> activeCoupons = couponRepository.findActiveCoupons(java.time.LocalDateTime.now());
        if (activeCoupons == null || activeCoupons.isEmpty()) {
            activeCoupons = couponRepository.findAll();
        }
        List<String> candidateCodes = activeCoupons.stream()
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .map(com.utecoffe.entity.Coupon::getCode)
                .toList();
        com.utecoffe.dto.response.CouponKnapsackResultDto plan =
                couponOptimizationService.findOptimalCouponCombinationForUser(subtotal, safeShipping, candidateCodes, userId);
        return ResponseEntity.ok(ApiResponse.success(plan, "Tối ưu tổ hợp voucher khả dụng cho khách hàng"));
    }

    @GetMapping("/delivery/estimate")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DeliveryOptimizationDto>> getDeliveryEstimate(
            @RequestParam(name = "storeId", defaultValue = "1") Long storeId,
            @RequestParam(name = "lat", required = false) Double lat,
            @RequestParam(name = "lon", required = false) Double lon,
            @RequestParam(name = "address", required = false) String address) {
        com.utecoffe.dto.response.DeliveryOptimizationDto estimate = deliveryOptimizationService.calculateDeliveryEstimate(storeId, lat, lon, address);
        return ResponseEntity.ok(ApiResponse.success(estimate, "Tính toán lộ trình và thời gian pha chế thành công"));
    }

    @PostMapping
    @Idempotent
    @com.utecoffe.aspect.RateLimited(keyPrefix = "rl_order_create", capacity = 20.0, refillTokensPerSecond = 0.5, message = "Bạn đang gửi yêu cầu đặt hàng quá nhanh. Vui lòng thử lại sau giây lát.")
    public ResponseEntity<ApiResponse<Order>> createOrder(@Valid @RequestBody OrderCreateRequest request,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }

        Order order = orderService.createOrder(request, userId);
        notificationService.notifyNewOrderToKds(order);

        return ResponseEntity.ok(ApiResponse.success(order, "Dat hang thanh cong. Ma don: " + order.getOrderCode()));
    }

    @GetMapping("/{orderCode}")
    public ResponseEntity<ApiResponse<Order>> getOrderByCode(
            @PathVariable String orderCode,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (orderCode == null || orderCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ"));
        }
        Order order = orderService.getOrderByCode(orderCode.trim());
        if (order == null) {
            return ResponseEntity.status(404).body(ApiResponse.error("Không tìm thấy đơn hàng"));
        }
        if (order.getUser() != null) {
            boolean isStaff = userDetails != null && userDetails.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                            || "ROLE_STORE_MANAGER".equals(a.getAuthority())
                            || "ROLE_BARISTA".equals(a.getAuthority()));
            if (!isStaff) {
                User caller = userDetails != null ? authService.getByEmail(userDetails.getUsername()) : null;
                if (caller == null || !order.getUser().getId().equals(caller.getId())) {
                    if (userDetails != null) {
                        return ResponseEntity.status(403).body(ApiResponse.error("Bạn không có quyền xem chi tiết đơn hàng của người dùng khác"));
                    }
                    // Return detached copy instead of mutating managed JPA entity (prevents Open-in-View flush leak)
                    Order masked = Order.builder()
                            .id(order.getId())
                            .orderCode(order.getOrderCode())
                            .user(null)
                            .store(order.getStore())
                            .orderType(order.getOrderType())
                            .status(order.getStatus())
                            .subtotal(order.getSubtotal())
                            .discountAmount(order.getDiscountAmount())
                            .shippingFee(order.getShippingFee())
                            .finalAmount(order.getFinalAmount())
                            .recipientName("Thành viên UTECoffe")
                            .recipientPhone(maskPhone(order.getRecipientPhone()))
                            .deliveryAddress("Đã ẩn địa chỉ bảo mật")
                            .appliedCouponCode(order.getAppliedCouponCode())
                            .cancelReason(order.getCancelReason())
                            .createdAt(order.getCreatedAt())
                            .updatedAt(order.getUpdatedAt())
                            .items(order.getItems())
                            .paymentMethod(order.getPaymentMethod())
                            .build();
                    return ResponseEntity.ok(ApiResponse.success(masked, "Thong tin don hang"));
                }
            }
        }
        return ResponseEntity.ok(ApiResponse.success(order, "Thong tin don hang"));
    }

    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) return "****";
        return "******" + phone.substring(phone.length() - 4);
    }

    @PostMapping("/{orderCode}/cancel")
    @com.utecoffe.aspect.RateLimited(keyPrefix = "rl_order_cancel", capacity = 20.0, refillTokensPerSecond = 0.5, message = "Thao tác hủy đơn quá nhanh. Vui lòng thử lại sau giây lát.")
    public ResponseEntity<ApiResponse<Order>> cancelOrder(@PathVariable String orderCode,
                                                         @RequestBody(required = false) java.util.Map<String, String> body,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        try {
            if (orderCode == null || orderCode.isBlank()) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ"));
            }
            Order order = orderService.getOrderByCode(orderCode.trim());
            if (order == null) {
                return ResponseEntity.status(404).body(ApiResponse.error("Không tìm thấy đơn hàng"));
            }
            Long userId = null;
            if (userDetails != null) {
                User user = authService.getByEmail(userDetails.getUsername());
                if (user != null) userId = user.getId();
            }

            String rawReason = (body != null && body.get("reason") != null)
                    ? body.get("reason").replaceAll("[\\r\\n]+", " ").trim()
                    : "Khách hàng hủy đơn";
            if (rawReason.isEmpty()) {
                rawReason = "Khách hàng hủy đơn";
            }
            String safeReason = rawReason.length() > 500 ? rawReason.substring(0, 500) : rawReason;

            Order cancelled = orderService.cancelOrder(order.getId(), userId, safeReason);
            Order targetNotify = cancelled != null ? cancelled : order;
            String displayCode = targetNotify.getOrderCode() != null ? targetNotify.getOrderCode() : order.getOrderCode();
            notificationService.notifyOrderStatusChanged(targetNotify, "Đơn hàng #" + displayCode + " đã được hủy.");
            return ResponseEntity.ok(ApiResponse.success(targetNotify, "Hủy đơn hàng thành công"));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<List<Order>>> getMyOrders(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Vui long dang nhap de xem lich su don"));
        }
        User user = authService.getByEmail(userDetails.getUsername());
        if (user == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Phien dang nhap khong hop le hoac tai khoan khong ton tai"));
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.getUserOrders(user.getId()), "Lich su don hang"));
    }
}

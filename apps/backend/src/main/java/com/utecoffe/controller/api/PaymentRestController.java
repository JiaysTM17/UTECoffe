package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Payment;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.PaymentStatus;
import com.utecoffe.repository.PaymentRepository;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.VietQrService;
import com.utecoffe.service.VnPayService;
import com.utecoffe.websocket.OrderNotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentRestController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private VietQrService vietQrService;

    @Autowired
    private VnPayService vnPayService;

    @Autowired
    private com.utecoffe.service.MoMoPaymentService moMoPaymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private OrderNotificationService notificationService;

    @Autowired(required = false)
    private com.utecoffe.service.AuthService authService;

    private boolean isPayableOrder(Order order) {
        return order != null
                && order.getStatus() != OrderStatus.CANCELLED
                && order.getStatus() != OrderStatus.COMPLETED;
    }

    @GetMapping("/vietqr/{orderCode}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getVietQrDetails(@PathVariable String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ."));
        }
        Order order = orderService.getOrderByCode(orderCode.trim());
        if (order == null || !isPayableOrder(order)) {
            return ResponseEntity.badRequest().body(ApiResponse.error(
                    "Đơn hàng #" + orderCode.trim() + " không thể tạo mã thanh toán mới."));
        }
        String qrUrl = vietQrService.generateVietQrUrl(order);

        Map<String, Object> response = new HashMap<>();
        response.put("orderCode", order.getOrderCode());
        response.put("finalAmount", order.getFinalAmount());
        response.put("qrImageUrl", qrUrl);
        response.put("bankName", "VietinBank");
        response.put("accountNo", "108868686868");
        response.put("accountName", "UTECOFFE SPECIALTY");
        response.put("description", "THANH TOAN DON " + order.getOrderCode());
        response.put("emvCoPayload", vietQrService.generateEmvCoPayload(order));

        return ResponseEntity.ok(ApiResponse.success(response, "Lay thong tin VietQR thanh cong"));
    }

    @PostMapping("/vietqr/verify/{orderCode}")
    @org.springframework.transaction.annotation.Transactional
    @com.utecoffe.aspect.RateLimited(keyPrefix = "rl_vqr_verify", capacity = 25.0, refillTokensPerSecond = 0.5, message = "Thao tác xác nhận thanh toán quá nhanh. Vui lòng chờ giây lát.")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyVietQr(@PathVariable String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ."));
        }
        Order order = orderService.getOrderByCode(orderCode.trim());
        if (order == null) {
            return ResponseEntity.status(404).body(ApiResponse.error("Không tìm thấy đơn hàng."));
        }
        // Protect member-owned orders from cross-account probing if authenticated as a different non-staff user
        if (order.getUser() != null && authService != null) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                boolean isStaff = auth.getAuthorities().stream().anyMatch(a ->
                        "ROLE_ADMIN".equals(a.getAuthority())
                                || "ROLE_STORE_MANAGER".equals(a.getAuthority())
                                || "ROLE_BARISTA".equals(a.getAuthority()));
                if (!isStaff) {
                    var caller = authService.getByEmail(auth.getName());
                    if (caller == null || !java.util.Objects.equals(caller.getId(), order.getUser().getId())) {
                        return ResponseEntity.status(403).body(ApiResponse.error("Bạn không có quyền xác nhận đơn hàng của người dùng khác."));
                    }
                }
            }
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đơn hàng đã hủy, không thể xác nhận thanh toán."));
        }

        Payment payment = paymentRepository.findWithLockByOrderId(order.getId())
                .or(() -> paymentRepository.findByOrderId(order.getId()))
                .orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.REFUNDED) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Giao dịch đã được hoàn tiền, không thể xác nhận thanh toán."));
        }
        boolean alreadyPaid = payment != null && payment.getStatus() == PaymentStatus.PAID;
        if (payment != null && !alreadyPaid) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaymentTime(LocalDateTime.now());
            payment.setTransactionId("VQR-" + order.getOrderCode() + "-" + System.currentTimeMillis());
            paymentRepository.save(payment);
        }

        Order refreshed = orderService.getOrderById(order.getId());
        Order finalOrder = refreshed != null ? refreshed : order;
        if (finalOrder.getStatus() == OrderStatus.PENDING || finalOrder.getStatus() == OrderStatus.CONFIRMED) {
            Order updated = orderService.updateOrderStatus(finalOrder.getId(), OrderStatus.PREPARING, "Xác nhận thanh toán VietQR thành công! Barista đang pha chế.");
            if (updated != null) {
                finalOrder = updated;
            } else {
                finalOrder.setStatus(OrderStatus.PREPARING);
            }
            notificationService.notifyOrderStatusChanged(finalOrder, "Thanh toán VietQR thành công! Đơn hàng đã được chuyển sang quầy pha chế.");
            notificationService.notifyNewOrderToKds(finalOrder);
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("orderCode", finalOrder.getOrderCode());
        resp.put("status", finalOrder.getStatus() != null ? finalOrder.getStatus().name() : OrderStatus.PREPARING.name());
        resp.put("idempotentReplay", alreadyPaid);
        resp.put("message", "Thanh toan VietQR thanh cong! Barista dang bat dau chiet xuat.");
        return ResponseEntity.ok(ApiResponse.success(resp, "Xac nhan thanh toan VietQR thanh cong"));
    }

    @GetMapping("/vnpay/create-url/{orderCode}")
    public ResponseEntity<ApiResponse<String>> createVnPayUrl(@PathVariable String orderCode, HttpServletRequest request) {
        if (orderCode == null || orderCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ."));
        }
        Order order = orderService.getOrderByCode(orderCode.trim());
        if (!isPayableOrder(order)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đơn hàng không ở trạng thái chờ thanh toán."));
        }
        Payment payment = paymentRepository.findByOrderId(order.getId()).orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.PAID) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đơn hàng này đã được thanh toán thành công trước đó."));
        }
        String url = vnPayService.createPaymentUrl(order, request);
        return ResponseEntity.ok(ApiResponse.success(url, "Tao URL thanh toan VNPAY thanh cong"));
    }

    @GetMapping("/vnpay/callback")
    @org.springframework.transaction.annotation.Transactional
    public void vnpayCallback(@RequestParam Map<String, String> queryParams, HttpServletResponse response) throws IOException {
        boolean valid = vnPayService.verifyCallback(queryParams);
        String rawOrderCode = queryParams.get("vnp_TxnRef");
        String safeOrderCode = (rawOrderCode != null && rawOrderCode.matches("^[A-Za-z0-9\\-_]{1,64}$")) ? rawOrderCode : "";
        String responseCode = queryParams.get("vnp_ResponseCode");

        if (valid && "00".equals(responseCode) && !safeOrderCode.isEmpty()) {
            Order order = orderService.getOrderByCode(safeOrderCode);
            if (order == null) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=not_found");
                return;
            }
            if (order.getStatus() == OrderStatus.CANCELLED) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=cancelled");
                return;
            }
            // Strictly verify paid amount matches order finalAmount (vnp_Amount is multiplied by 100)
            String vnpAmountStr = queryParams.get("vnp_Amount");
            if (order.getFinalAmount() != null && order.getFinalAmount().signum() > 0) {
                if (vnpAmountStr == null || vnpAmountStr.isBlank()) {
                    response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=amount_mismatch");
                    return;
                }
                try {
                    long paidVnd = Long.parseLong(vnpAmountStr.trim()) / 100L;
                    if (paidVnd < order.getFinalAmount().longValue()) {
                        response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=amount_mismatch");
                        return;
                    }
                } catch (NumberFormatException ex) {
                    response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=amount_mismatch");
                    return;
                }
            }

            Payment payment = paymentRepository.findWithLockByOrderId(order.getId())
                    .or(() -> paymentRepository.findByOrderId(order.getId()))
                    .orElse(null);
            if (payment != null && payment.getStatus() == PaymentStatus.REFUNDED) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=refunded");
                return;
            }
            if (payment != null && payment.getStatus() != PaymentStatus.PAID) {
                payment.setStatus(PaymentStatus.PAID);
                payment.setTransactionId(queryParams.get("vnp_TransactionNo"));
                payment.setPaymentTime(LocalDateTime.now());
                paymentRepository.save(payment);
            }
            if (order.getStatus() == OrderStatus.PENDING) {
                orderService.updateOrderStatus(order.getId(), OrderStatus.CONFIRMED, "Thanh toán VNPAY thành công");
                notificationService.notifyOrderStatusChanged(order, "Thanh toán VNPAY thành công, đơn hàng đã được xác nhận!");
            }

            response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=success");
        } else {
            response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=failed");
        }
    }

    @GetMapping("/momo/create-url/{orderCode}")
    public ResponseEntity<ApiResponse<String>> createMoMoUrl(@PathVariable String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đơn hàng không hợp lệ."));
        }
        Order order = orderService.getOrderByCode(orderCode.trim());
        if (order == null || !isPayableOrder(order)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đơn hàng không ở trạng thái chờ thanh toán."));
        }
        Payment payment = paymentRepository != null ? paymentRepository.findByOrderId(order.getId()).orElse(null) : null;
        if (payment != null && payment.getStatus() == PaymentStatus.PAID) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đơn hàng này đã được thanh toán thành công trước đó."));
        }
        String url = moMoPaymentService.createPaymentRequest(order);
        return ResponseEntity.ok(ApiResponse.success(url, "Tao URL thanh toan MoMo thanh cong"));
    }

    @GetMapping("/momo/return")
    @org.springframework.transaction.annotation.Transactional
    public void momoReturn(@RequestParam Map<String, String> queryParams, HttpServletResponse response) throws IOException {
        boolean valid = moMoPaymentService.verifySignature(queryParams);
        String rawOrderCode = queryParams.get("orderId");
        String safeOrderCode = (rawOrderCode != null && rawOrderCode.matches("^[A-Za-z0-9\\-_]{1,64}$")) ? rawOrderCode : "";
        String resultCode = queryParams.get("resultCode");

        if (valid && "0".equals(resultCode) && !safeOrderCode.isEmpty()) {
            Order order = orderService.getOrderByCode(safeOrderCode);
            if (order == null) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=not_found");
                return;
            }
            if (order.getStatus() == OrderStatus.CANCELLED) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=cancelled");
                return;
            }
            if (!isMoMoAmountValid(queryParams.get("amount"), order)) {
                response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=amount_mismatch");
                return;
            }
            markMoMoOrderPaid(order, queryParams.get("transId"));
            response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=success");
        } else {
            response.sendRedirect("/orders/tracking/" + safeOrderCode + "?payment=failed");
        }
    }

    @PostMapping("/momo/callback")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> momoCallback(@RequestBody Map<String, String> payload) {
        boolean valid = moMoPaymentService.verifySignature(payload);
        String orderCode = payload.get("orderId");
        String resultCode = payload.get("resultCode");

        Map<String, Object> resp = new HashMap<>();
        boolean safeOrderCode = orderCode != null && orderCode.matches("^[A-Za-z0-9\\-_]{1,64}$");
        if (valid && "0".equals(resultCode) && safeOrderCode) {
            Order order = orderService.getOrderByCode(orderCode);
            if (order == null) {
                resp.put("message", "Order not found");
                return ResponseEntity.status(404).body(resp);
            }
            if (order.getStatus() == OrderStatus.CANCELLED) {
                resp.put("message", "Order was already cancelled");
                return ResponseEntity.badRequest().body(resp);
            }
            if (!isMoMoAmountValid(payload.get("amount"), order)) {
                resp.put("message", "Amount mismatch");
                return ResponseEntity.badRequest().body(resp);
            }
            markMoMoOrderPaid(order, payload.get("transId"));
            resp.put("message", "Success");
            return ResponseEntity.ok(resp);
        }
        resp.put("message", "Invalid signature or failed transaction");
        return ResponseEntity.badRequest().body(resp);
    }

    private boolean isMoMoAmountValid(String amountStr, Order order) {
        if (order == null || order.getFinalAmount() == null || order.getFinalAmount().signum() <= 0) {
            return true;
        }
        if (amountStr == null || amountStr.isBlank()) {
            return false;
        }
        try {
            long paidVnd = Long.parseLong(amountStr.trim());
            return paidVnd >= order.getFinalAmount().longValue();
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private void markMoMoOrderPaid(Order order, String transId) {
        Payment payment = paymentRepository.findWithLockByOrderId(order.getId())
                .or(() -> paymentRepository.findByOrderId(order.getId()))
                .orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.REFUNDED) {
            return; // Never overwrite a REFUNDED payment on replayed webhook
        }
        if (payment != null && payment.getStatus() != PaymentStatus.PAID) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setTransactionId(transId);
            payment.setPaymentTime(LocalDateTime.now());
            paymentRepository.save(payment);
        }
        if (order.getStatus() == OrderStatus.PENDING) {
            orderService.updateOrderStatus(order.getId(), OrderStatus.CONFIRMED, "Thanh toán MoMo thành công");
            notificationService.notifyOrderStatusChanged(order, "Thanh toán MoMo thành công!");
        }
    }
}

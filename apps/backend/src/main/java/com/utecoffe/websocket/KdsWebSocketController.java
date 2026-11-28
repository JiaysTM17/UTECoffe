package com.utecoffe.websocket;

import com.utecoffe.entity.Order;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

@Controller
public class KdsWebSocketController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderNotificationService notificationService;

    @MessageMapping("/kds/update-status")
    public void handleKdsStatusUpdate(@Payload(required = false) Map<String, Object> message, Principal principal) {
        if (!(principal instanceof Authentication auth) || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> "ROLE_BARISTA".equals(a.getAuthority())
                        || "ROLE_STORE_MANAGER".equals(a.getAuthority())
                        || "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new AccessDeniedException("Chỉ tài khoản Barista hoặc Quản lý mới được phép cập nhật KDS qua WebSocket");
        }
        if (message == null || message.get("orderId") == null || message.get("status") == null) {
            throw new IllegalArgumentException("Thiếu mã đơn hàng hoặc trạng thái KDS cần cập nhật");
        }
        Long orderId;
        OrderStatus newStatus;
        try {
            orderId = Long.valueOf(message.get("orderId").toString().trim());
            newStatus = OrderStatus.valueOf(message.get("status").toString().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Định dạng orderId hoặc trạng thái KDS không hợp lệ");
        }

        Order updatedOrder = orderService.updateOrderStatus(orderId, newStatus, "Barista cập nhật trạng thái qua màn hình KDS");
        if (notificationService != null) {
            notificationService.notifyOrderStatusChanged(updatedOrder, "Đơn hàng #" + updatedOrder.getOrderCode() + " đã chuyển sang trạng thái " + newStatus);
        }
    }
}

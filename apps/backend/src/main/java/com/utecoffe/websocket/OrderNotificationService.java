package com.utecoffe.websocket;

import com.utecoffe.entity.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class OrderNotificationService {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationService.class);

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    public void notifyNewOrderToKds(Order order) {
        if (order == null || messagingTemplate == null) {
            return;
        }
        try {
            Long storeId = (order.getStore() != null && order.getStore().getId() != null)
                    ? order.getStore().getId()
                    : 1L;
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "NEW_ORDER");
            payload.put("orderId", order.getId());
            payload.put("orderCode", order.getOrderCode() != null ? order.getOrderCode() : "");
            payload.put("orderType", order.getOrderType() != null ? order.getOrderType().name() : "TAKE_AWAY");
            payload.put("status", order.getStatus() != null ? order.getStatus().name() : "PENDING");
            payload.put("finalAmount", order.getFinalAmount());
            payload.put("storeId", storeId);
            payload.put("createdAt", (order.getCreatedAt() != null ? order.getCreatedAt() : LocalDateTime.now()).toString());

            messagingTemplate.convertAndSend("/topic/kds/" + storeId, payload);
        } catch (Exception ex) {
            log.warn("Could not broadcast NEW_ORDER WebSocket notification for order {}: {}",
                    order.getOrderCode(), ex.getMessage());
        }
    }

    public void notifyOrderStatusChanged(Order order, String message) {
        if (order == null || messagingTemplate == null) {
            return;
        }
        try {
            Long storeId = (order.getStore() != null && order.getStore().getId() != null)
                    ? order.getStore().getId()
                    : 1L;
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "STATUS_CHANGED");
            payload.put("orderId", order.getId());
            payload.put("orderCode", order.getOrderCode() != null ? order.getOrderCode() : "");
            payload.put("status", order.getStatus() != null ? order.getStatus().name() : "PENDING");
            payload.put("message", message != null ? message : "");

            if (order.getOrderCode() != null && !order.getOrderCode().isBlank()) {
                String safeCode = order.getOrderCode().replaceAll("[^A-Za-z0-9_\\-]", "");
                if (!safeCode.isEmpty()) {
                    messagingTemplate.convertAndSend("/topic/order/" + safeCode, payload);
                }
            }
            messagingTemplate.convertAndSend("/topic/kds/" + storeId, payload);
        } catch (Exception ex) {
            log.warn("Could not broadcast STATUS_CHANGED WebSocket notification for order {}: {}",
                    order.getOrderCode(), ex.getMessage());
        }
    }
}

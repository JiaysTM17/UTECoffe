package com.utecoffe.controller.mvc;

import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.service.OrderService;
import com.utecoffe.service.StoreService;
import com.utecoffe.websocket.OrderNotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class BaristaController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private StoreService storeService;

    @Autowired(required = false)
    private OrderNotificationService notificationService;

    @Autowired(required = false)
    private com.utecoffe.service.KdsDispatchService kdsDispatchService;

    @GetMapping("/barista/kds/queue-optimization/{storeId}")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.ApiResponse<List<com.utecoffe.dto.response.KdsPriorityOrderDto>>> getKdsQueueOptimization(
            @PathVariable("storeId") Long storeId) {
        if (kdsDispatchService == null) {
            return ResponseEntity.ok(com.utecoffe.dto.response.ApiResponse.success(List.of(), "Hàng đợi mặc định"));
        }
        return ResponseEntity.ok(com.utecoffe.dto.response.ApiResponse.success(
                kdsDispatchService.getOptimizedQueue(storeId),
                "Hàng đợi phục vụ tối ưu hóa theo thuật toán Weighted Fair Queuing"));
    }

    @GetMapping({"/barista/kds", "/barista/orders"})
    public String kdsScreen(@RequestParam(required = false) Long storeId, Model model) {
        List<Store> allStores = storeService.getAllActiveStores();
        boolean isAllStoresMode = (storeId == null || storeId <= 0);
        Store store = isAllStoresMode ? null : storeService.getStoreById(storeId);
        List<Order> activeOrders = isAllStoresMode
                ? orderService.getKdsOrdersForAllStores()
                : orderService.getKdsOrdersForStore(storeId);

        long pendingCount = activeOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING || o.getStatus() == OrderStatus.CONFIRMED)
                .count();
        long preparingCount = activeOrders.stream().filter(o -> o.getStatus() == OrderStatus.PREPARING).count();
        long dineInCount = activeOrders.stream().filter(o -> o.getOrderType() == OrderType.DINE_IN).count();
        long takeAwayCount = activeOrders.stream().filter(o -> o.getOrderType() == OrderType.TAKE_AWAY).count();
        long deliveryCount = activeOrders.stream().filter(o -> o.getOrderType() == OrderType.DELIVERY).count();

        model.addAttribute("isAllStoresMode", isAllStoresMode);
        model.addAttribute("selectedStoreId", isAllStoresMode ? null : storeId);
        model.addAttribute("store", store);
        model.addAttribute("allStores", allStores);
        model.addAttribute("activeOrders", activeOrders);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("preparingCount", preparingCount);
        model.addAttribute("dineInCount", dineInCount);
        model.addAttribute("takeAwayCount", takeAwayCount);
        model.addAttribute("deliveryCount", deliveryCount);
        return "barista/kds";
    }

    public ResponseEntity<Map<String, Object>> updateStatus(Long orderId, OrderStatus status, String note) {
        return updateStatus(orderId, status, null, note);
    }

    @PostMapping("/barista/orders/{orderId}/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateStatus(@PathVariable Long orderId,
                                                            @RequestParam OrderStatus status,
                                                            @RequestParam(required = false) Long storeId,
                                                            @RequestParam(required = false) String note) {
        try {
            if (storeId != null && storeId > 0) {
                Order existing = orderService.getOrderById(orderId);
                if (existing.getStore() != null && existing.getStore().getId() != null
                        && !existing.getStore().getId().equals(storeId)) {
                    return ResponseEntity.status(409).body(Map.of(
                            "success", false,
                            "orderId", orderId,
                            "message", "Đơn hàng #" + existing.getOrderCode() + " thuộc chi nhánh "
                                    + existing.getStore().getName() + ", vui lòng chọn đúng chi nhánh để thao tác."
                    ));
                }
            }
            Order updated = orderService.updateOrderStatus(orderId, status, note);
            if (notificationService != null) {
                notificationService.notifyOrderStatusChanged(updated, note);
            }
            Map<String, Object> resp = new HashMap<>();
            resp.put("success", true);
            resp.put("orderId", orderId);
            resp.put("status", updated.getStatus().name());
            resp.put("message", "Cập nhật trạng thái thành công");
            return ResponseEntity.ok(resp);
        } catch (java.util.NoSuchElementException ex) {
            return ResponseEntity.status(404).body(Map.of(
                    "success", false,
                    "orderId", orderId,
                    "message", ex.getMessage() != null ? ex.getMessage() : "Không tìm thấy đơn hàng"
            ));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "orderId", orderId,
                    "message", ex.getMessage() != null ? ex.getMessage() : "Không thể chuyển trạng thái đơn hàng"
            ));
        }
    }
}
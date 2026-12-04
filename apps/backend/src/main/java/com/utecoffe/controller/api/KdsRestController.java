package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.KdsPriorityOrderDto;
import com.utecoffe.entity.Order;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.service.KdsDispatchService;
import com.utecoffe.service.OrderService;
import com.utecoffe.websocket.OrderNotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kds")
public class KdsRestController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private KdsDispatchService kdsDispatchService;

    @Autowired
    private OrderNotificationService notificationService;

    @Autowired
    private com.utecoffe.service.WorkforceSchedulingService workforceSchedulingService;

    @Autowired
    private com.utecoffe.service.StableMatchingDispatchService stableMatchingDispatchService;

    @Autowired
    private com.utecoffe.service.MonteCarloSimulationService monteCarloSimulationService;

    @Autowired
    private com.utecoffe.service.ClarkeWrightFleetService clarkeWrightFleetService;

    @Autowired
    private com.utecoffe.service.JohnsonFlowShopKdsService johnsonFlowShopKdsService;

    @Autowired
    private com.utecoffe.service.HungarianDispatchService hungarianDispatchService;

    @Autowired
    private com.utecoffe.service.EspressoExtractionKalmanService espressoExtractionKalmanService;

    @Autowired
    private com.utecoffe.service.ErlangStaffingQueueService erlangStaffingQueueService;

    @Autowired
    private com.utecoffe.service.ExponentialMovingEwmaBaristaService exponentialMovingEwmaBaristaService;

    @Autowired
    private com.utecoffe.service.WeightedShiftSetCoverService weightedShiftSetCoverService;

    @Autowired
    private com.utecoffe.service.SeasonalHoltWintersDaypartService seasonalHoltWintersDaypartService;

    @Autowired
    private com.utecoffe.service.WsptQueueAdmissionPacingService wsptQueueAdmissionPacingService;

    @Autowired
    private com.utecoffe.service.EdmondsKarpBarFlowService edmondsKarpBarFlowService;

    @Autowired
    private com.utecoffe.service.EspressoEquipmentMdpService espressoEquipmentMdpService;

    @Autowired
    private com.utecoffe.service.TopologicalPrepDagService topologicalPrepDagService;

    @GetMapping("/equipment-mdp/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EquipmentHealthMdpDto>> getEquipmentMdp(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "gamma", defaultValue = "0.92") double gamma) {
        return ResponseEntity.ok(ApiResponse.success(
                espressoEquipmentMdpService.solveMaintenanceMdp(storeId, gamma),
                "Tối ưu chính sách bảo trì máy pha bằng Quy hoạch động Markov (MDP Value Iteration)"));
    }

    @GetMapping("/prep-critical-path")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PrepDagCriticalPathDto>> getPrepCriticalPath(
            @RequestParam(value = "drinkName", required = false) String drinkName) {
        return ResponseEntity.ok(ApiResponse.success(
                topologicalPrepDagService.computeRecipeCriticalPath(drinkName),
                "Phân tích đường găng pha chế song song Kahn Topological Sort & CPM"));
    }

    @GetMapping("/bar-max-flow/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreFlowBottleneckDto>> getBarMaxFlow(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                edmondsKarpBarFlowService.analyzeBarMaxFlowMinCut(storeId),
                "Phân tích luồng cực đại & điểm nghẽn Min-Cut quầy pha chế bằng Edmonds-Karp"));
    }

    @GetMapping("/intraday-dayparts/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HoltWintersIntradayDto>> getIntradayDayparts(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                seasonalHoltWintersDaypartService.forecastIntradayDayparts(storeId),
                "Dự báo lưu lượng 5 khung giờ trong ngày bằng Holt-Winters Seasonal Smoothing"));
    }

    @GetMapping("/wspt-pacing/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.WsptAdmissionPacingDto>> getWsptPacing(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                wsptQueueAdmissionPacingService.scheduleWsptAdmission(storeId),
                "Điều phối hàng đợi KDS theo quy tắc Smith WSPT & cảnh báo tiết lưu giờ cao điểm"));
    }

    @GetMapping("/ewma-quality/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EwmaServiceQualityDto>> getEwmaQuality(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "lambda", defaultValue = "0.20") double lambda) {
        return ResponseEntity.ok(ApiResponse.success(
                exponentialMovingEwmaBaristaService.monitorBaristaPrepEwma(storeId, lambda),
                "Giám sát tốc độ pha chế KDS theo biểu đồ kiểm soát Roberts EWMA"));
    }

    @GetMapping("/shift-set-cover/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BalancedShiftCoverDto>> getShiftSetCover(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                weightedShiftSetCoverService.solveOptimalShiftCover(storeId),
                "Tối ưu phủ ca trực giờ cao điểm với Bitmask DP Weighted Set Cover"));
    }

    @GetMapping("/espresso-kalman/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EspressoKalmanTelemetryDto>> getEspressoKalman(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                espressoExtractionKalmanService.filterEspressoBurrDrift(storeId),
                "Lọc nhiễu Kalman phát hiện độ trôi đĩa nghiền Espresso & khuyến nghị chỉnh micron"));
    }

    @GetMapping("/erlang-queue/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ErlangStaffingQueueDto>> getErlangQueue(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "targetSlaSeconds", defaultValue = "90.0") double targetSlaSeconds,
            @RequestParam(value = "maxBreachPercent", defaultValue = "15.0") double maxBreachPercent) {
        return ResponseEntity.ok(ApiResponse.success(
                erlangStaffingQueueService.optimizeBaristaHeadcount(storeId, targetSlaSeconds, maxBreachPercent),
                "Tính toán định biên Barista theo lý thuyết hàng đợi đa phục vụ Erlang-C (M/M/c)"));
    }

    @GetMapping("/flow-shop/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.FlowShopMakespanPlanDto>> getFlowShopPlan(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                johnsonFlowShopKdsService.optimizeBaristaFlowShop(storeId),
                "Chuỗi pha chế 2 công đoạn tối ưu makespan theo định lý Johnson"));
    }

    @GetMapping("/hungarian-dispatch/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HungarianAssignmentPlanDto>> getHungarianDispatch(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                hungarianDispatchService.solveOptimalRiderOrderAssignment(storeId),
                "Phân bổ cặp shipper-đơn hàng tối ưu Hungarian O(N^3)"));
    }

    @GetMapping("/fleet-dispatch/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ClarkeWrightFleetPlanDto>> getFleetDispatchPlan(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "maxCupsPerRider", defaultValue = "10") int maxCupsPerRider,
            @RequestParam(value = "maxSlaMinutes", defaultValue = "35") int maxSlaMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                clarkeWrightFleetService.optimizeFleetDispatch(storeId, maxCupsPerRider, maxSlaMinutes),
                "Phân cụm giao hàng đa shipper tối ưu theo Clarke-Wright Savings VRP"));
    }

    @GetMapping("/stable-matching/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StableMatchingDispatchDto>> getStableMatching(
            @PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                stableMatchingDispatchService.computeStableStoreDispatch(storeId),
                "Phân bổ ổn định Gale-Shapley cho quầy Barista và đội ngũ giao hàng"));
    }

    @GetMapping("/monte-carlo-risk/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MonteCarloRushSimulationDto>> getMonteCarloRushRisk(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "activeBaristas", defaultValue = "3") int activeBaristas,
            @RequestParam(value = "windowMinutes", defaultValue = "120") int windowMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                monteCarloSimulationService.simulatePeakRushRisk(storeId, activeBaristas, windowMinutes),
                "Mô phỏng tải giờ cao điểm Monte Carlo & rủi ro thiếu hụt nguyên liệu"));
    }

    @GetMapping("/staffing/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.WorkforceSchedulePlanDto>> getShiftStaffing(
            @PathVariable("storeId") Long storeId,
            @RequestParam(value = "targetSlaMinutes", defaultValue = "5.0") double targetSlaMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                workforceSchedulingService.optimizeStoreShiftRoster(storeId, targetSlaMinutes, 0.10),
                "Định biên ca trực Barista theo mô hình hàng đợi M/M/c Erlang-C"));
    }

    @GetMapping("/orders/{storeId}")
    public ResponseEntity<ApiResponse<List<Order>>> getStoreKdsOrders(@PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getKdsOrdersForStore(storeId), "Danh sach don KDS"));
    }

    @GetMapping("/queue-optimization/{storeId}")
    public ResponseEntity<ApiResponse<List<KdsPriorityOrderDto>>> getOptimizedQueue(@PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                kdsDispatchService.getOptimizedQueue(storeId),
                "Hang doi phuc vu toi uu hoa theo thuat toan Weighted Fair Queuing"));
    }

    @GetMapping("/workload/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StationWorkloadSummaryDto>> getStationWorkload(@PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                kdsDispatchService.getStationWorkloadSummary(storeId),
                "Thong ke tai lam viec va dieu phoi cac quay Barista"));
    }

    @GetMapping("/sla/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.KdsSlaEscalationDto>> getKdsSlaStatus(@PathVariable("storeId") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                kdsDispatchService.getKdsSlaStatus(storeId),
                "Giam sat thoi gian cho chuan SLA va dieu phoi hoa toc Barista"));
    }

    @PostMapping("/orders/{orderId}/status")
    public ResponseEntity<ApiResponse<Void>> updateStatus(@PathVariable("orderId") Long orderId,
                                                          @RequestParam("status") OrderStatus status,
                                                          @RequestParam(value = "note", required = false) String note) {
        try {
            Order updated = orderService.updateOrderStatus(orderId, status, note);
            notificationService.notifyOrderStatusChanged(updated, note);
            return ResponseEntity.ok(ApiResponse.success(null, "Cap nhat trang thai thanh cong"));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        } catch (RuntimeException ex) {
            return ResponseEntity.status(404).body(ApiResponse.error(ex.getMessage()));
        }
    }
}

package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.InventoryOptimizationDto;
import com.utecoffe.service.InventoryOptimizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryRestController {

    @Autowired
    private InventoryOptimizationService inventoryOptimizationService;

    @Autowired
    private com.utecoffe.service.InventoryService inventoryService;

    @Autowired
    private com.utecoffe.service.PerishableInventoryRoutingService perishableInventoryRoutingService;

    @Autowired
    private com.utecoffe.service.MultiStoreTransshipmentService multiStoreTransshipmentService;

    @Autowired
    private com.utecoffe.service.CoffeeBlendOptimizationService coffeeBlendOptimizationService;

    @Autowired
    private com.utecoffe.service.RoasteryBatchSchedulingService roasteryBatchSchedulingService;

    @Autowired
    private com.utecoffe.service.ColdChainBinPackingService coldChainBinPackingService;

    @Autowired
    private com.utecoffe.service.BeanHopperSlottingService beanHopperSlottingService;

    @Autowired
    private com.utecoffe.service.NewsvendorRiskPoolingService newsvendorRiskPoolingService;

    @Autowired
    private com.utecoffe.service.CusumShrinkageMonitorService cusumShrinkageMonitorService;

    @Autowired
    private com.utecoffe.service.RoastCurvePidControlService roastCurvePidControlService;

    @Autowired
    private com.utecoffe.service.MultiEchelonSafetyStockService multiEchelonSafetyStockService;

    @Autowired
    private com.utecoffe.service.BoundedProcurementKnapsackService boundedProcurementKnapsackService;

    @Autowired
    private com.utecoffe.service.AcousticRoastSpectralService acousticRoastSpectralService;

    @GetMapping("/roast-acoustic-fft")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.AcousticFirstCrackDto>> getRoastAcousticFft(
            @RequestParam(defaultValue = "64") int windowSamples) {
        return ResponseEntity.ok(ApiResponse.success(
                acousticRoastSpectralService.analyzeFirstCrackSpectrum(windowSamples),
                "Phân tích phổ âm thanh FFT/DFT phát hiện tiếng nứt đầu mẻ rang (First Crack)"));
    }

    @GetMapping("/budgeted-restock/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ProcurementKnapsackPlanDto>> getBudgetedRestock(
            @PathVariable Long storeId,
            @RequestParam(required = false) java.math.BigDecimal dailyBudgetVnd) {
        return ResponseEntity.ok(ApiResponse.success(
                boundedProcurementKnapsackService.optimizeBudgetedRestock(storeId, dailyBudgetVnd),
                "Phân bổ đơn mua PO khẩn cấp tối ưu trong giới hạn ngân sách bằng Bounded Knapsack DP"));
    }

    @GetMapping("/roast-pid-curve")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.RoastCurvePidProfileDto>> getRoastPidCurve(
            @RequestParam(required = false) String originLot,
            @RequestParam(defaultValue = "12") int durationMin) {
        return ResponseEntity.ok(ApiResponse.success(
                roastCurvePidControlService.simulatePidRoastProfile(originLot, durationMin),
                "Mô phỏng đường cong nhiệt rang PID vòng kín bảo toàn hương vị Micro-Lot"));
    }

    @GetMapping("/multi-echelon-gsm")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MultiEchelonInventoryDto>> getMultiEchelonGsm(
            @RequestParam(defaultValue = "1.96") double serviceZ) {
        return ResponseEntity.ok(ApiResponse.success(
                multiEchelonSafetyStockService.optimizeClarkScarfEchelon(serviceZ),
                "Tối ưu tồn kho an toàn đa tầng Clark-Scarf Guaranteed Service Model"));
    }

    @GetMapping("/cusum-shrinkage/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.IngredientCusumAuditDto>> getCusumShrinkage(
            @PathVariable Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                cusumShrinkageMonitorService.monitorShrinkageCusum(storeId),
                "Phát hiện trôi định lượng & hao hụt nguyên liệu bằng biểu đồ Page CUSUM"));
    }

    @GetMapping("/cold-chain-packing/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ColdChainPackingPlanDto>> getColdChainPacking(
            @PathVariable Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                coldChainBinPackingService.optimizeColdStorageAndShowcase(storeId),
                "Tối ưu kho lạnh phân tầng nhiệt độ theo Best-Fit Decreasing Bin Packing"));
    }

    @GetMapping("/hopper-plan/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.GrinderHopperPlanDto>> getHopperPlan(
            @PathVariable Long storeId,
            @RequestParam(defaultValue = "3") int hopperCount) {
        return ResponseEntity.ok(ApiResponse.success(
                beanHopperSlottingService.optimizeGrinderHoppers(storeId, hopperCount),
                "Tối ưu phân bổ phễu xay hạt cà phê (Teitz-Bart p-Median Swap)"));
    }

    @GetMapping("/newsvendor-pooling")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.NewsvendorPoolingDto>> getNewsvendorPooling() {
        return ResponseEntity.ok(ApiResponse.success(
                newsvendorRiskPoolingService.optimizeNewsvendorRiskPooling(),
                "Tối ưu lượng đặt hàng báo mới Newsvendor & phân tích hiệu ứng Square-Root Risk Pooling"));
    }

    @GetMapping("/roastery-lot-sizing")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.RoasteryLotSizingPlanDto>> getRoasteryLotSizingPlan(
            @RequestParam(defaultValue = "10") int horizonDays,
            @RequestParam(defaultValue = "85.0") double maxDailyDrumKg) {
        return ResponseEntity.ok(ApiResponse.success(
                roasteryBatchSchedulingService.optimizeRoasteryLotSizing(horizonDays, maxDailyDrumKg),
                "Lịch rang hạt trung tâm tối ưu Wagner-Whitin DP & phân bổ hạt rang đa chi nhánh theo KKT"));
    }

    @GetMapping("/transshipment-plan")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto>> getLateralTransshipmentPlan() {
        return ResponseEntity.ok(ApiResponse.success(
                multiStoreTransshipmentService.optimizeLateralTransshipments(),
                "Kế hoạch điều chuyển nguyên liệu tối ưu chi phí giữa các chi nhánh UTECoffe"));
    }

    @GetMapping("/blend-optimizer")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CoffeeBlendFormulaDto>> getRoasteryBlendPlan(
            @RequestParam(defaultValue = "4.0") double acidity,
            @RequestParam(defaultValue = "3.8") double body,
            @RequestParam(defaultValue = "4.3") double sweetness,
            @RequestParam(defaultValue = "2.2") double bitterness,
            @RequestParam(defaultValue = "4.6") double aroma,
            @RequestParam(defaultValue = "230.0") double caffeineMg,
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                coffeeBlendOptimizationService.optimizeSpecialtyBlend(acidity, body, sweetness, bitterness, aroma, caffeineMg, storeId),
                "Công thức phối trộn mẻ rang đặc sản tối ưu theo FISTA Simplex"));
    }

    @GetMapping("/perishable-po/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PerishableInventoryPlanDto>> getPerishableReplenishmentPlan(
            @PathVariable Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                perishableInventoryRoutingService.optimizePerishableReplenishment(storeId),
                " Tối ưu vòng đời nguyên liệu dễ hỏng Weibull & gom đơn đặt hàng nhà cung cấp theo FEFO"));
    }

    @GetMapping("/optimization")
    public ResponseEntity<ApiResponse<List<InventoryOptimizationDto>>> getInventoryOptimization(
            @RequestParam(value = "storeId", required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryOptimizationService.analyzeStoreInventory(storeId),
                "Phan tich ton kho toi uu hoa theo mo hinh kinh te EOQ va ROP"));
    }

    @GetMapping("/health/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.InventoryHealthDto>> getInventoryHealth(
            @PathVariable Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.getStoreInventoryHealth(storeId),
                "Báo cáo sức khỏe tồn kho và khuyến nghị nhập hàng nguyên liệu"));
    }
}

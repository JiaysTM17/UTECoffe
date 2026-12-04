package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.StoreDistanceDto;
import com.utecoffe.entity.Store;
import com.utecoffe.service.StoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
public class StoreRestController {

    @Autowired
    private StoreService storeService;

    @Autowired
    private com.utecoffe.service.SpatialHuffGravityService spatialHuffGravityService;

    @Autowired
    private com.utecoffe.service.LaborEfficiencyFrontierService laborEfficiencyFrontierService;

    @Autowired
    private com.utecoffe.service.MinimumSpanningStoreNetworkService minimumSpanningStoreNetworkService;

    @Autowired
    private com.utecoffe.service.BellmanFordTransferRelayService bellmanFordTransferRelayService;

    @Autowired
    private com.utecoffe.service.KMeansStoreClusterService kMeansStoreClusterService;

    @GetMapping("/archetype-clusters")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreTopologyClustersDto>> getArchetypeClusters(
            @RequestParam(defaultValue = "3") int kClusters) {
        int safeK = Math.max(1, Math.min(10, kClusters));
        return ResponseEntity.ok(ApiResponse.success(
                kMeansStoreClusterService.clusterStoreArchetypes(safeK),
                "Phân cụm chi nhánh theo mô hình vận hành bằng K-Means++ & Silhouette"));
    }

    @GetMapping("/transfer-relays/{sourceStoreId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BranchTransferRelayDto>> getTransferRelays(
            @PathVariable Long sourceStoreId) {
        return ResponseEntity.ok(ApiResponse.success(
                bellmanFordTransferRelayService.computeMinCostTransferRelays(sourceStoreId),
                "Tìm tuyến trung chuyển lạnh đa chặng Bellman-Ford tối thiểu hóa cước & hư hao"));
    }

    @GetMapping("/supply-mst")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreSupplyBackboneDto>> getSupplyMstBackbone() {
        return ResponseEntity.ok(ApiResponse.success(
                minimumSpanningStoreNetworkService.computeColdChainMstBackbone(),
                "Xây dựng cây khung nhỏ nhất (Kruskal MST) tối ưu tuyến xe lạnh liên chi nhánh"));
    }

    @GetMapping("/catchment-gravity")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SpatialHuffCatchmentDto>> getCatchmentGravity(
            @RequestParam(defaultValue = "1.15") double alpha,
            @RequestParam(defaultValue = "1.75") double lambda) {
        double safeAlpha = Double.isFinite(alpha) ? Math.max(0.1, Math.min(5.0, alpha)) : 1.15;
        double safeLambda = Double.isFinite(lambda) ? Math.max(0.1, Math.min(5.0, lambda)) : 1.75;
        return ResponseEntity.ok(ApiResponse.success(
                spatialHuffGravityService.evaluateCatchmentAndOptimalExpansion(safeAlpha, safeLambda),
                "Phân tích thị phần vùng phủ sóng trọng lực Huff & đề xuất tọa độ mở chi nhánh mới tối ưu"));
    }

    @GetMapping("/dea-benchmark")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreDeaBenchmarkDto>> getDeaBenchmark() {
        return ResponseEntity.ok(ApiResponse.success(
                laborEfficiencyFrontierService.evaluateDeaStoreFrontier(),
                "Đánh giá đường biên hiệu quả chi nhánh theo Data Envelopment Analysis (DEA CCR)"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Store>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(storeService.getAllActiveStores(), "Danh sach chi nhanh UTECoffe"));
    }

    @GetMapping("/nearest")
    public ResponseEntity<ApiResponse<List<StoreDistanceDto>>> getNearest(@RequestParam double lat, @RequestParam double lng) {
        if (!Double.isFinite(lat) || lat < -90.0 || lat > 90.0 || !Double.isFinite(lng) || lng < -180.0 || lng > 180.0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Tọa độ lat/lng không hợp lệ."));
        }
        return ResponseEntity.ok(ApiResponse.success(storeService.findNearestStoresWithDistance(lat, lng), "Danh sách chi nhánh gần bạn nhất"));
    }

    @GetMapping("/{storeId}/operating-status")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreOperatingStatusDto>> getOperatingStatus(@PathVariable Long storeId) {
        com.utecoffe.dto.response.StoreOperatingStatusDto status = storeService.getStoreOperatingStatus(storeId);
        return ResponseEntity.ok(ApiResponse.success(status, "Hiện trạng giờ mở cửa và năng lực phục vụ chi nhánh"));
    }
}

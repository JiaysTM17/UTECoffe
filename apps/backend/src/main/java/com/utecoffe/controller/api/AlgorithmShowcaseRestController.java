package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.CouponKnapsackResultDto;
import com.utecoffe.dto.response.CrossSellRecommendationDto;
import com.utecoffe.dto.response.DynamicPricingResultDto;
import com.utecoffe.dto.response.TasteMatchResultDto;
import com.utecoffe.service.CouponOptimizationService;
import com.utecoffe.service.DynamicPricingService;
import com.utecoffe.service.IdempotencyService;
import com.utecoffe.service.MarketBasketAnalysisService;
import com.utecoffe.service.TasteProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/algorithms")
@Tag(name = "Advanced Enterprise Algorithms", description = "Showcase of mathematical & computer science algorithms: Dynamic Pricing, Apriori, 0/1 Knapsack, Idempotency, Token Bucket & Cosine Taste Matching")
public class AlgorithmShowcaseRestController {

    private final DynamicPricingService dynamicPricingService;
    private final MarketBasketAnalysisService marketBasketAnalysisService;
    private final CouponOptimizationService couponOptimizationService;
    private final IdempotencyService idempotencyService;
    private final TasteProfileService tasteProfileService;
    private final com.utecoffe.service.DeliveryOptimizationService deliveryOptimizationService;
    private final com.utecoffe.service.CustomerIntelligenceService customerIntelligenceService;
    private final com.utecoffe.service.PredictiveSupplyChainService predictiveSupplyChainService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.RouteOptimizationService routeOptimizationService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.FraudDetectionService fraudDetectionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.WorkforceSchedulingService workforceSchedulingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.PerishableInventoryRoutingService perishableInventoryRoutingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ContextualRecommendationService contextualRecommendationService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MenuEngineeringService menuEngineeringService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ReservationYieldService reservationYieldService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.CoffeeBlendOptimizationService coffeeBlendOptimizationService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MultiStoreTransshipmentService multiStoreTransshipmentService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.OperationalAnomalyDetectionService operationalAnomalyDetectionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.CustomerLifetimeValueService customerLifetimeValueService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.StableMatchingDispatchService stableMatchingDispatchService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MerkleLedgerIntegrityService merkleLedgerIntegrityService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MonteCarloSimulationService monteCarloSimulationService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SmartComboBundleService smartComboBundleService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BeverageThermodynamicsService beverageThermodynamicsService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.RoasteryBatchSchedulingService roasteryBatchSchedulingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BayesianPriceElasticityService bayesianPriceElasticityService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.CaffeinePharmacokineticsService caffeinePharmacokineticsService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SpatialHuffGravityService spatialHuffGravityService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.GraphFraudRingDetectionService graphFraudRingDetectionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SeatingBidPriceRevenueService seatingBidPriceRevenueService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ThompsonSamplingPromoService thompsonSamplingPromoService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.HmmCustomerStateService hmmCustomerStateService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ClarkeWrightFleetService clarkeWrightFleetService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MenuDemandShiftService menuDemandShiftService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.JohnsonFlowShopKdsService johnsonFlowShopKdsService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.HungarianDispatchService hungarianDispatchService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SvdLatentFactorRecommenderService svdLatentFactorRecommenderService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ColdChainBinPackingService coldChainBinPackingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ConformalRevenueForecastService conformalRevenueForecastService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BeanHopperSlottingService beanHopperSlottingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.LaborEfficiencyFrontierService laborEfficiencyFrontierService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.StreamingSketchAnalyticsService streamingSketchAnalyticsService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.NewsvendorRiskPoolingService newsvendorRiskPoolingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ProductAffinitiesCommunityService productAffinitiesCommunityService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.VickreyComboAuctionService vickreyComboAuctionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.EspressoExtractionKalmanService espressoExtractionKalmanService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ErlangStaffingQueueService erlangStaffingQueueService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.PageRankMenuInfluenceService pageRankMenuInfluenceService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.CusumShrinkageMonitorService cusumShrinkageMonitorService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.RoastCurvePidControlService roastCurvePidControlService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MultiEchelonSafetyStockService multiEchelonSafetyStockService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.KaplanMeierChurnSurvivalService kaplanMeierChurnSurvivalService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ColdBrewSteepDiffusionService coldBrewSteepDiffusionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.QuadraticMarkowitzMenuService quadraticMarkowitzMenuService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MinimumSpanningStoreNetworkService minimumSpanningStoreNetworkService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.WilcoxonAbCampaignTestService wilcoxonAbCampaignTestService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SpectralMenuEmbeddingService spectralMenuEmbeddingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ExponentialMovingEwmaBaristaService exponentialMovingEwmaBaristaService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.WeightedShiftSetCoverService weightedShiftSetCoverService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BoundedProcurementKnapsackService boundedProcurementKnapsackService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SeasonalHoltWintersDaypartService seasonalHoltWintersDaypartService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BellmanFordTransferRelayService bellmanFordTransferRelayService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.PrincipalComponentMenuPcaService principalComponentMenuPcaService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.WsptQueueAdmissionPacingService wsptQueueAdmissionPacingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.EdmondsKarpBarFlowService edmondsKarpBarFlowService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ContextualLinUcbPairingService contextualLinUcbPairingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ShapleyBundleAttributionService shapleyBundleAttributionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.AcousticRoastSpectralService acousticRoastSpectralService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ParetoSkylineMenuService paretoSkylineMenuService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.EspressoEquipmentMdpService espressoEquipmentMdpService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.KMeansStoreClusterService kMeansStoreClusterService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.TopologicalPrepDagService topologicalPrepDagService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.NaiveBayesReviewSentimentService naiveBayesReviewSentimentService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ChebyshevBlendCenterService chebyshevBlendCenterService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BayesianChangepointDemandService bayesianChangepointDemandService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.Tsp2OptDeliveryService tsp2OptDeliveryService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.NmfRoastFlavorTopicService nmfRoastFlavorTopicService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.PollaczekKhinchineQueueService pollaczekKhinchineQueueService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.LagrangianInventoryBalancerService lagrangianInventoryBalancerService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.Exp3AdversarialStoreRouterService exp3AdversarialStoreRouterService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SinkhornOptimalTransportService sinkhornOptimalTransportService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.FloydWarshallStoreNetworkService floydWarshallStoreNetworkService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.LogisticNoShowCalibratorService logisticNoShowCalibratorService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BaristaLearningCurveService baristaLearningCurveService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SimulatedAnnealingRoastService simulatedAnnealingRoastService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.MenuCannibalizationOdeService menuCannibalizationOdeService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.IsolationForestFraudService isolationForestFraudService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.SupplyBomTarjanService supplyBomTarjanService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.DynamicTimeWarpingTrafficService dynamicTimeWarpingTrafficService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.KernelDensityTicketService kernelDensityTicketService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.KdsSequenceAlignmentService kdsSequenceAlignmentService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.GradientBoostedUpsellService gradientBoostedUpsellService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.JacobiMenuCorrelationService jacobiMenuCorrelationService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.AStarDeliveryGridService aStarDeliveryGridService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.BranchAndBoundDispatchService branchAndBoundDispatchService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.GaussianProcessSeatingService gaussianProcessSeatingService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.WelchExperimentTestService welchExperimentTestService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.HuffmanTicketCodecService huffmanTicketCodecService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.NelderMeadBrewService nelderMeadBrewService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.ParticleSwarmRoastService particleSwarmRoastService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.RidgeDemandRegressionService ridgeDemandRegressionService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.AgglomerativeFlavorClusterService agglomerativeFlavorClusterService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.DinicColdChainFlowService dinicColdChainFlowService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.utecoffe.service.VcgShelfPlacementService vcgShelfPlacementService;

    public AlgorithmShowcaseRestController(DynamicPricingService dynamicPricingService,
                                           MarketBasketAnalysisService marketBasketAnalysisService,
                                           CouponOptimizationService couponOptimizationService,
                                           IdempotencyService idempotencyService,
                                           TasteProfileService tasteProfileService,
                                           com.utecoffe.service.DeliveryOptimizationService deliveryOptimizationService,
                                           com.utecoffe.service.CustomerIntelligenceService customerIntelligenceService,
                                           com.utecoffe.service.PredictiveSupplyChainService predictiveSupplyChainService) {
        this.dynamicPricingService = dynamicPricingService;
        this.marketBasketAnalysisService = marketBasketAnalysisService;
        this.couponOptimizationService = couponOptimizationService;
        this.idempotencyService = idempotencyService;
        this.tasteProfileService = tasteProfileService;
        this.deliveryOptimizationService = deliveryOptimizationService;
        this.customerIntelligenceService = customerIntelligenceService;
        this.predictiveSupplyChainService = predictiveSupplyChainService;
    }

    @Operation(summary = "Calculate Dynamic Price for all products (Yield Management)")
    @GetMapping("/dynamic-pricing")
    public ResponseEntity<ApiResponse<List<DynamicPricingResultDto>>> getDynamicPricing() {
        List<DynamicPricingResultDto> data = dynamicPricingService.evaluateStorewidePricing();
        return ResponseEntity.ok(ApiResponse.success(data, "Cập nhật bảng giá ưu đãi theo thời điểm thành công"));
    }

    @Operation(summary = "Market Basket Analysis & Product Pairing (Apriori Algorithm)")
    @GetMapping("/cross-sell/{productId}")
    public ResponseEntity<ApiResponse<List<CrossSellRecommendationDto>>> getCrossSell(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "4") int limit) {
        List<CrossSellRecommendationDto> data = marketBasketAnalysisService.getRecommendationsForProduct(productId, limit);
        return ResponseEntity.ok(ApiResponse.success(data, "Gợi ý kết hợp món thưởng thức hoàn hảo"));
    }

    public static class CouponKnapsackRequest {
        private BigDecimal subtotal;
        private BigDecimal shippingFee;
        private Long userId;
        private List<String> couponCodes;

        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

        public BigDecimal getShippingFee() { return shippingFee; }
        public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public List<String> getCouponCodes() { return couponCodes; }
        public void setCouponCodes(List<String> couponCodes) { this.couponCodes = couponCodes; }
    }

    @Operation(summary = "Optimal Voucher Stacking (Multiple-Choice 0/1 Knapsack Dynamic Programming)")
    @PostMapping("/coupon-knapsack")
    public ResponseEntity<ApiResponse<CouponKnapsackResultDto>> optimizeCoupons(
            @RequestBody CouponKnapsackRequest request) {
        CouponKnapsackResultDto result = couponOptimizationService.findOptimalCouponCombinationForUser(
                request.getSubtotal(),
                request.getShippingFee(),
                request.getCouponCodes(),
                request.getUserId());
        return ResponseEntity.ok(ApiResponse.success(result, "Tối ưu hóa mã giảm giá thành công"));
    }

    @Operation(summary = "Specialty Coffee Palate Matching (5D Vector Cosine Similarity)")
    @GetMapping("/palate-match")
    public ResponseEntity<ApiResponse<List<TasteMatchResultDto>>> matchPalate(
            @RequestParam(defaultValue = "3.5") double acidity,
            @RequestParam(defaultValue = "3.5") double body,
            @RequestParam(defaultValue = "4.0") double sweetness,
            @RequestParam(defaultValue = "2.5") double bitterness,
            @RequestParam(defaultValue = "4.5") double aroma,
            @RequestParam(defaultValue = "5") int limit) {
        List<TasteMatchResultDto> matches = tasteProfileService.matchPalate(acidity, body, sweetness, bitterness, aroma, limit);
        return ResponseEntity.ok(ApiResponse.success(matches, "Khớp vị giác cà phê đặc sản thành công"));
    }

    @Operation(summary = "Filter Specialty Coffees by Roast Degree & Tasting Notes")
    @GetMapping("/flavor-filter")
    public ResponseEntity<ApiResponse<List<TasteMatchResultDto>>> filterFlavors(
            @RequestParam(required = false) String roastLevel,
            @RequestParam(required = false) String flavor,
            @RequestParam(defaultValue = "6") int limit) {
        List<TasteMatchResultDto> results = tasteProfileService.filterByRoastAndNotes(roastLevel, flavor, limit);
        return ResponseEntity.ok(ApiResponse.success(results, "Lọc hương vị & độ rang thành công"));
    }

    @Operation(summary = "Verify Rate Limit Status (Token Bucket Algorithm)")
    @GetMapping("/rate-limit-check")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkRateLimit(
            @RequestParam(defaultValue = "demo-client") String clientId) {
        boolean allowed = idempotencyService.tryAcquireRateLimitToken(clientId);
        Map<String, Object> data = Map.of(
                "clientId", clientId,
                "tokenAcquired", allowed,
                "status", allowed ? "ALLOWED (HTTP 200)" : "RATE_LIMITED (HTTP 429)"
        );
        return ResponseEntity.ok(ApiResponse.success(data, "Kiểm tra an toàn kết nối hoàn tất"));
    }

    @Operation(summary = "Delivery ETA & Barista Queue Optimization (Haversine & M/M/c Erlang-C Queueing Model)")
    @GetMapping("/delivery-eta")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DeliveryOptimizationDto>> calculateDeliveryEta(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon,
            @RequestParam(defaultValue = "01 Võ Văn Ngân, Thủ Đức") String address) {
        com.utecoffe.dto.response.DeliveryOptimizationDto dto = deliveryOptimizationService.calculateDeliveryEstimate(storeId, lat, lon, address);
        return ResponseEntity.ok(ApiResponse.success(dto, "Tính toán lộ trình & hàng đợi Barista hoàn tất"));
    }

    @Operation(summary = "Customer RFM Segmentation & Churn Risk Prediction (Exponential Decay Model)")
    @GetMapping("/rfm-churn")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CustomerIntelligenceSummaryDto>> analyzeRfmChurn() {
        com.utecoffe.dto.response.CustomerIntelligenceSummaryDto summary = customerIntelligenceService.analyzeCustomerSegments();
        return ResponseEntity.ok(ApiResponse.success(summary, "Phân khúc khách hàng RFM & dự báo nguy cơ rời bỏ hoàn tất"));
    }

    @Operation(summary = "Ingredient Demand Forecasting (Holt-Winters Triple Exponential Smoothing & Safety Stock)")
    @GetMapping("/demand-forecast")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SupplyChainForecastSummaryDto>> forecastDemand(
            @RequestParam(defaultValue = "1") Long storeId) {
        com.utecoffe.dto.response.SupplyChainForecastSummaryDto forecast = predictiveSupplyChainService.forecastStoreDemand(storeId);
        return ResponseEntity.ok(ApiResponse.success(forecast, "Dự báo nhu cầu nguyên vật liệu Holt-Winters hoàn tất"));
    }

    @Operation(summary = "Multi-stop Shipper Route Planning (Nearest-Neighbor + 2-opt TSP & Freshness Decay)")
    @GetMapping("/delivery-route")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DeliveryRoutePlanDto>> planDeliveryRoute(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                routeOptimizationService.planStoreDeliveryRoute(storeId), "Tối ưu lộ trình giao hàng nhiều điểm hoàn tất"));
    }

    @Operation(summary = "Order Fraud / Abuse Risk Scoring (Bayesian z-score + Logistic model)")
    @GetMapping("/fraud-risk/{orderId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.OrderRiskAssessmentDto>> assessFraud(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.success(
                fraudDetectionService.assessOrder(orderId), "Đánh giá rủi ro đơn hàng hoàn tất"));
    }

    @Operation(summary = "Barista Workforce Shift Roster Optimization (M/M/c Erlang-C Tail-Probability SLA Solver)")
    @GetMapping("/workforce-schedule")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.WorkforceSchedulePlanDto>> optimizeWorkforce(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(defaultValue = "5.0") double targetSlaMinutes,
            @RequestParam(defaultValue = "0.10") double maxWaitProbability) {
        return ResponseEntity.ok(ApiResponse.success(
                workforceSchedulingService.optimizeStoreShiftRoster(storeId, targetSlaMinutes, maxWaitProbability),
                "Tối ưu định biên nhân sự Barista theo mô hình Erlang-C thành công"));
    }

    @Operation(summary = "Perishable F&B Shelf-Life Weibull Decay, Coffee Degassing & Multi-Supplier FEFO PO Optimizer")
    @GetMapping("/perishable-inventory")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PerishableInventoryPlanDto>> optimizePerishableInventory(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                perishableInventoryRoutingService.optimizePerishableReplenishment(storeId),
                "Phân tích vòng đời nguyên liệu Weibull, đường cong degassing hạt rang và gom đơn PO FEFO hoàn tất"));
    }

    @Operation(summary = "Hybrid Collaborative Filtering + 5D Sensory + Circadian UCB1 Contextual Recommender")
    @GetMapping("/contextual-recommendations")
    public ResponseEntity<ApiResponse<List<com.utecoffe.dto.response.ContextualRecommendationDto>>> getContextualRecommendations(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer hour,
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                contextualRecommendationService.recommendForContext(userId, hour, limit),
                "Gợi ý cá nhân hóa kết hợp lọc cộng tác Item-Item, nhịp sinh học và UCB1 hoàn tất"));
    }

    @Operation(summary = "Kasavana-Smith Menu Engineering Matrix + BOM Costing & Price Elasticity Optimizer")
    @GetMapping("/menu-engineering")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuEngineeringReportDto>> analyzeMenuEngineering(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                menuEngineeringService.analyzeMenuPortfolio(storeId),
                "Phân tích ma trận kỹ thuật thực đơn Kasavana-Smith và tối ưu biên lợi nhuận hoàn tất"));
    }

    @Operation(summary = "Sweep-Line Interval Graph Coloring & Beta-Binomial No-Show Table Slot Yield Optimizer")
    @GetMapping("/reservation-yield")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ReservationYieldPlanDto>> optimizeReservationYield(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(defaultValue = "4") int guestCount,
            @RequestParam(required = false) String desiredTime,
            @RequestParam(required = false) Long userId) {
        java.time.LocalDateTime parsedTime = null;
        if (desiredTime != null && !desiredTime.isBlank()) {
            try {
                parsedTime = java.time.LocalDateTime.parse(desiredTime);
            } catch (Exception ex) {
                throw new IllegalArgumentException("Định dạng thời gian mong muốn không hợp lệ (ISO-8601)");
            }
        }
        return ResponseEntity.ok(ApiResponse.success(
                reservationYieldService.optimizeReservationSlots(storeId, guestCount, parsedTime, userId),
                "Tối ưu khung giờ đặt bàn bằng tô màu đồ thị khoảng và mô hình xác suất vắng mặt Beta-Binomial hoàn tất"));
    }

    @Operation(summary = "Specialty Coffee Blend Simplex Optimizer (FISTA Accelerated Projected Gradient + Duchi Simplex Projection)")
    @GetMapping("/coffee-blend-optimizer")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CoffeeBlendFormulaDto>> optimizeCoffeeBlend(
            @RequestParam(defaultValue = "4.2") double acidity,
            @RequestParam(defaultValue = "3.6") double body,
            @RequestParam(defaultValue = "4.4") double sweetness,
            @RequestParam(defaultValue = "2.0") double bitterness,
            @RequestParam(defaultValue = "4.7") double aroma,
            @RequestParam(defaultValue = "225.0") double caffeineMg,
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                coffeeBlendOptimizationService.optimizeSpecialtyBlend(acidity, body, sweetness, bitterness, aroma, caffeineMg, storeId),
                "Tối ưu tỷ lệ phối trộn hạt cà phê đặc sản trên đơn hình xác suất hoàn tất"));
    }

    @Operation(summary = "Multi-Store Lateral Inventory Transshipment Network Flow (Vogel's Approximation Method VAM)")
    @GetMapping("/lateral-transshipment")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto>> optimizeLateralTransshipment() {
        return ResponseEntity.ok(ApiResponse.success(
                multiStoreTransshipmentService.optimizeLateralTransshipments(),
                "Cân bằng điều chuyển nguyên liệu ngang hàng giữa các chi nhánh theo thuật toán VAM hoàn tất"));
    }

    @Operation(summary = "Operational & Revenue Anomaly Detection (Page's Two-Sided CUSUM + MAD + Wald's SPRT)")
    @GetMapping("/operational-anomalies")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.OperationalAnomalyReportDto>> detectOperationalAnomalies(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                operationalAnomalyDetectionService.detectOperationalAnomalies(storeId),
                "Giám sát bất thường vận hành bằng biểu đồ CUSUM, MAD Z-Score và kiểm định tuần tự SPRT hoàn tất"));
    }

    @Operation(summary = "Markov Chain Customer Lifecycle Transition Matrix & Discounted 12-Month CLV")
    @GetMapping("/markov-clv")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MarkovClvSummaryDto>> analyzeMarkovClv(
            @RequestParam(defaultValue = "12") int horizonMonths) {
        return ResponseEntity.ok(ApiResponse.success(
                customerLifetimeValueService.evaluatePortfolioMarkovClv(horizonMonths),
                "Dự báo giá trị vòng đời khách hàng (CLV) theo chuỗi Markov rời rạc hoàn tất"));
    }

    @Operation(summary = "Gale-Shapley Deferred Acceptance Stable Matching for Barista Stations & Thermal Couriers")
    @GetMapping("/stable-matching-dispatch")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StableMatchingDispatchDto>> computeStableMatching(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                stableMatchingDispatchService.computeStableStoreDispatch(storeId),
                "Ghép cặp ổn định Gale-Shapley không cặp chặn cho quầy Barista & Shipper hoàn tất"));
    }

    @Operation(summary = "RFC-6962 SHA-256 Merkle Tree Financial & Loyalty Ledger Inclusion Proof Verifier")
    @GetMapping("/merkle-audit-proof")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MerkleAuditProofDto>> verifyMerkleLedger(
            @RequestParam(defaultValue = "PAYMENTS") String scope,
            @RequestParam(defaultValue = "0") int leafIndex) {
        return ResponseEntity.ok(ApiResponse.success(
                merkleLedgerIntegrityService.auditLedgerAndGenerateProof(scope, leafIndex),
                "Xác thực toàn vẹn sổ cái giao dịch bằng cây băm mật mã SHA-256 Merkle hoàn tất"));
    }

    @Operation(summary = "Discrete-Event Monte Carlo Rush-Hour Queueing & BOM Stockout Risk Simulator (VaR_95 / CVaR_95)")
    @GetMapping("/monte-carlo-rush")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MonteCarloRushSimulationDto>> simulateMonteCarloRush(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(defaultValue = "3") int activeBaristas,
            @RequestParam(defaultValue = "120") int windowMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                monteCarloSimulationService.simulatePeakRushRisk(storeId, activeBaristas, windowMinutes),
                "Mô phỏng rủi ro giờ cao điểm Monte Carlo (VaR_95 & CVaR_95) hoàn tất"));
    }

    @Operation(summary = "3D Multi-Objective Pareto Skyline + TOPSIS Optimal Coffee & Pastry Bundle Synthesizer")
    @GetMapping("/pareto-combo-bundles")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SmartComboBundleDto>> synthesizeParetoCombos(
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                smartComboBundleService.synthesizeParetoCombos(limit),
                "Tổng hợp gói Combo tối ưu đa mục tiêu Pareto Skyline & TOPSIS hoàn tất"));
    }

    @Operation(summary = "Newton's Law of Cooling / Ice-Melt Dilution & SCA Gold Cup TDS Extraction Kinetics")
    @GetMapping("/beverage-thermodynamics")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BeverageThermodynamicsDto>> simulateThermodynamics(
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "20") int transitMinutes,
            @RequestParam(defaultValue = "32.0") double ambientTempC,
            @RequestParam(defaultValue = "true") boolean thermalBag) {
        return ResponseEntity.ok(ApiResponse.success(
                beverageThermodynamicsService.simulateBeverageThermalAndTdsKinetics(productId, transitMinutes, ambientTempC, thermalBag),
                "Mô phỏng động học truyền nhiệt Newton & bảo toàn chiết xuất SCA Gold Cup hoàn tất"));
    }

    @Operation(summary = "Wagner-Whitin Exact O(T^2) DP Roastery Lot-Sizing + Maillard Shrinkage & KKT Multi-Store Allocation")
    @GetMapping("/roastery-lot-sizing")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.RoasteryLotSizingPlanDto>> optimizeRoasteryLotSizing(
            @RequestParam(defaultValue = "10") int horizonDays,
            @RequestParam(defaultValue = "85.0") double maxDailyDrumKg) {
        return ResponseEntity.ok(ApiResponse.success(
                roasteryBatchSchedulingService.optimizeRoasteryLotSizing(horizonDays, maxDailyDrumKg),
                "Tối ưu lịch rang hạt trung tâm Wagner-Whitin DP & phân bổ cân bằng biên KKT hoàn tất"));
    }

    @Operation(summary = "Bayesian Ridge Price Elasticity + Lerner Optimal Markup + Gallego-van Ryzin Perishable Markdown DP")
    @GetMapping("/elasticity-markdown")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ElasticityMarkdownPlanDto>> optimizeElasticityMarkdown(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(required = false) Integer hour) {
        return ResponseEntity.ok(ApiResponse.success(
                bayesianPriceElasticityService.optimizeStoreMarkdownAndElasticity(storeId, hour),
                "Tối ưu định giá linh hoạt theo độ co giãn cầu Lerner & quy hoạch động thanh lý cuối ngày Gallego-van Ryzin hoàn tất"));
    }

    @Operation(summary = "Bateman 1-Compartment Oral Absorption-Elimination Caffeine Pharmacokinetics & Sleep-Safe Recommender")
    @GetMapping("/caffeine-pharmacokinetics")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CaffeinePharmacokineticsDto>> analyzeCaffeinePharmacokinetics(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer currentHour,
            @RequestParam(defaultValue = "23") Integer targetBedtimeHour,
            @RequestParam(defaultValue = "5.0") Double halfLifeHours) {
        return ResponseEntity.ok(ApiResponse.success(
                caffeinePharmacokineticsService.analyzeCaffeineProfileAndRecommend(userId, currentHour, targetBedtimeHour, halfLifeHours),
                "Mô phỏng dược động học Caffeine Bateman & khuyến nghị đồ uống an toàn giấc ngủ hoàn tất"));
    }

    @Operation(summary = "Huff Probabilistic Spatial Retail Gravity Catchment, Cannibalization & Weiszfeld Flagship Site Locator")
    @GetMapping("/spatial-huff-gravity")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SpatialHuffCatchmentDto>> evaluateSpatialHuffGravity(
            @RequestParam(defaultValue = "1.15") double alpha,
            @RequestParam(defaultValue = "1.75") double lambda) {
        return ResponseEntity.ok(ApiResponse.success(
                spatialHuffGravityService.evaluateCatchmentAndOptimalExpansion(alpha, lambda),
                "Phân tích vùng phủ sóng trọng lực Huff, tỷ lệ xâm thực nội bộ & định vị chi nhánh mới Weiszfeld hoàn tất"));
    }

    @Operation(summary = "Graph-Theoretic Collusion Fraud-Ring Detector (Shared-Attribute Union-Find + Personalized PageRank)")
    @GetMapping("/fraud-ring-graph")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.FraudRingGraphReportDto>> detectFraudRings(
            @RequestParam(defaultValue = "200") int maxOrdersWindow) {
        return ResponseEntity.ok(ApiResponse.success(
                graphFraudRingDetectionService.detectCollusionFraudRings(maxOrdersWindow),
                "Phát hiện cụm tài khoản trục lợi voucher & đơn ảo bằng đồ thị thuộc tính chung và Personalized PageRank hoàn tất"));
    }

    @Operation(summary = "EMSR-b / Bid-Price Displacement DP + 1/e Optimal Stopping Table Yield Gatekeeper")
    @GetMapping("/table-bid-price")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.TableBidPriceControlDto>> computeTableBidPrice(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                seatingBidPriceRevenueService.computeBidPriceGating(storeId),
                "Kiểm soát doanh thu bàn bằng giá bóng Bid-Price DP và ngưỡng dừng tối ưu 1/e hoàn tất"));
    }

    @Operation(summary = "Bayesian Beta-Bernoulli Thompson Sampling Promotional Campaign Bandit")
    @GetMapping("/thompson-campaigns")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ThompsonSamplingCampaignDto>> optimizeCampaignBandits() {
        return ResponseEntity.ok(ApiResponse.success(
                thompsonSamplingPromoService.evaluateCampaignArms(),
                "Phân bổ lưu lượng chiến dịch ưu đãi tối ưu theo Bayesian Thompson Sampling hoàn tất"));
    }

    @Operation(summary = "3-State Hidden Markov Model (HMM) + Log-Space Viterbi Customer Drift Decoder")
    @GetMapping("/hmm-customer-states")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HmmCustomerStateReportDto>> decodeHmmCustomerStates(
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                hmmCustomerStateService.decodeCustomerCadenceStates(limit),
                "Giải mã chuỗi trạng thái ẩn hành vi khách hàng bằng thuật toán Viterbi HMM hoàn tất"));
    }

    @Operation(summary = "Capacitated Clarke-Wright Savings VRP Multi-Courier Thermal Fleet Dispatch")
    @GetMapping("/clarke-wright-fleet")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ClarkeWrightFleetPlanDto>> optimizeFleetDispatch(
            @RequestParam(defaultValue = "1") Long storeId,
            @RequestParam(defaultValue = "10") int maxCupsPerRider,
            @RequestParam(defaultValue = "35") int maxSlaMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                clarkeWrightFleetService.optimizeFleetDispatch(storeId, maxCupsPerRider, maxSlaMinutes),
                "Gom cụm định tuyến đa tài xế Clarke-Wright Savings VRP theo chuẩn nhiệt độ hoàn tất"));
    }

    @Operation(summary = "Jensen-Shannon Divergence + PSI + Mann-Kendall Menu Demand Drift Monitor")
    @GetMapping("/menu-demand-drift")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuDemandDriftDto>> analyzeMenuDemandDrift(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                menuDemandShiftService.analyzeDemandShiftAndTrends(limit),
                "Phân tích dịch chuyển cơ cấu nhu cầu thực đơn bằng Jensen-Shannon & Mann-Kendall hoàn tất"));
    }

    @Operation(summary = "Johnson's Exact O(N log N) Two-Stage Barista Flow-Shop Makespan Scheduling")
    @GetMapping("/kds-flow-shop")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.FlowShopMakespanPlanDto>> optimizeKdsFlowShop(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                johnsonFlowShopKdsService.optimizeBaristaFlowShop(storeId),
                "Lập lịch 2 công đoạn Barista tối thiểu hóa tổng thời gian hoàn thành theo định lý Johnson hoàn tất"));
    }

    @Operation(summary = "Kuhn-Munkres (Hungarian) O(N^3) Minimum-Weight Bipartite Courier-Order Assignment")
    @GetMapping("/hungarian-dispatch")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HungarianAssignmentPlanDto>> solveHungarianDispatch(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                hungarianDispatchService.solveOptimalRiderOrderAssignment(storeId),
                "Phân công ghép cặp shipper-đơn hàng chi phí nhỏ nhất bằng thuật toán Hungarian O(N^3) hoàn tất"));
    }

    @Operation(summary = "L2-Regularized Biased SVD Matrix Factorization (Coordinate ALS Latent Taste Recommender)")
    @GetMapping("/latent-factor-svd")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.LatentFactorRecommendationDto>> recommendViaSvd(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                svdLatentFactorRecommenderService.recommendViaAlsMatrixFactorization(userId, limit),
                "Khuyến nghị đồ uống từ phân rã ma trận nhân tử ẩn Biased SVD hoàn tất"));
    }

    @Operation(summary = "Thermal-Zone Segregated Best-Fit Decreasing (BFD) Cold-Chain Storage Bin Packing")
    @GetMapping("/cold-chain-packing")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ColdChainPackingPlanDto>> optimizeColdChainPacking(
            @RequestParam(defaultValue = "1") Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                coldChainBinPackingService.optimizeColdStorageAndShowcase(storeId),
                "Tối ưu sắp xếp kho lạnh & tủ bánh theo phân vùng nhiệt độ bằng Best-Fit Decreasing hoàn tất"));
    }

    @Operation(summary = "Holt Trend Smoothing + Distribution-Free Split Conformal Revenue Prediction Intervals")
    @GetMapping("/conformal-revenue-forecast")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ConformalForecastReportDto>> forecastConformalRevenue(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "0.10") double alpha) {
        return ResponseEntity.ok(ApiResponse.success(
                conformalRevenueForecastService.forecastRevenueWithConformalBounds(storeId, alpha),
                "Dự báo doanh thu & sản lượng 7 ngày kèm khoảng tin cậy phi tham số Split Conformal 90% hoàn tất"));
    }

    @Operation(summary = "Teitz-Bart p-Median Submodular Greedy + Swap Grinder Hopper Optimization")
    @GetMapping("/grinder-hopper-plan")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.GrinderHopperPlanDto>> getGrinderHopperPlan(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "3") int hopperCount) {
        return ResponseEntity.ok(ApiResponse.success(
                beanHopperSlottingService.optimizeGrinderHoppers(storeId, hopperCount),
                "Tối ưu phân bổ hạt vào phễu máy xay theo thuật toán Teitz-Bart p-Median Swap"));
    }

    @Operation(summary = "Data Envelopment Analysis (DEA CCR) Store Labor & Asset Efficiency Frontier")
    @GetMapping("/store-dea-efficiency")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreDeaBenchmarkDto>> getStoreDeaEfficiency() {
        return ResponseEntity.ok(ApiResponse.success(
                laborEfficiencyFrontierService.evaluateDeaStoreFrontier(),
                "Đánh giá đường biên hiệu quả chi nhánh theo Data Envelopment Analysis (DEA CCR)"));
    }

    @Operation(summary = "HyperLogLog Distinct Customer Estimation & Count-Min Sketch Heavy-Hitter Pairs")
    @GetMapping("/streaming-sketches")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StreamingSketchReportDto>> getStreamingSketches(
            @RequestParam(defaultValue = "8") int topK) {
        return ResponseEntity.ok(ApiResponse.success(
                streamingSketchAnalyticsService.computeStreamSketches(topK),
                "Phân tích luồng đơn hàng O(1) bộ nhớ bằng HyperLogLog & Count-Min Sketch"));
    }

    @Operation(summary = "Newsvendor Critical Fractile & Square-Root Hub Risk-Pooling Perishable Supply")
    @GetMapping("/newsvendor-risk-pooling")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.NewsvendorPoolingDto>> getNewsvendorRiskPooling() {
        return ResponseEntity.ok(ApiResponse.success(
                newsvendorRiskPoolingService.optimizeNewsvendorRiskPooling(),
                "Tối ưu nhập nguyên liệu tươi sống Newsvendor & phân tích gộp rủi ro Square-Root Risk Pooling"));
    }

    @Operation(summary = "Louvain Greedy Modularity Community Detection over Menu Co-Purchase Graph")
    @GetMapping("/menu-communities")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuCommunityGraphDto>> getMenuCommunities() {
        return ResponseEntity.ok(ApiResponse.success(
                productAffinitiesCommunityService.detectMenuCommunities(),
                "Phân cụm cộng đồng thực đơn theo thuật toán Louvain Modularity Maximization"));
    }

    @Operation(summary = "Vickrey-Clarke-Groves (VCG) Dominant-Strategy Combo Clearing Auction")
    @GetMapping("/vcg-combo-auction")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuBundleVickreyAuctionDto>> getVcgComboAuction() {
        return ResponseEntity.ok(ApiResponse.success(
                vickreyComboAuctionService.evaluateVcgComboAuction(),
                "Định giá & phân bổ combo đồ uống-bánh ngọt theo cơ chế đấu giá VCG trung thực"));
    }

    @Operation(summary = "Discrete-Time Kalman Filter for Espresso Burr Drift & Calibration")
    @GetMapping("/espresso-kalman-drift")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EspressoKalmanTelemetryDto>> getEspressoKalmanDrift(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                espressoExtractionKalmanService.filterEspressoBurrDrift(storeId),
                "Lọc nhiễu Kalman phát hiện độ trôi đĩa nghiền Espresso & khuyến nghị chỉnh micron"));
    }

    @Operation(summary = "Exact Multi-Server Erlang-C Queueing Barista Headcount Optimizer")
    @GetMapping("/erlang-barista-queue")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ErlangStaffingQueueDto>> getErlangBaristaQueue(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "90.0") double targetSlaSeconds,
            @RequestParam(defaultValue = "15.0") double maxBreachPercent) {
        return ResponseEntity.ok(ApiResponse.success(
                erlangStaffingQueueService.optimizeBaristaHeadcount(storeId, targetSlaSeconds, maxBreachPercent),
                "Tối ưu biên chế Barista giờ cao điểm bằng lý thuyết hàng đợi M/M/c Erlang-C"));
    }

    @Operation(summary = "Damped PageRank Eigenvector Centrality over Directed Co-Order Graph")
    @GetMapping("/menu-pagerank")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuPageRankReportDto>> getMenuPageRank(
            @RequestParam(defaultValue = "8") int topK) {
        return ResponseEntity.ok(ApiResponse.success(
                pageRankMenuInfluenceService.rankMenuTrafficAnchors(topK),
                "Xếp hạng món mỏ neo điều hướng giỏ hàng theo thuật toán PageRank"));
    }

    @Operation(summary = "Page's Two-Sided CUSUM Ingredient Shrinkage & Over-Pouring Detector")
    @GetMapping("/cusum-shrinkage")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.IngredientCusumAuditDto>> getCusumShrinkage(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                cusumShrinkageMonitorService.monitorShrinkageCusum(storeId),
                "Giám sát trôi định lượng & hao hụt nguyên liệu tuần tự bằng Page CUSUM"));
    }

    @Operation(summary = "Closed-Loop Discrete PID Thermal Curve Controller for Drum Roasting")
    @GetMapping("/roast-pid-curve")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.RoastCurvePidProfileDto>> getRoastPidCurve(
            @RequestParam(required = false) String originLot,
            @RequestParam(defaultValue = "12") int durationMin) {
        return ResponseEntity.ok(ApiResponse.success(
                roastCurvePidControlService.simulatePidRoastProfile(originLot, durationMin),
                "Mô phỏng đường cong nhiệt rang PID vòng kín bảo toàn hương vị Micro-Lot"));
    }

    @Operation(summary = "Clark-Scarf Guaranteed Service Model Multi-Echelon Base-Stock")
    @GetMapping("/multi-echelon-gsm")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MultiEchelonInventoryDto>> getMultiEchelonGsm(
            @RequestParam(defaultValue = "1.96") double serviceZ) {
        return ResponseEntity.ok(ApiResponse.success(
                multiEchelonSafetyStockService.optimizeClarkScarfEchelon(serviceZ),
                "Tối ưu tồn kho an toàn đa tầng Clark-Scarf Guaranteed Service Model"));
    }

    @Operation(summary = "Kaplan-Meier Non-Parametric Retention Survival Curve + Greenwood CI")
    @GetMapping("/kaplan-meier-survival")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CustomerSurvivalCurveDto>> getKaplanMeierSurvival() {
        return ResponseEntity.ok(ApiResponse.success(
                kaplanMeierChurnSurvivalService.estimateRetentionSurvival(),
                "Ước lượng đường cong sống còn giữ chân khách hàng Kaplan-Meier"));
    }

    @Operation(summary = "Nernst-Brunner Cold Brew Extraction Diffusion & Golden-Section Search")
    @GetMapping("/cold-brew-steep")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ColdBrewSteepPlanDto>> getColdBrewSteep(
            @RequestParam(required = false) String beanProfile,
            @RequestParam(defaultValue = "5.0") double steepTempCelsius) {
        return ResponseEntity.ok(ApiResponse.success(
                coldBrewSteepDiffusionService.optimizeColdBrewSteep(beanProfile, steepTempCelsius),
                "Tối ưu thời gian ủ Cold Brew theo động học khuếch tán & tìm kiếm Golden-Section"));
    }

    @Operation(summary = "Markowitz Mean-Variance Menu Mix Portfolio Simplex QP")
    @GetMapping("/markowitz-menu-mix")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MarkowitzMenuFrontierDto>> getMarkowitzMenuMix(
            @RequestParam(defaultValue = "1.5") double riskAversionLambda) {
        return ResponseEntity.ok(ApiResponse.success(
                quadraticMarkowitzMenuService.optimizeMenuPortfolio(riskAversionLambda),
                "Phân bổ tỷ trọng danh mục món biên lợi nhuận Markowitz QP trên Simplex"));
    }

    @Operation(summary = "Kruskal Minimum Spanning Tree Cold-Chain Commissary Supply Backbone")
    @GetMapping("/supply-mst-backbone")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreSupplyBackboneDto>> getSupplyMstBackbone() {
        return ResponseEntity.ok(ApiResponse.success(
                minimumSpanningStoreNetworkService.computeColdChainMstBackbone(),
                "Xây dựng cây khung nhỏ nhất (Kruskal MST) tối ưu mạng lưới tiếp tế kho lạnh"));
    }

    @Operation(summary = "Mann-Whitney U Non-Parametric Promo A/B Significance & Hodges-Lehmann Shift")
    @GetMapping("/promo-wilcoxon-ab")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CampaignAbSignificanceDto>> getPromoWilcoxonAb() {
        return ResponseEntity.ok(ApiResponse.success(
                wilcoxonAbCampaignTestService.evaluatePromoLiftMannWhitney(),
                "Kiểm định phi tham số Mann-Whitney U & ước lượng dịch chuyển trung vị Hodges-Lehmann"));
    }

    @Operation(summary = "Symmetric Normalized Graph Laplacian Spectral 2D Menu Manifold Embedding")
    @GetMapping("/spectral-menu-embedding")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SpectralMenuMapDto>> getSpectralMenuEmbedding() {
        return ResponseEntity.ok(ApiResponse.success(
                spectralMenuEmbeddingService.embedMenuSpectralManifold(),
                "Nhúng không gian phổ thực đơn 2D bằng vectơ riêng Laplacian đối xứng chuẩn hóa"));
    }

    @Operation(summary = "Roberts EWMA Barista Prep Cycle-Time Control Chart")
    @GetMapping("/barista-ewma-quality")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EwmaServiceQualityDto>> getBaristaEwmaQuality(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "0.20") double lambda) {
        return ResponseEntity.ok(ApiResponse.success(
                exponentialMovingEwmaBaristaService.monitorBaristaPrepEwma(storeId, lambda),
                "Giám sát tốc độ pha chế theo biểu đồ kiểm soát Roberts EWMA"));
    }

    @Operation(summary = "Exact Bitmask Dynamic Programming Weighted Set-Cover Shift Rostering")
    @GetMapping("/shift-set-cover")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BalancedShiftCoverDto>> getShiftSetCover(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                weightedShiftSetCoverService.solveOptimalShiftCover(storeId),
                "Tối ưu phủ 100% khung giờ cao điểm với Bitmask DP Weighted Set Cover"));
    }

    @Operation(summary = "Bounded Knapsack Dynamic Programming for Working-Capital PO Procurement")
    @GetMapping("/budgeted-po-knapsack")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ProcurementKnapsackPlanDto>> getBudgetedPoKnapsack(
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) java.math.BigDecimal dailyBudgetVnd) {
        return ResponseEntity.ok(ApiResponse.success(
                boundedProcurementKnapsackService.optimizeBudgetedRestock(storeId, dailyBudgetVnd),
                "Phân bổ đơn mua nguyên liệu tối ưu theo ngân sách bằng Bounded Knapsack DP"));
    }

    @Operation(summary = "Multiplicative Holt-Winters Triple Exponential Smoothing Intraday Forecast")
    @GetMapping("/holt-winters-dayparts")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HoltWintersIntradayDto>> getHoltWintersDayparts(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                seasonalHoltWintersDaypartService.forecastIntradayDayparts(storeId),
                "Dự báo mùa vụ 5 khung giờ trong ngày bằng Holt-Winters Multiplicative"));
    }

    @Operation(summary = "Bellman-Ford Minimum-Cost Multi-Hop Cold-Chain Transfer Relay")
    @GetMapping("/bellman-ford-relays")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BranchTransferRelayDto>> getBellmanFordRelays(
            @RequestParam(required = false) Long sourceStoreId) {
        return ResponseEntity.ok(ApiResponse.success(
                bellmanFordTransferRelayService.computeMinCostTransferRelays(sourceStoreId),
                "Tìm đường trung chuyển lạnh liên chi nhánh tối thiểu chi phí theo Bellman-Ford"));
    }

    @Operation(summary = "Power-Iteration & Deflation Principal Component Analysis (PCA Menu Biplot)")
    @GetMapping("/menu-pca-biplot")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuPcaBiplotDto>> getMenuPcaBiplot() {
        return ResponseEntity.ok(ApiResponse.success(
                principalComponentMenuPcaService.projectMenuOntoPrincipalComponents(),
                "Chiếu không gian sản phẩm 4D xuống PC1-PC2 bằng phân tích thành phần chính PCA"));
    }

    @Operation(summary = "Smith's WSPT Single-Bar KDS Scheduling & Surge Admission Pacing")
    @GetMapping("/wspt-admission-pacing")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.WsptAdmissionPacingDto>> getWsptAdmissionPacing(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                wsptQueueAdmissionPacingService.scheduleWsptAdmission(storeId),
                "Điều phối hàng đợi KDS tối ưu tổng thời gian chờ có trọng số Smith WSPT"));
    }

    @Operation(summary = "Edmonds-Karp Maximum Flow / Min-Cut Bar Fulfillment Bottleneck Analyzer")
    @GetMapping("/bar-max-flow-mincut")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreFlowBottleneckDto>> getBarMaxFlowMinCut(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                edmondsKarpBarFlowService.analyzeBarMaxFlowMinCut(storeId),
                "Tìm luồng cực đại & điểm nghẽn Min-Cut tại quầy pha chế theo Edmonds-Karp"));
    }

    @Operation(summary = "LinUCB Ridge Matrix Inversion Contextual Bandit Beverage Recommender")
    @GetMapping("/linucb-contextual-slate")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.LinUcbDaypartSlateDto>> getLinUcbContextualSlate(
            @RequestParam(defaultValue = "9") int hour,
            @RequestParam(defaultValue = "false") boolean rainy,
            @RequestParam(defaultValue = "0.45") double alpha) {
        return ResponseEntity.ok(ApiResponse.success(
                contextualLinUcbPairingService.recommendContextualLinUcb(hour, rainy, alpha),
                "Gợi ý ngữ cảnh Explore-Exploit với LinUCB Ridge Contextual Bandit"));
    }

    @Operation(summary = "Exact 2^N Cooperative Game Shapley Value Bundle Attribution")
    @GetMapping("/shapley-bundle-attribution")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ShapleyMarginFairnessDto>> getShapleyBundleAttribution() {
        return ResponseEntity.ok(ApiResponse.success(
                shapleyBundleAttributionService.computeShapleyComboFairness(),
                "Phân bổ giá trị thặng dư liên kết Combo công bằng theo Shapley Value"));
    }

    @Operation(summary = "Hann-Windowed DFT Spectral Acoustic First-Crack Roaster Detector")
    @GetMapping("/acoustic-first-crack-fft")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.AcousticFirstCrackDto>> getAcousticFirstCrackFft(
            @RequestParam(defaultValue = "64") int windowSamples) {
        return ResponseEntity.ok(ApiResponse.success(
                acousticRoastSpectralService.analyzeFirstCrackSpectrum(windowSamples),
                "Phát hiện tín hiệu nứt hạt rang (First Crack) trong miền tần số DFT/FFT"));
    }

    @Operation(summary = "3D Multi-Objective Pareto Skyline Menu Frontier & Crowding Distance")
    @GetMapping("/pareto-menu-skyline")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ParetoSkylineMenuDto>> getParetoMenuSkyline() {
        return ResponseEntity.ok(ApiResponse.success(
                paretoSkylineMenuService.computeParetoMenuFrontier(),
                "Lọc sản phẩm không bị trội đa mục tiêu Pareto Skyline & NSGA-II Crowding Distance"));
    }

    @Operation(summary = "Infinite-Horizon Discounted MDP Value Iteration Equipment Maintenance")
    @GetMapping("/equipment-maintenance-mdp")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.EquipmentHealthMdpDto>> getEquipmentMaintenanceMdp(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "0.92") double gamma) {
        return ResponseEntity.ok(ApiResponse.success(
                espressoEquipmentMdpService.solveMaintenanceMdp(storeId, gamma),
                "Tối ưu chính sách bảo trì máy pha bằng MDP Value Iteration"));
    }

    @Operation(summary = "K-Means++ Store Archetype Clustering & Silhouette Validation")
    @GetMapping("/store-kmeans-clusters")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.StoreTopologyClustersDto>> getStoreKMeansClusters(
            @RequestParam(defaultValue = "3") int kClusters) {
        return ResponseEntity.ok(ApiResponse.success(
                kMeansStoreClusterService.clusterStoreArchetypes(kClusters),
                "Phân cụm chi nhánh thông minh K-Means++ & kiểm định Silhouette"));
    }

    @Operation(summary = "Kahn Topological Sort & CPM Critical Path Recipe Assembly DAG")
    @GetMapping("/recipe-cpm-dag")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PrepDagCriticalPathDto>> getRecipeCpmDag(
            @RequestParam(required = false) String drinkName) {
        return ResponseEntity.ok(ApiResponse.success(
                topologicalPrepDagService.computeRecipeCriticalPath(drinkName),
                "Tối ưu tiến độ pha chế song song Kahn Topological Sort & CPM"));
    }

    @Operation(summary = "Multinomial Naive Bayes Laplace-Smoothed Vietnamese Review Classifier")
    @GetMapping("/review-sentiment-nb")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ReviewSentimentNbDto>> getReviewSentimentNb() {
        return ResponseEntity.ok(ApiResponse.success(
                naiveBayesReviewSentimentService.classifyCustomerReviews(),
                "Phân loại cảm xúc đánh giá hương vị tiếng Việt theo Multinomial Naive Bayes"));
    }

    @Operation(summary = "Chebyshev Polytope Max-Min Sensory Tolerance Centering")
    @GetMapping("/chebyshev-blend-center")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PolytopeBlendMarginDto>> getChebyshevBlendCenter() {
        return ResponseEntity.ok(ApiResponse.success(
                chebyshevBlendCenterService.solveRobustChebyshevBlend(),
                "Tìm công thức phối trộn tâm Chebyshev tối đa hóa độ an toàn cảm quan"));
    }

    @Operation(summary = "Bayesian Online Changepoint Detection (BOCPD) for Store Demand Surges")
    @GetMapping("/demand-changepoint-bocpd")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DemandChangepointDto>> getDemandChangepointBocpd(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "12.0") double hazardLambda) {
        return ResponseEntity.ok(ApiResponse.success(
                bayesianChangepointDemandService.detectDemandRegimeShifts(storeId, hazardLambda),
                "Phát hiện điểm gãy thay đổi chế độ nhu cầu thời gian thực bằng Bayesian BOCPD"));
    }

    @Operation(summary = "2-Opt Local Search TSP Last-Mile Delivery Tour Optimizer")
    @GetMapping("/delivery-tsp-2opt")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.Tsp2OptRouteDto>> getDeliveryTsp2Opt(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                tsp2OptDeliveryService.optimizeDeliveryTour2Opt(storeId),
                "Tối ưu lộ trình giao hàng đa điểm khử giao cắt theo 2-Opt TSP Local Search"));
    }

    @Operation(summary = "Lee-Seung Multiplicative Updates Non-Negative Matrix Factorization (NMF Flavor Topics)")
    @GetMapping("/menu-flavor-nmf")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.NmfFlavorTopicDto>> getMenuFlavorNmf(
            @RequestParam(defaultValue = "3") int kTopics) {
        return ResponseEntity.ok(ApiResponse.success(
                nmfRoastFlavorTopicService.extractNmfFlavorTopics(kTopics),
                "Phân rã chủ đề hương vị thực đơn không âm bằng thuật toán NMF Lee-Seung"));
    }

    @Operation(summary = "Pollaczek-Khinchine M/G/1 Non-Markovian Espresso Queue & Variance Analyzer")
    @GetMapping("/espresso-queue-pk")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.Mg1QueueVarianceDto>> getEspressoQueuePk(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                pollaczekKhinchineQueueService.analyzeEspressoQueueVariance(storeId),
                "Đo lường độ trễ hàng đợi pha chế M/G/1 & tác động phương sai theo Pollaczek-Khinchine"));
    }

    @Operation(summary = "Lagrangian Dual Subgradient Multi-Store Commissary Inventory Balancer")
    @GetMapping("/inventory-lagrangian-dual")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.LagrangianInventoryDualDto>> getInventoryLagrangianDual(
            @RequestParam(required = false) String sku,
            @RequestParam(defaultValue = "180.0") double commissaryCap) {
        return ResponseEntity.ok(ApiResponse.success(
                lagrangianInventoryBalancerService.balanceStoreInventoryDual(sku, commissaryCap),
                "Phân bổ tồn kho liên chi nhánh tối ưu đối ngẫu Lagrangian Subgradient"));
    }

    @Operation(summary = "Exp3 Adversarial Multi-Armed Bandit Store-Hub Order Router")
    @GetMapping("/exp3-adversarial-router")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.Exp3StoreRoutingDto>> getExp3AdversarialRouter(
            @RequestParam(defaultValue = "0.12") double gamma,
            @RequestParam(defaultValue = "120") int rounds) {
        return ResponseEntity.ok(ApiResponse.success(
                exp3AdversarialStoreRouterService.routeAdversarialOrdersExp3(gamma, rounds),
                "Điều phối cụm chi nhánh dưới biến động nghẽn đơn bằng Bandit đối kháng Exp3"));
    }

    @Operation(summary = "Sinkhorn-Knopp Entropic Regularized Roastery-to-Cafe Optimal Transport")
    @GetMapping("/sinkhorn-optimal-transport")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SinkhornTransportPlanDto>> getSinkhornOptimalTransport(
            @RequestParam(defaultValue = "2.5") double epsilon) {
        return ResponseEntity.ok(ApiResponse.success(
                sinkhornOptimalTransportService.solveEntropicRoasteryTransport(epsilon),
                "Phân bổ khối lượng hạt rang từ xưởng rang tới các chi nhánh theo Sinkhorn Optimal Transport"));
    }

    @Operation(summary = "Floyd-Warshall O(V^3) All-Pairs Cold-Chain Transit & Graph Center")
    @GetMapping("/floyd-warshall-hubs")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.FloydWarshallNetworkDto>> getFloydWarshallHubs() {
        return ResponseEntity.ok(ApiResponse.success(
                floydWarshallStoreNetworkService.analyzeAllPairsStoreCentrality(),
                "Tính toán ma trận đường đi ngắn nhất mọi cặp & tâm đồ thị chi nhánh Floyd-Warshall"));
    }

    @Operation(summary = "Newton-Raphson IRLS L2-Regularized Reservation No-Show Logistic Calibrator")
    @GetMapping("/reservation-logistic-irls")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.IrlsNoShowCalibrationDto>> getReservationLogisticIrls(
            @RequestParam(defaultValue = "0.85") double l2Lambda) {
        return ResponseEntity.ok(ApiResponse.success(
                logisticNoShowCalibratorService.calibrateReservationNoShowRisk(l2Lambda),
                "Hiệu chỉnh xác suất khách hủy bàn No-Show bằng hồi quy Logistic L2 Newton-Raphson IRLS"));
    }

    @Operation(summary = "Levenberg-Marquardt Non-Linear Barista Onboarding Learning-Curve Fitter")
    @GetMapping("/barista-learning-lm")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BaristaLearningCurveDto>> getBaristaLearningLm(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "2.35") double targetPrepMinutes) {
        return ResponseEntity.ok(ApiResponse.success(
                baristaLearningCurveService.fitOnboardingLearningCurve(storeId, targetPrepMinutes),
                "Khớp đường cong học tập Barista phi tuyến bằng Levenberg-Marquardt"));
    }

    @Operation(summary = "Simulated Annealing Multi-Attribute Espresso Extraction Profile Optimizer")
    @GetMapping("/espresso-annealing")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SimulatedAnnealingExtractionDto>> getEspressoAnnealing(
            @RequestParam(required = false) String originProfile,
            @RequestParam(defaultValue = "20.5") double targetYieldPct) {
        return ResponseEntity.ok(ApiResponse.success(
                simulatedAnnealingRoastService.optimizeEspressoExtraction(originProfile, targetYieldPct),
                "Tìm điểm chiết xuất Espresso tối ưu toàn cục bằng Luyện kim mô phỏng (Simulated Annealing)"));
    }

    @Operation(summary = "RK4 Lotka-Volterra Product Cannibalization & Pastry Halo ODE Simulator")
    @GetMapping("/menu-cannibalization-rk4")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuCannibalizationRk4Dto>> getMenuCannibalizationRk4(
            @RequestParam(defaultValue = "30") int horizonDays) {
        return ResponseEntity.ok(ApiResponse.success(
                menuCannibalizationOdeService.simulateCannibalizationAndHalo(horizonDays),
                "Mô phỏng cạnh tranh thay thế món mới & hiệu ứng kéo chéo bánh ngọt bằng hệ ODE RK4"));
    }

    @Operation(summary = "Unsupervised Isolation Forest (iTree) Checkout Anomaly Detector")
    @GetMapping("/order-isolation-forest")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.IsolationForestOrderDto>> getOrderIsolationForest(
            @RequestParam(defaultValue = "45") int forestSize) {
        return ResponseEntity.ok(ApiResponse.success(
                isolationForestFraudService.detectCheckoutOutliers(forestSize),
                "Cô lập giao dịch bất thường không cần gán nhãn bằng Rừng Cô Lập (Isolation Forest)"));
    }

    @Operation(summary = "Tarjan O(V + E) Strongly Connected Components Supply-BOM Cycle Auditor")
    @GetMapping("/supply-tarjan-scc")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.TarjanBomCycleDto>> getSupplyTarjanScc() {
        return ResponseEntity.ok(ApiResponse.success(
                supplyBomTarjanService.auditSupplyAndTransferCycles(),
                "Kiểm định chu trình luẩn quẩn trong mạng lưới BOM & điều chuyển kho bằng Tarjan SCC"));
    }

    @Operation(summary = "Dynamic Time Warping (DTW) Intraday Hourly Store Traffic Curve Alignment")
    @GetMapping("/store-traffic-dtw")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DtwStoreTrafficDto>> getStoreTrafficDtw(
            @RequestParam(required = false) Long referenceStoreId) {
        return ResponseEntity.ok(ApiResponse.success(
                dynamicTimeWarpingTrafficService.alignStoreTrafficCurves(referenceStoreId),
                "So khớp đàn hồi hình thái lưu lượng đơn theo giờ giữa các chi nhánh bằng DTW"));
    }

    @Operation(summary = "Non-Parametric Gaussian KDE Ticket Spend Distribution (Silverman Bandwidth)")
    @GetMapping("/ticket-density-kde")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.KdeTicketDensityDto>> getTicketDensityKde(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                kernelDensityTicketService.estimateTicketDensityKde(storeId),
                "Ước lượng hàm mật độ xác suất giá trị đơn hàng phi tham số theo Gaussian KDE"));
    }

    @Operation(summary = "Needleman-Wunsch & LCS Barista SOP Workflow Compliance Aligner")
    @GetMapping("/kds-sop-alignment")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SopSequenceAlignmentDto>> getKdsSopAlignment(
            @RequestParam(required = false) String drinkType) {
        return ResponseEntity.ok(ApiResponse.success(
                kdsSequenceAlignmentService.alignBaristaSopSequence(drinkType),
                "Đo lường độ tuân thủ quy trình pha chế chuẩn SOP bằng gióng hàng chuỗi Needleman-Wunsch"));
    }

    @Operation(summary = "Forward Stagewise Gradient Boosted Decision Stumps Upsell Propensity")
    @GetMapping("/cart-upsell-gbdt")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.GbdpUpsellPropensityDto>> getCartUpsellGbdt(
            @RequestParam(defaultValue = "20") int numTrees) {
        return ResponseEntity.ok(ApiResponse.success(
                gradientBoostedUpsellService.scoreCartUpsellPropensity(numTrees),
                "Dự báo xác suất mua kèm bánh & topping bằng Gradient Boosted Decision Stumps"));
    }

    @Operation(summary = "Cyclic Jacobi Eigenvalue Orthogonal Decomposition of Menu Covariance")
    @GetMapping("/menu-jacobi-eigen")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.JacobiCovarianceSpectrumDto>> getMenuJacobiEigen() {
        return ResponseEntity.ok(ApiResponse.success(
                jacobiMenuCorrelationService.diagonalizeCategoryCovariance(),
                "Chéo hóa ma trận hiệp phương sai danh mục món bằng phép quay Jacobi"));
    }

    @Operation(summary = "Admissible Heuristic A* (A-Star) Grid Street Courier Pathfinding")
    @GetMapping("/delivery-astar-grid")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.AStarStreetRouteDto>> getDeliveryAStarGrid(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                aStarDeliveryGridService.routeWithObstacles(storeId),
                "Tìm đường giao hàng tối ưu né điểm kẹt xe/ngập lụt bằng tìm kiếm A* (A-Star)"));
    }

    @Operation(summary = "Branch & Bound Exact Cost-Lower-Bounded Courier Order Assignment")
    @GetMapping("/dispatch-branch-bound")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BranchAndBoundDispatchDto>> getDispatchBranchBound(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                branchAndBoundDispatchService.solveExactTimedDispatch(storeId),
                "Phân công đơn giao hàng tối ưu toàn cục có cắt tỉa nhánh bằng Branch & Bound"));
    }

    @Operation(summary = "Gaussian Process Regression (1D RBF Kriging) Patio Occupancy Forecast")
    @GetMapping("/patio-kriging-gp")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.GaussianProcessForecastDto>> getPatioKrigingGp(
            @RequestParam(required = false) Long storeId,
            @RequestParam(defaultValue = "2.5") double lengthScale) {
        return ResponseEntity.ok(ApiResponse.success(
                gaussianProcessSeatingService.forecastPatioOccupancyGp(storeId, lengthScale),
                "Dự báo công suất bàn sân vườn kèm dải tin cậy 95% bằng Gaussian Process Regression"));
    }

    @Operation(summary = "Welch Two-Sample Unequal-Variance t-Test & Hedges' g A/B Menu Experiment")
    @GetMapping("/menu-welch-ttest")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.WelchExperimentReportDto>> getMenuWelchTTest(
            @RequestParam(required = false) String experimentName) {
        return ResponseEntity.ok(ApiResponse.success(
                welchExperimentTestService.evaluateRecipeExperiment(experimentName),
                "Kiểm định giả thuyết A/B Menu bằng Welch's t-Test và Effect Size Hedges' g"));
    }

    @Operation(summary = "Optimal Prefix-Free Huffman Modifier Codebook & Shannon Entropy Calculator")
    @GetMapping("/kds-huffman-codec")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.HuffmanModifierCodecDto>> getKdsHuffmanCodec() {
        return ResponseEntity.ok(ApiResponse.success(
                huffmanTicketCodecService.encodeKdsModifiersHuffman(),
                "Nén tem pha chế KDS bằng mã tiền tố tối ưu Huffman và Entropy Shannon"));
    }

    @Operation(summary = "Nelder-Mead Derivative-Free Downhill Simplex Pour-Over Recipe Optimizer")
    @GetMapping("/pourover-nelder-mead")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.NelderMeadPourOverDto>> getPourOverNelderMead(
            @RequestParam(required = false) String dripperProfile) {
        return ResponseEntity.ok(ApiResponse.success(
                nelderMeadBrewService.optimizePourOverSimplex(dripperProfile),
                "Tối ưu công thức pha thủ công Pour-Over phi đạo hàm bằng Nelder-Mead Simplex"));
    }

    @Operation(summary = "Particle Swarm Optimization (PSO) Roaster Drum Heat & Airflow Control")
    @GetMapping("/roast-pso")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ParticleSwarmRoastDto>> getRoastPso(
            @RequestParam(required = false) String roastOrigin,
            @RequestParam(defaultValue = "55") int iterations) {
        return ResponseEntity.ok(ApiResponse.success(
                particleSwarmRoastService.optimizeDrumProfilePso(roastOrigin, iterations),
                "Tối ưu nhiệt độ nạp hạt & luồng gió lồng rang đa mục tiêu bằng Particle Swarm Optimization (PSO)"));
    }

    @Operation(summary = "L2 Ridge Multivariate Demand Regression via Cholesky Normal Equations")
    @GetMapping("/demand-ridge-regression")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.RidgeRegressionDto>> getDemandRidgeRegression(
            @RequestParam(required = false) String productSegment,
            @RequestParam(defaultValue = "0.25") double lambda) {
        return ResponseEntity.ok(ApiResponse.success(
                ridgeDemandRegressionService.estimateDemandElasticityRidge(productSegment, lambda),
                "Hồi quy đa biến chính quy L2 Ridge giải hệ phương trình chuẩn Cholesky cho độ co giãn cầu"));
    }

    @Operation(summary = "Hierarchical Agglomerative Clustering (Ward's Linkage) Beverage Flavor Dendrogram")
    @GetMapping("/flavor-ward-dendrogram")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.AgglomerativeClusterDto>> getFlavorWardDendrogram(
            @RequestParam(defaultValue = "3") int targetClusters) {
        return ResponseEntity.ok(ApiResponse.success(
                agglomerativeFlavorClusterService.buildWardFlavorDendrogram(targetClusters),
                "Phân cụm phân cấp cây hương vị đồ uống theo liên kết phương sai tối thiểu Ward"));
    }

    @Operation(summary = "Dinic's Blocking-Flow Level-Graph Regional Cold-Chain Max-Flow Optimizer")
    @GetMapping("/coldchain-dinic-flow")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.DinicDistributionFlowDto>> getColdChainDinicFlow(
            @RequestParam(required = false) Long regionHubId) {
        return ResponseEntity.ok(ApiResponse.success(
                dinicColdChainFlowService.optimizeColdChainMaxFlow(regionHubId),
                "Tối ưu lưu thông chuỗi lạnh sữa thanh trùng & cold brew đa trạm bằng thuật toán Dinic O(V^2 E)"));
    }

    @Operation(summary = "Vickrey-Clarke-Groves (VCG) Multi-Slot Featured Shelf Externality Auction")
    @GetMapping("/shelf-vcg-auction")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.VcgShelfAuctionDto>> getShelfVcgAuction(
            @RequestParam(required = false) String campaignWindow) {
        return ResponseEntity.ok(ApiResponse.success(
                vcgShelfPlacementService.allocateSponsoredShelfVcg(campaignWindow),
                "Đấu giá đa vị trí trưng bày trang chủ chuẩn cân bằng trung thực VCG (Vickrey-Clarke-Groves)"));
    }
}

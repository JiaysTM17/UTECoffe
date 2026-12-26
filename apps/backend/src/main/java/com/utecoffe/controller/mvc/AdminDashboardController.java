package com.utecoffe.controller.mvc;

import com.utecoffe.entity.*;
import com.utecoffe.enums.DiscountType;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.ReservationStatus;
import com.utecoffe.repository.*;
import com.utecoffe.service.ExcelExportService;
import com.utecoffe.service.AnalyticsService;
import com.utecoffe.service.TableReservationService;
import com.utecoffe.service.OrderService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdminDashboardController.class);

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private StoreTableRepository storeTableRepository;

    @Autowired
    private TableReservationRepository tableReservationRepository;

    @Autowired
    private StoreInventoryRepository storeInventoryRepository;

    @Autowired
    private InventoryLogRepository inventoryLogRepository;

    @Autowired
    private IngredientRepository ingredientRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductSizeRepository productSizeRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private ExcelExportService excelExportService;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private TableReservationService tableReservationService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Autowired(required = false)
    private PurchaseOrderItemRepository purchaseOrderItemRepository;

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private com.utecoffe.service.CustomerIntelligenceService customerIntelligenceService;

    @Autowired
    private com.utecoffe.service.PredictiveSupplyChainService predictiveSupplyChainService;

    @Autowired(required = false)
    private com.utecoffe.service.OperationalAnomalyDetectionService operationalAnomalyDetectionService;

    @Autowired(required = false)
    private com.utecoffe.service.CustomerLifetimeValueService customerLifetimeValueService;

    @Autowired(required = false)
    private com.utecoffe.service.MerkleLedgerIntegrityService merkleLedgerIntegrityService;

    @Autowired(required = false)
    private com.utecoffe.service.RoasteryBatchSchedulingService roasteryBatchSchedulingService;

    @Autowired(required = false)
    private com.utecoffe.service.SpatialHuffGravityService spatialHuffGravityService;

    @Autowired(required = false)
    private com.utecoffe.service.GraphFraudRingDetectionService graphFraudRingDetectionService;

    @Autowired(required = false)
    private com.utecoffe.service.ThompsonSamplingPromoService thompsonSamplingPromoService;

    @Autowired(required = false)
    private com.utecoffe.service.MenuDemandShiftService menuDemandShiftService;

    @Autowired(required = false)
    private com.utecoffe.service.HmmCustomerStateService hmmCustomerStateService;

    @Autowired(required = false)
    private com.utecoffe.service.ConformalRevenueForecastService conformalRevenueForecastService;

    @Autowired(required = false)
    private com.utecoffe.service.ColdChainBinPackingService coldChainBinPackingService;

    @Autowired(required = false)
    private com.utecoffe.service.StreamingSketchAnalyticsService streamingSketchAnalyticsService;

    @Autowired(required = false)
    private com.utecoffe.service.NewsvendorRiskPoolingService newsvendorRiskPoolingService;

    @Autowired(required = false)
    private com.utecoffe.service.LaborEfficiencyFrontierService laborEfficiencyFrontierService;

    @Autowired(required = false)
    private com.utecoffe.service.VickreyComboAuctionService vickreyComboAuctionService;

    @Autowired(required = false)
    private com.utecoffe.service.ErlangStaffingQueueService erlangStaffingQueueService;

    @Autowired(required = false)
    private com.utecoffe.service.CusumShrinkageMonitorService cusumShrinkageMonitorService;

    @Autowired(required = false)
    private com.utecoffe.service.PageRankMenuInfluenceService pageRankMenuInfluenceService;

    @Autowired(required = false)
    private com.utecoffe.service.MultiEchelonSafetyStockService multiEchelonSafetyStockService;

    @Autowired(required = false)
    private com.utecoffe.service.KaplanMeierChurnSurvivalService kaplanMeierChurnSurvivalService;

    @Autowired(required = false)
    private com.utecoffe.service.QuadraticMarkowitzMenuService quadraticMarkowitzMenuService;

    @Autowired(required = false)
    private com.utecoffe.service.MinimumSpanningStoreNetworkService minimumSpanningStoreNetworkService;

    @Autowired(required = false)
    private com.utecoffe.service.WilcoxonAbCampaignTestService wilcoxonAbCampaignTestService;

    @Autowired(required = false)
    private com.utecoffe.service.WeightedShiftSetCoverService weightedShiftSetCoverService;

    @Autowired(required = false)
    private com.utecoffe.service.BoundedProcurementKnapsackService boundedProcurementKnapsackService;

    @Autowired(required = false)
    private com.utecoffe.service.SeasonalHoltWintersDaypartService seasonalHoltWintersDaypartService;

    @Autowired(required = false)
    private com.utecoffe.service.WsptQueueAdmissionPacingService wsptQueueAdmissionPacingService;

    @Autowired(required = false)
    private com.utecoffe.service.PrincipalComponentMenuPcaService principalComponentMenuPcaService;

    @Autowired(required = false)
    private com.utecoffe.service.EdmondsKarpBarFlowService edmondsKarpBarFlowService;

    @Autowired(required = false)
    private com.utecoffe.service.ShapleyBundleAttributionService shapleyBundleAttributionService;

    @Autowired(required = false)
    private com.utecoffe.service.ParetoSkylineMenuService paretoSkylineMenuService;

    @Autowired(required = false)
    private com.utecoffe.service.AcousticRoastSpectralService acousticRoastSpectralService;

    @Autowired(required = false)
    private com.utecoffe.service.EspressoEquipmentMdpService espressoEquipmentMdpService;

    @Autowired(required = false)
    private com.utecoffe.service.KMeansStoreClusterService kMeansStoreClusterService;

    @Autowired(required = false)
    private com.utecoffe.service.NaiveBayesReviewSentimentService naiveBayesReviewSentimentService;

    @Autowired(required = false)
    private com.utecoffe.service.ChebyshevBlendCenterService chebyshevBlendCenterService;

    @Autowired(required = false)
    private com.utecoffe.websocket.OrderNotificationService notificationService;

    @Autowired(required = false)
    private com.utecoffe.service.InventoryOptimizationService inventoryOptimizationService;

    @GetMapping("/inventory/optimization")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.ApiResponse<List<com.utecoffe.dto.response.InventoryOptimizationDto>>> getAdminInventoryOptimization(
            @RequestParam(value = "storeId", required = false) Long storeId) {
        if (inventoryOptimizationService == null) {
            return ResponseEntity.ok(com.utecoffe.dto.response.ApiResponse.success(List.of(), "Chưa có dữ liệu tồn kho"));
        }
        return ResponseEntity.ok(com.utecoffe.dto.response.ApiResponse.success(
                inventoryOptimizationService.analyzeStoreInventory(storeId),
                "Phân tích tồn kho tối ưu hóa theo mô hình EOQ & ROP"));
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Order> allOrders = orderRepository.findAll();
        // Single-pass O(N) aggregation across orders, channels, and branches
        BigDecimal totalRevenue = BigDecimal.ZERO;
        long pendingOrdersCount = 0;
        long completedOrdersCount = 0;
        long dineInCount = 0;
        long takeAwayCount = 0;
        long deliveryCount = 0;
        Map<Long, Long> storeOrderCounts = new HashMap<>();
        Map<Long, BigDecimal> storeRevenues = new HashMap<>();

        for (Order o : allOrders) {
            if (o == null) continue;
            OrderStatus stStatus = o.getStatus();
            if (stStatus == OrderStatus.COMPLETED) {
                completedOrdersCount++;
                if (o.getFinalAmount() != null) {
                    totalRevenue = totalRevenue.add(o.getFinalAmount());
                }
            } else if (stStatus == OrderStatus.PENDING || stStatus == OrderStatus.PREPARING) {
                pendingOrdersCount++;
            }
            if (o.getOrderType() == OrderType.DINE_IN) dineInCount++;
            else if (o.getOrderType() == OrderType.TAKE_AWAY) takeAwayCount++;
            else if (o.getOrderType() == OrderType.DELIVERY) deliveryCount++;

            if (o.getStore() != null && o.getStore().getId() != null) {
                Long sid = o.getStore().getId();
                storeOrderCounts.merge(sid, 1L, Long::sum);
                if (stStatus == OrderStatus.COMPLETED && o.getFinalAmount() != null) {
                    storeRevenues.merge(sid, o.getFinalAmount(), BigDecimal::add);
                }
            }
        }

        List<Store> stores = storeRepository.findAll();
        for (Store st : stores) {
            storeOrderCounts.putIfAbsent(st.getId(), 0L);
            storeRevenues.putIfAbsent(st.getId(), BigDecimal.ZERO);
        }

        // Top 5 Best-selling Products (bounded non-cancelled fetch with JOIN FETCH to avoid N+1 lazy Product)
        List<OrderItem> allOrderItems = orderItemRepository.findRecentNonCancelledWithProduct(
                org.springframework.data.domain.PageRequest.of(0, 2000));
        if (allOrderItems == null || allOrderItems.isEmpty()) {
            allOrderItems = orderItemRepository.findAll();
        }
        Map<String, Long> productSalesMap = new HashMap<>();
        for (OrderItem item : allOrderItems) {
            if (item != null && item.getProduct() != null && item.getQuantity() != null) {
                productSalesMap.merge(item.getProduct().getName(), item.getQuantity().longValue(), Long::sum);
            }
        }
        List<Map.Entry<String, Long>> topProducts = productSalesMap.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .toList();

        long activeStoresCount = stores.stream().filter(s -> Boolean.TRUE.equals(s.getIsActive())).count();
        model.addAttribute("totalOrders", allOrders.size());
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("pendingOrdersCount", pendingOrdersCount);
        model.addAttribute("completedOrdersCount", completedOrdersCount);
        model.addAttribute("dineInCount", dineInCount);
        model.addAttribute("takeAwayCount", takeAwayCount);
        model.addAttribute("deliveryCount", deliveryCount);
        long activeCategoriesCount = categoryRepository != null
                ? categoryRepository.findAll().stream().filter(c -> Boolean.TRUE.equals(c.getIsActive())).count()
                : 5;
        model.addAttribute("activeCategoriesCount", activeCategoriesCount);
        model.addAttribute("totalProducts", productRepository.count());
        model.addAttribute("totalStores", stores.size());
        model.addAttribute("activeStoreCount", activeStoresCount);
        model.addAttribute("stores", stores);
        model.addAttribute("storeOrderCounts", storeOrderCounts);
        model.addAttribute("storeRevenues", storeRevenues);
        model.addAttribute("topProducts", topProducts);
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("recentOrders", allOrders.stream()
                .sorted(Comparator.comparing(Order::getId).reversed())
                .limit(10)
                .toList());
        model.addAttribute("analytics", analyticsService.getExecutiveAnalytics());

        try {
            model.addAttribute("rfmSummary", customerIntelligenceService.analyzeCustomerSegments());
            model.addAttribute("demandForecast", predictiveSupplyChainService.forecastStoreDemand(1L));
            if (roasteryBatchSchedulingService != null) {
                model.addAttribute("roasteryPlan", roasteryBatchSchedulingService.optimizeRoasteryLotSizing(7, 85.0));
            }
            if (spatialHuffGravityService != null) {
                model.addAttribute("spatialCatchment", spatialHuffGravityService.evaluateCatchmentAndOptimalExpansion(1.15, 1.75));
            }
            if (graphFraudRingDetectionService != null) {
                model.addAttribute("fraudRingReport", graphFraudRingDetectionService.detectCollusionFraudRings(150));
            }
            if (thompsonSamplingPromoService != null) {
                model.addAttribute("thompsonCampaigns", thompsonSamplingPromoService.evaluateCampaignArms());
            }
            if (menuDemandShiftService != null) {
                model.addAttribute("menuDemandDrift", menuDemandShiftService.analyzeDemandShiftAndTrends(8));
            }
            if (hmmCustomerStateService != null) {
                model.addAttribute("hmmCustomerStates", hmmCustomerStateService.decodeCustomerCadenceStates(10));
            }
            if (conformalRevenueForecastService != null) {
                model.addAttribute("conformalForecast", conformalRevenueForecastService.forecastRevenueWithConformalBounds(null, 0.10));
            }
            if (coldChainBinPackingService != null) {
                model.addAttribute("coldChainPacking", coldChainBinPackingService.optimizeColdStorageAndShowcase(1L));
            }
            if (streamingSketchAnalyticsService != null) {
                model.addAttribute("streamingSketches", streamingSketchAnalyticsService.computeStreamSketches(6));
            }
            if (newsvendorRiskPoolingService != null) {
                model.addAttribute("newsvendorPooling", newsvendorRiskPoolingService.optimizeNewsvendorRiskPooling());
            }
            if (laborEfficiencyFrontierService != null) {
                model.addAttribute("deaBenchmark", laborEfficiencyFrontierService.evaluateDeaStoreFrontier());
            }
            if (vickreyComboAuctionService != null) {
                model.addAttribute("vcgComboAuction", vickreyComboAuctionService.evaluateVcgComboAuction());
            }
            if (erlangStaffingQueueService != null) {
                model.addAttribute("erlangStaffing", erlangStaffingQueueService.optimizeBaristaHeadcount(1L, 90.0, 15.0));
            }
            if (cusumShrinkageMonitorService != null) {
                model.addAttribute("cusumShrinkage", cusumShrinkageMonitorService.monitorShrinkageCusum(1L));
            }
            if (pageRankMenuInfluenceService != null) {
                model.addAttribute("menuPageRank", pageRankMenuInfluenceService.rankMenuTrafficAnchors(6));
            }
            if (multiEchelonSafetyStockService != null) {
                model.addAttribute("multiEchelonGsm", multiEchelonSafetyStockService.optimizeClarkScarfEchelon(1.96));
            }
            if (kaplanMeierChurnSurvivalService != null) {
                model.addAttribute("kaplanMeierSurvival", kaplanMeierChurnSurvivalService.estimateRetentionSurvival());
            }
            if (quadraticMarkowitzMenuService != null) {
                model.addAttribute("markowitzMenuMix", quadraticMarkowitzMenuService.optimizeMenuPortfolio(1.5));
            }
            if (minimumSpanningStoreNetworkService != null) {
                model.addAttribute("supplyMstBackbone", minimumSpanningStoreNetworkService.computeColdChainMstBackbone());
            }
            if (wilcoxonAbCampaignTestService != null) {
                model.addAttribute("promoWilcoxonAb", wilcoxonAbCampaignTestService.evaluatePromoLiftMannWhitney());
            }
            if (weightedShiftSetCoverService != null) {
                model.addAttribute("shiftSetCover", weightedShiftSetCoverService.solveOptimalShiftCover(1L));
            }
            if (boundedProcurementKnapsackService != null) {
                model.addAttribute("budgetedPoKnapsack", boundedProcurementKnapsackService.optimizeBudgetedRestock(1L, null));
            }
            if (seasonalHoltWintersDaypartService != null) {
                model.addAttribute("holtWintersIntraday", seasonalHoltWintersDaypartService.forecastIntradayDayparts(1L));
            }
            if (wsptQueueAdmissionPacingService != null) {
                model.addAttribute("wsptAdmissionPacing", wsptQueueAdmissionPacingService.scheduleWsptAdmission(1L));
            }
            if (principalComponentMenuPcaService != null) {
                model.addAttribute("menuPcaBiplot", principalComponentMenuPcaService.projectMenuOntoPrincipalComponents());
            }
            if (edmondsKarpBarFlowService != null) {
                model.addAttribute("barMaxFlowMinCut", edmondsKarpBarFlowService.analyzeBarMaxFlowMinCut(1L));
            }
            if (shapleyBundleAttributionService != null) {
                model.addAttribute("shapleyBundleFairness", shapleyBundleAttributionService.computeShapleyComboFairness());
            }
            if (paretoSkylineMenuService != null) {
                model.addAttribute("paretoMenuSkyline", paretoSkylineMenuService.computeParetoMenuFrontier());
            }
            if (acousticRoastSpectralService != null) {
                model.addAttribute("acousticFirstCrackFft", acousticRoastSpectralService.analyzeFirstCrackSpectrum(64));
            }
            if (espressoEquipmentMdpService != null) {
                model.addAttribute("equipmentHealthMdp", espressoEquipmentMdpService.solveMaintenanceMdp(1L, 0.92));
            }
            if (kMeansStoreClusterService != null) {
                model.addAttribute("storeKMeansClusters", kMeansStoreClusterService.clusterStoreArchetypes(3));
            }
            if (naiveBayesReviewSentimentService != null) {
                model.addAttribute("reviewSentimentNb", naiveBayesReviewSentimentService.classifyCustomerReviews());
            }
            if (chebyshevBlendCenterService != null) {
                model.addAttribute("chebyshevBlendCenter", chebyshevBlendCenterService.solveRobustChebyshevBlend());
            }
        } catch (Exception ex) {
            log.warn("Non-critical dashboard analytics enrichment skipped: {}", ex.getMessage());
        }

        return "admin/dashboard";
    }

    @GetMapping("/orders/export")
    public void exportOrders(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String headerValue = "attachment; filename=orders_export_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".xlsx";
        response.setHeader("Content-Disposition", headerValue);
        List<Order> orders = orderRepository.findRecentForExportWithStoreAndUser(
                org.springframework.data.domain.PageRequest.of(0, 5000));
        if (orders == null || orders.isEmpty()) {
            orders = orderRepository.findAll();
        }
        excelExportService.exportOrdersToExcel(orders, response.getOutputStream());
    }

    @GetMapping("/orders")
    public String orders(Model model) {
        List<Order> orders = orderRepository.findRecentOrdersWithStore(
                org.springframework.data.domain.PageRequest.of(0, 200));
        if (orders == null || orders.isEmpty()) {
            orders = orderRepository.findAll().stream()
                    .sorted(Comparator.comparing(Order::getId).reversed())
                    .limit(200)
                    .toList();
        }
        model.addAttribute("orders", orders);
        model.addAttribute("stores", storeRepository.findAll());
        model.addAttribute("products", productRepository.findByIsAvailableTrue());
        return "admin/orders";
    }

    public String createInStoreOrder(
            Long storeId,
            Long productId,
            Integer quantity,
            OrderType orderType,
            String customerIdentifier,
            String recipientName,
            String recipientPhone,
            String note,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        return createInStoreOrder(storeId, productId, "S", quantity, orderType,
                customerIdentifier, recipientName, recipientPhone, note, redirectAttributes);
    }

    @PostMapping("/orders/in-store/create")
    @org.springframework.transaction.annotation.Transactional
    public String createInStoreOrder(
            @RequestParam Long storeId,
            @RequestParam Long productId,
            @RequestParam(required = false, defaultValue = "S") String size,
            @RequestParam(defaultValue = "1") Integer quantity,
            @RequestParam(defaultValue = "DINE_IN") OrderType orderType,
            @RequestParam(required = false) String customerIdentifier,
            @RequestParam(required = false) String recipientName,
            @RequestParam(required = false) String recipientPhone,
            @RequestParam(required = false) String note,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (quantity == null || quantity <= 0 || quantity > 50) {
            redirectAttributes.addFlashAttribute("errorMessage", "Số lượng món tại quầy phải từ 1 đến 50.");
            return "redirect:/admin/orders?error=invalid_qty";
        }
        User matchedUser = null;
        if (customerIdentifier != null && !customerIdentifier.isBlank() && userRepository != null) {
            String key = customerIdentifier.trim();
            matchedUser = userRepository.findByEmailOrPhoneNumber(key.toLowerCase(Locale.ROOT), key)
                    .or(() -> userRepository.findByEmailOrPhoneNumber(key, key))
                    .orElse(null);
        }

        OrderType safeType = (orderType == OrderType.TAKE_AWAY) ? OrderType.TAKE_AWAY : OrderType.DINE_IN;
        String finalName = (recipientName != null && !recipientName.isBlank()) ? recipientName.trim()
                : (matchedUser != null && matchedUser.getFullName() != null ? matchedUser.getFullName() : "Khách Tại Quầy");
        String finalPhone = (recipientPhone != null && !recipientPhone.isBlank()) ? recipientPhone.trim()
                : (matchedUser != null && matchedUser.getPhoneNumber() != null ? matchedUser.getPhoneNumber() : "0900000000");

        com.utecoffe.dto.request.OrderCreateRequest req = new com.utecoffe.dto.request.OrderCreateRequest();
        req.setStoreId(storeId);
        req.setOrderType(safeType);
        req.setPaymentMethod(com.utecoffe.enums.PaymentMethod.COD);
        req.setRecipientName(finalName);
        req.setRecipientPhone(finalPhone);
        req.setDeliveryAddress("Ghi nhận trực tiếp tại quầy chi nhánh");
        req.setNote(note != null ? note.trim() : "Đơn tại quán (POS)");

        com.utecoffe.dto.request.OrderCreateRequest.OrderItemRequest itemReq = new com.utecoffe.dto.request.OrderCreateRequest.OrderItemRequest();
        itemReq.setProductId(productId);
        if (productSizeRepository != null && size != null && !size.isBlank()) {
            String sizeKey = size.trim().toUpperCase();
            productSizeRepository.findByProductId(productId).stream()
                    .filter(ps -> ps.getSizeName() != null && ps.getSizeName().trim().equalsIgnoreCase(sizeKey))
                    .findFirst()
                    .ifPresent(ps -> itemReq.setProductSizeId(ps.getId()));
        }
        itemReq.setQuantity(quantity);
        req.setItems(List.of(itemReq));

        Order created = orderService.createOrder(req, matchedUser != null ? matchedUser.getId() : null);
        // Record completed in-store payment through unified pipeline so order history & UTEClub points stay 100% synced
        orderService.updateOrderStatus(created.getId(), OrderStatus.PREPARING, "Ghi nhận đơn tại quầy POS");
        orderService.updateOrderStatus(created.getId(), OrderStatus.COMPLETED, "Hoàn tất thanh toán tại quầy POS");
        if (notificationService != null) {
            notificationService.notifyOrderStatusChanged(created, "Đơn tại quầy hoàn tất");
        }
        return "redirect:/admin/orders?success=pos_created";
    }

    @PostMapping("/orders/{orderId}/status")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> updateOrderStatus(@PathVariable Long orderId,
                                                                 @RequestParam OrderStatus status,
                                                                 @RequestParam(required = false) String note) {
        Order updated = orderService.updateOrderStatus(orderId, status, note);
        if (notificationService != null) {
            notificationService.notifyOrderStatusChanged(updated, note);
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("orderId", orderId);
        resp.put("status", updated.getStatus().name());
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/stores")
    public String stores(Model model) {
        List<Store> stores = storeRepository.findAll();
        List<StoreTable> tables = storeTableRepository.findAll();
        List<TableReservation> reservations = tableReservationRepository.findAllWithDetails();
        if (reservations == null || reservations.isEmpty()) {
            reservations = tableReservationRepository.findAll().stream()
                    .sorted(Comparator.comparing(TableReservation::getId).reversed())
                    .limit(200)
                    .toList();
        }

        long occupiedTablesCount = tables.stream().filter(t -> Boolean.TRUE.equals(t.getIsOccupied())).count();
        long activeStoresCount = stores.stream().filter(s -> Boolean.TRUE.equals(s.getIsActive())).count();

        model.addAttribute("stores", stores);
        model.addAttribute("activeStoreCount", activeStoresCount);
        model.addAttribute("tables", tables);
        model.addAttribute("reservations", reservations);
        model.addAttribute("totalTables", tables.size());
        model.addAttribute("occupiedTablesCount", occupiedTablesCount);
        return "admin/stores";
    }

    @PostMapping("/stores/create")
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.cache.annotation.CacheEvict(value = "active_stores", allEntries = true)
    public String createStore(
            @RequestParam("name") String name,
            @RequestParam("address") String address,
            @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
            @RequestParam(value = "openingTime", defaultValue = "07:00") String openingTime,
            @RequestParam(value = "closingTime", defaultValue = "22:30") String closingTime,
            @RequestParam(value = "latitude", required = false) Double latitude,
            @RequestParam(value = "longitude", required = false) Double longitude) {
        if (name == null || name.isBlank() || address == null || address.isBlank()) {
            throw new IllegalArgumentException("Tên chi nhánh và địa chỉ không được để trống");
        }
        double safeLat = (latitude != null && Double.isFinite(latitude) && latitude >= -90.0 && latitude <= 90.0)
                ? latitude : 10.7769;
        double safeLng = (longitude != null && Double.isFinite(longitude) && longitude >= -180.0 && longitude <= 180.0)
                ? longitude : 106.7009;

        Store savedStore = storeRepository.save(Store.builder()
                .name(name.trim())
                .address(address.trim())
                .phoneNumber(phoneNumber != null && !phoneNumber.isBlank() ? phoneNumber.trim() : "1900 2026")
                .openingTime(openingTime != null && !openingTime.isBlank() ? openingTime.trim() : "07:00")
                .closingTime(closingTime != null && !closingTime.isBlank() ? closingTime.trim() : "22:30")
                .latitude(safeLat)
                .longitude(safeLng)
                .isActive(true)
                .build());

        // Automatically initialize starter tables and ingredient stock for the new branch
        if (storeTableRepository != null) {
            String prefix = "CN" + savedStore.getId();
            storeTableRepository.save(StoreTable.builder().store(savedStore).tableNumber(prefix + "-01").capacity(2).isOccupied(false).isActive(true).build());
            storeTableRepository.save(StoreTable.builder().store(savedStore).tableNumber(prefix + "-02").capacity(4).isOccupied(false).isActive(true).build());
            storeTableRepository.save(StoreTable.builder().store(savedStore).tableNumber(prefix + "-03").capacity(4).isOccupied(false).isActive(true).build());
            storeTableRepository.save(StoreTable.builder().store(savedStore).tableNumber(prefix + "-VIP").capacity(8).isOccupied(false).isActive(true).build());
        }
        if (ingredientRepository != null && storeInventoryRepository != null) {
            for (Ingredient ing : ingredientRepository.findAll()) {
                storeInventoryRepository.save(StoreInventory.builder()
                        .store(savedStore)
                        .ingredient(ing)
                        .currentStock(BigDecimal.valueOf(80000))
                        .safetyStock(ing.getMinThreshold() != null ? ing.getMinThreshold() : BigDecimal.valueOf(5000))
                        .lastRestockedAt(LocalDateTime.now())
                        .build());
            }
        }
        return "redirect:/admin/stores?success=create";
    }

    @PostMapping("/stores/{id}/update")
    @org.springframework.cache.annotation.CacheEvict(value = "active_stores", allEntries = true)
    public String updateStore(
            @PathVariable("id") Long id,
            @RequestParam("name") String name,
            @RequestParam("address") String address,
            @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
            @RequestParam(value = "openingTime", defaultValue = "07:00") String openingTime,
            @RequestParam(value = "closingTime", defaultValue = "22:30") String closingTime,
            @RequestParam(value = "latitude", required = false) Double latitude,
            @RequestParam(value = "longitude", required = false) Double longitude) {
        if (name == null || name.isBlank() || address == null || address.isBlank()) {
            throw new IllegalArgumentException("Tên chi nhánh và địa chỉ không được để trống");
        }
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Chi nhánh không tồn tại: " + id));
        store.setName(name.trim());
        store.setAddress(address.trim());
        if (phoneNumber != null && !phoneNumber.isBlank()) store.setPhoneNumber(phoneNumber.trim());
        if (openingTime != null && !openingTime.isBlank()) store.setOpeningTime(openingTime.trim());
        if (closingTime != null && !closingTime.isBlank()) store.setClosingTime(closingTime.trim());
        if (latitude != null && Double.isFinite(latitude) && latitude >= -90.0 && latitude <= 90.0) store.setLatitude(latitude);
        if (longitude != null && Double.isFinite(longitude) && longitude >= -180.0 && longitude <= 180.0) store.setLongitude(longitude);
        storeRepository.save(store);
        return "redirect:/admin/stores?success=update";
    }

    @PostMapping("/stores/{id}/toggle")
    @ResponseBody
    @org.springframework.cache.annotation.CacheEvict(value = "active_stores", allEntries = true)
    public ResponseEntity<Map<String, Object>> toggleStore(@PathVariable("id") Long id) {
        Optional<Store> opt = storeRepository.findById(id);
        if (opt.isPresent()) {
            Store st = opt.get();
            st.setIsActive(!Boolean.TRUE.equals(st.getIsActive()));
            storeRepository.save(st);
            return ResponseEntity.ok(Map.of("success", true, "isActive", st.getIsActive()));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Không tìm thấy chi nhánh"));
    }

    @PostMapping("/reservations/{id}/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> updateReservationStatus(@PathVariable Long id,
                                                                       @RequestParam ReservationStatus status) {
        try {
            TableReservation updated = tableReservationService.updateStatus(id, status);
            return ResponseEntity.ok(Map.of("success", true, "id", id, "status", updated.getStatus().name()));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
        }
    }

    @GetMapping("/coupons")
    public String coupons(Model model) {
        List<Coupon> allCoupons = couponRepository.findAll().stream()
                .sorted(Comparator.comparing(Coupon::getId).reversed())
                .toList();
        long activeCouponCount = allCoupons.stream()
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .count();
        model.addAttribute("coupons", allCoupons);
        model.addAttribute("activeCouponCount", activeCouponCount);
        return "admin/coupons";
    }

    @PostMapping("/coupons/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createCoupon(@RequestParam String code,
                                                            @RequestParam String title,
                                                            @RequestParam DiscountType discountType,
                                                            @RequestParam BigDecimal discountValue,
                                                            @RequestParam(required = false, defaultValue = "0") BigDecimal minOrderValue,
                                                            @RequestParam(required = false, defaultValue = "1000") Integer usageLimit) {
        String normalizedCode = code != null ? code.toUpperCase().trim() : "";
        if (normalizedCode.isEmpty() || title == null || title.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Mã và tiêu đề voucher không được để trống"));
        }
        if (couponRepository.findByCode(normalizedCode).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Mã ưu đãi '" + normalizedCode + "' đã tồn tại"));
        }
        if (discountValue == null || discountValue.signum() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Giá trị giảm phải lớn hơn 0"));
        }
        BigDecimal maxDiscount = (discountType == DiscountType.PERCENTAGE)
                ? BigDecimal.valueOf(50000)
                : discountValue;
        Coupon c = Coupon.builder()
                .code(normalizedCode)
                .title(title.trim())
                .discountType(discountType)
                .discountValue(discountType == DiscountType.PERCENTAGE ? discountValue.min(BigDecimal.valueOf(100)) : discountValue)
                .minOrderValue(minOrderValue != null ? minOrderValue.max(BigDecimal.ZERO) : BigDecimal.ZERO)
                .maxDiscountAmount(maxDiscount)
                .usageLimit(usageLimit != null && usageLimit > 0 ? usageLimit : 1000)
                .usedCount(0)
                .isActive(true)
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusMonths(6))
                .build();
        couponRepository.save(c);
        return ResponseEntity.ok(Map.of("success", true, "code", c.getCode()));
    }

    @PostMapping("/coupons/{id}/toggle")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> toggleCoupon(@PathVariable Long id) {
        Optional<Coupon> opt = couponRepository.findById(id);
        if (opt.isPresent()) {
            Coupon c = opt.get();
            c.setIsActive(!Boolean.TRUE.equals(c.getIsActive()));
            couponRepository.save(c);
            return ResponseEntity.ok(Map.of("success", true, "isActive", c.getIsActive()));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false));
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/products";
    }

    @PostMapping("/products/create")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_featured", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public String createProduct(
            @RequestParam("name") String name,
            @RequestParam(value = "slug", required = false) String slug,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam("basePrice") BigDecimal basePrice,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "imageUrl", required = false) String imageUrl,
            @RequestParam(value = "isFeatured", defaultValue = "false") Boolean isFeatured,
            @RequestParam(value = "isAvailable", defaultValue = "true") Boolean isAvailable) {

        if (name == null || name.isBlank() || basePrice == null || basePrice.signum() <= 0) {
            throw new IllegalArgumentException("Tên món phải hợp lệ và giá niêm yết phải lớn hơn 0");
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại: " + categoryId));

        String finalSlug = (slug != null && !slug.isBlank()) ? slug.trim().toLowerCase()
                : name.trim().toLowerCase()
                        .replaceAll("[àáạảãâầấậẩẫăằắặẳẵ]", "a")
                        .replaceAll("[èéẹẻẽêềếệểễ]", "e")
                        .replaceAll("[ìíịỉĩ]", "i")
                        .replaceAll("[òóọỏõôồốộổỗơờớợởỡ]", "o")
                        .replaceAll("[ùúụủũưừứựửữ]", "u")
                        .replaceAll("[ỳýỵỷỹ]", "y")
                        .replaceAll("[đ]", "d")
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "") + "-" + (System.currentTimeMillis() % 10000);
        if (productRepository.findBySlug(finalSlug).isPresent()) {
            finalSlug = finalSlug + "-" + java.util.UUID.randomUUID().toString().substring(0, 4);
        }

        String finalImg = (imageUrl != null && !imageUrl.isBlank()) ? imageUrl.trim()
                : "https://images.unsplash.com/photo-1541167760496-1628856ab772?auto=format&fit=crop&w=400&q=80";

        Product product = Product.builder()
                .name(name.trim())
                .slug(finalSlug)
                .category(category)
                .basePrice(basePrice)
                .description(description != null ? description.trim() : "")
                .imageUrl(finalImg)
                .isFeatured(isFeatured != null && isFeatured)
                .isAvailable(isAvailable != null && isAvailable)
                .build();
        Product saved = productRepository.save(product);

        if (productSizeRepository != null) {
            productSizeRepository.save(ProductSize.builder().product(saved).sizeName("S").extraPrice(BigDecimal.ZERO).build());
            productSizeRepository.save(ProductSize.builder().product(saved).sizeName("M").extraPrice(BigDecimal.valueOf(6000)).build());
            productSizeRepository.save(ProductSize.builder().product(saved).sizeName("L").extraPrice(BigDecimal.valueOf(12000)).build());
        }

        return "redirect:/admin/products?success=create";
    }

    @PostMapping("/products/{id}/update")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_featured", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public String updateProduct(
            @PathVariable("id") Long id,
            @RequestParam("name") String name,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam("basePrice") BigDecimal basePrice,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "imageUrl", required = false) String imageUrl,
            @RequestParam(value = "isFeatured", defaultValue = "false") Boolean isFeatured,
            @RequestParam(value = "isAvailable", defaultValue = "true") Boolean isAvailable) {

        Product p = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại: " + id));

        if (name == null || name.isBlank() || basePrice == null || basePrice.signum() <= 0) {
            throw new IllegalArgumentException("Tên món phải hợp lệ và giá niêm yết phải lớn hơn 0");
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại: " + categoryId));

        p.setName(name.trim());
        p.setCategory(category);
        p.setBasePrice(basePrice);
        if (description != null) p.setDescription(description.trim());
        if (imageUrl != null && !imageUrl.isBlank()) p.setImageUrl(imageUrl.trim());
        p.setIsFeatured(isFeatured != null && isFeatured);
        p.setIsAvailable(isAvailable != null && isAvailable);
        productRepository.save(p);

        return "redirect:/admin/products?success=update";
    }

    @PostMapping("/products/{id}/delete")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_featured", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public String deleteProduct(@PathVariable("id") Long id) {
        Optional<Product> opt = productRepository.findById(id);
        if (opt.isPresent()) {
            Product p = opt.get();
            p.setIsAvailable(false);
            productRepository.save(p);
        }
        return "redirect:/admin/products?success=delete";
    }

    @PostMapping("/categories/create")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_categories", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public String createCategory(
            @RequestParam("name") String name,
            @RequestParam(value = "slug", required = false) String slug,
            @RequestParam(value = "description", required = false) String description) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên danh mục không được để trống");
        }
        String finalSlug = (slug != null && !slug.isBlank()) ? slug.trim().toLowerCase()
                : name.trim().toLowerCase()
                        .replaceAll("[àáạảãâầấậẩẫăằắặẳẵ]", "a")
                        .replaceAll("[èéẹẻẽêềếệểễ]", "e")
                        .replaceAll("[ìíịỉĩ]", "i")
                        .replaceAll("[òóọỏõôồốộổỗơờớợởỡ]", "o")
                        .replaceAll("[ùúụủũưừứựửữ]", "u")
                        .replaceAll("[ỳýỵỷỹ]", "y")
                        .replaceAll("[đ]", "d")
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-|-$", "") + "-" + (System.currentTimeMillis() % 1000);

        Category cat = Category.builder()
                .name(name.trim())
                .slug(finalSlug)
                .description(description != null ? description.trim() : "")
                .isActive(true)
                .build();
        categoryRepository.save(cat);
        return "redirect:/admin/products?success=cat_create";
    }

    @PostMapping("/categories/{id}/update")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_categories", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products", allEntries = true)
    })
    public String updateCategory(
            @PathVariable("id") Long id,
            @RequestParam("name") String name,
            @RequestParam(value = "description", required = false) String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên danh mục không được để trống");
        }
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại: " + id));
        cat.setName(name.trim());
        if (description != null) cat.setDescription(description.trim());
        categoryRepository.save(cat);
        return "redirect:/admin/products?success=cat_update";
    }

    @PostMapping("/categories/{id}/delete")
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_categories", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public String deleteCategory(@PathVariable("id") Long id) {
        Optional<Category> opt = categoryRepository.findById(id);
        if (opt.isPresent()) {
            Category cat = opt.get();
            cat.setIsActive(false);
            categoryRepository.save(cat);
        }
        return "redirect:/admin/products?success=cat_delete";
    }

    @PostMapping("/products/{id}/toggle")
    @ResponseBody
    @org.springframework.cache.annotation.Caching(evict = {
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_featured", allEntries = true),
            @org.springframework.cache.annotation.CacheEvict(value = "catalog_products_by_cat", allEntries = true)
    })
    public ResponseEntity<Map<String, Object>> toggleProduct(@PathVariable Long id) {
        Optional<Product> opt = productRepository.findById(id);
        if (opt.isPresent()) {
            Product p = opt.get();
            p.setIsAvailable(!Boolean.TRUE.equals(p.getIsAvailable()));
            productRepository.save(p);
            return ResponseEntity.ok(Map.of("success", true, "isAvailable", p.getIsAvailable()));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false));
    }

    @GetMapping("/inventory")
    public String inventory(Model model) {
        List<StoreInventory> inventories = storeInventoryRepository.findAllWithStoreAndIngredient();
        if (inventories == null || inventories.isEmpty()) {
            inventories = storeInventoryRepository.findAll();
        }
        long lowStockCount = inventories.stream()
                .filter(i -> i.getCurrentStock() != null && i.getSafetyStock() != null
                        && i.getCurrentStock().compareTo(i.getSafetyStock()) <= 0)
                .count();

        List<InventoryLog> recentLogs = inventoryLogRepository.findRecentWithDetails(
                org.springframework.data.domain.PageRequest.of(0, 20));
        if (recentLogs == null || recentLogs.isEmpty()) {
            recentLogs = inventoryLogRepository.findAll().stream()
                    .sorted(Comparator.comparing(InventoryLog::getId).reversed())
                    .limit(20)
                    .toList();
        }

        model.addAttribute("inventories", inventories);
        model.addAttribute("stores", storeRepository.findAll());
        model.addAttribute("ingredients", ingredientRepository.findAll());
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("logs", recentLogs);
        return "admin/inventory";
    }

    @PostMapping("/inventory/{id}/restock")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> restockInventory(@PathVariable Long id,
                                                                @RequestParam BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Số lượng nhập kho phải lớn hơn 0"));
        }
        Optional<StoreInventory> opt = storeInventoryRepository.findWithLockById(id)
                .or(() -> storeInventoryRepository.findById(id));
        if (opt.isPresent()) {
            StoreInventory inv = opt.get();
            BigDecimal current = inv.getCurrentStock() != null ? inv.getCurrentStock() : BigDecimal.ZERO;
            inv.setCurrentStock(current.add(amount));
            inv.setLastRestockedAt(LocalDateTime.now());
            storeInventoryRepository.save(inv);
            if (inventoryLogRepository != null) {
                inventoryLogRepository.save(InventoryLog.builder()
                        .store(inv.getStore())
                        .ingredient(inv.getIngredient())
                        .quantityChange(amount)
                        .transactionType(com.utecoffe.enums.InventoryTransactionType.IMPORT)
                        .note("Nhập bổ sung kho trực tiếp từ Bảng điều khiển Quản trị")
                        .build());
            }
            return ResponseEntity.ok(Map.of("success", true, "newStock", inv.getCurrentStock()));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false));
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId).reversed())
                .toList());
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle-status")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> toggleUserStatus(
            @PathVariable Long id,
            org.springframework.security.core.Authentication auth) {
        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Không tìm thấy người dùng #" + id));
        }
        User target = opt.get();
        if (auth != null && target.getEmail() != null && target.getEmail().equalsIgnoreCase(auth.getName())) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Không thể tự khóa tài khoản quản trị đang đăng nhập!"));
        }
        target.setStatus(!Boolean.TRUE.equals(target.getStatus()));
        userRepository.save(target);
        return ResponseEntity.ok(Map.of("success", true, "status", Boolean.TRUE.equals(target.getStatus())));
    }

    @GetMapping("/reviews")
    public String reviews(Model model) {
        List<Review> allReviews = reviewRepository.findAll().stream()
                .sorted(Comparator.comparing(Review::getId).reversed())
                .toList();
        double avg = allReviews.stream()
                .filter(r -> r.getRating() != null)
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        long positiveCount = allReviews.stream()
                .filter(r -> r.getRating() != null && r.getRating() >= 4)
                .count();
        long repliedCount = allReviews.stream()
                .filter(r -> r.getAdminReply() != null && !r.getAdminReply().isBlank())
                .count();
        long totalRev = allReviews.size();
        double positivePct = totalRev > 0 ? (positiveCount * 100.0 / totalRev) : 100.0;
        model.addAttribute("reviews", allReviews);
        model.addAttribute("avgRatingDisplay", String.format(Locale.US, "%.1f", avg));
        model.addAttribute("positiveRateDisplay", String.format(Locale.US, "%.1f", positivePct));
        model.addAttribute("repliedCount", repliedCount);
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/reply")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> replyReview(@PathVariable Long id, @RequestParam String reply) {
        if (reply == null || reply.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Nội dung phản hồi không được để trống"));
        }
        if (reviewRepository == null) {
            return ResponseEntity.status(503).body(Map.of("success", false, "message", "Dịch vụ đánh giá chưa sẵn sàng"));
        }
        Optional<Review> opt = reviewRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of("success", false, "message", "Không tìm thấy đánh giá #" + id));
        }
        Review rev = opt.get();
        String trimmed = reply.trim();
        rev.setAdminReply(trimmed.length() > 1000 ? trimmed.substring(0, 1000) : trimmed);
        rev.setRepliedAt(LocalDateTime.now());
        reviewRepository.save(rev);
        return ResponseEntity.ok(Map.of("success", true, "adminReply", rev.getAdminReply(), "message", "Đã lưu & gửi phản hồi CSKH tới khách hàng"));
    }

    @GetMapping("/suppliers")
    public String suppliers(Model model) {
        model.addAttribute("suppliers", supplierRepository.findAll());
        model.addAttribute("purchaseOrders", purchaseOrderRepository.findAll().stream()
                .sorted(Comparator.comparing(PurchaseOrder::getId).reversed())
                .toList());
        model.addAttribute("stores", storeRepository.findAll());
        return "admin/suppliers";
    }

    @PostMapping("/suppliers/po/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createPurchaseOrder(@RequestParam Long storeId,
                                                                   @RequestParam Long supplierId,
                                                                   @RequestParam BigDecimal totalAmount) {
        if (totalAmount == null || totalAmount.signum() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Tổng giá trị đơn PO phải lớn hơn 0"));
        }
        Store store = storeRepository.findById(storeId).orElse(null);
        Supplier supplier = supplierRepository.findById(supplierId).orElse(null);
        if (store != null && supplier != null) {
            String poCode = "PO-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            PurchaseOrder po = PurchaseOrder.builder()
                    .store(store)
                    .supplier(supplier)
                    .orderCode(poCode)
                    .totalAmount(totalAmount)
                    .status("SENT")
                    .build();
            purchaseOrderRepository.save(po);
            return ResponseEntity.ok(Map.of("success", true, "code", poCode));
        }
        return ResponseEntity.badRequest().body(Map.of("success", false));
    }

    @PostMapping("/suppliers/po/{id}/status")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> updatePoStatus(@PathVariable Long id, @RequestParam String status) {
        Optional<PurchaseOrder> opt = purchaseOrderRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Không tìm thấy đơn đặt hàng PO"));
        }
        PurchaseOrder po = opt.get();
        String currentStatus = po.getStatus() != null ? po.getStatus().trim().toUpperCase() : "DRAFT";
        String targetStatus = status != null ? status.trim().toUpperCase() : "";
        if (!Set.of("DRAFT", "SENT", "CONFIRMED", "IN_TRANSIT", "RECEIVED", "CANCELLED").contains(targetStatus)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Trạng thái đơn PO không hợp lệ: " + status));
        }

        if (currentStatus.equals(targetStatus)) {
            return ResponseEntity.ok(Map.of("success", true, "status", currentStatus, "idempotent", true));
        }
        if ("RECEIVED".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Đơn PO đã kết thúc ở trạng thái " + currentStatus + ", không thể chuyển sang " + targetStatus));
        }

        // When PO transitions to RECEIVED, automatically receive items into StoreInventory & update WAC cost
        int stockedLines = 0;
        if ("RECEIVED".equals(targetStatus) && purchaseOrderItemRepository != null && po.getStore() != null) {
            List<PurchaseOrderItem> items = purchaseOrderItemRepository.findByPurchaseOrderId(po.getId());
            if (items != null) {
                for (PurchaseOrderItem item : items) {
                    if (item == null || item.getIngredient() == null || item.getQuantity() == null || item.getQuantity().signum() <= 0) {
                        continue;
                    }
                    Ingredient ing = item.getIngredient();
                    BigDecimal inQty = item.getQuantity();
                    BigDecimal inUnitCost = item.getUnitCost() != null ? item.getUnitCost() : BigDecimal.ZERO;

                    StoreInventory inv = storeInventoryRepository
                            .findWithLockByStoreIdAndIngredientId(po.getStore().getId(), ing.getId())
                            .or(() -> storeInventoryRepository.findByStoreIdAndIngredientId(po.getStore().getId(), ing.getId()))
                            .orElseGet(() -> StoreInventory.builder()
                                    .store(po.getStore())
                                    .ingredient(ing)
                                    .currentStock(BigDecimal.ZERO)
                                    .safetyStock(ing.getMinThreshold() != null ? ing.getMinThreshold() : BigDecimal.valueOf(100))
                                    .build());

                    BigDecimal oldStock = inv.getCurrentStock() != null ? inv.getCurrentStock().max(BigDecimal.ZERO) : BigDecimal.ZERO;
                    BigDecimal newStock = oldStock.add(inQty);

                    // Weighted Moving Average Cost (WAC): (oldStock * oldCost + inQty * inUnitCost) / newStock
                    if (inUnitCost.signum() > 0 && newStock.signum() > 0 && ingredientRepository != null) {
                        BigDecimal oldCost = ing.getCurrentCostPrice() != null ? ing.getCurrentCostPrice().max(BigDecimal.ZERO) : inUnitCost;
                        BigDecimal wac = oldStock.multiply(oldCost).add(inQty.multiply(inUnitCost))
                                .divide(newStock, 2, java.math.RoundingMode.HALF_UP);
                        ing.setCurrentCostPrice(wac);
                        ingredientRepository.save(ing);
                    }

                    inv.setCurrentStock(newStock);
                    inv.setLastRestockedAt(LocalDateTime.now());
                    storeInventoryRepository.save(inv);

                    if (inventoryLogRepository != null) {
                        inventoryLogRepository.save(InventoryLog.builder()
                                .store(po.getStore())
                                .ingredient(ing)
                                .quantityChange(inQty)
                                .transactionType(com.utecoffe.enums.InventoryTransactionType.IMPORT)
                                .note("Nhập kho tự động theo đơn mua PO #" + po.getOrderCode())
                                .build());
                    }
                    stockedLines++;
                }
            }
        }

        po.setStatus(targetStatus);
        purchaseOrderRepository.save(po);
        return ResponseEntity.ok(Map.of("success", true, "status", targetStatus, "stockedLines", stockedLines));
    }

    @GetMapping("/recipes")
    public String recipes(Model model) {
        model.addAttribute("recipes", recipeRepository.findAll());
        model.addAttribute("products", productRepository.findAll());
        model.addAttribute("ingredients", ingredientRepository.findAll());
        return "admin/recipes";
    }

    @PostMapping("/recipes/create")
    @org.springframework.transaction.annotation.Transactional
    public String createRecipe(
            @RequestParam Long productId,
            @RequestParam Long ingredientId,
            @RequestParam BigDecimal quantityRequired) {
        if (quantityRequired == null || quantityRequired.signum() <= 0) {
            return "redirect:/admin/recipes?error=invalid_qty";
        }
        Product p = productRepository.findById(productId).orElse(null);
        Ingredient ing = ingredientRepository.findById(ingredientId).orElse(null);
        if (p == null || ing == null) {
            return "redirect:/admin/recipes?error=not_found";
        }
        recipeRepository.save(Recipe.builder()
                .product(p)
                .ingredient(ing)
                .quantityRequired(quantityRequired)
                .build());
        return "redirect:/admin/recipes?success=create";
    }

    @PostMapping("/recipes/{id}/delete")
    @org.springframework.transaction.annotation.Transactional
    public String deleteRecipe(@PathVariable Long id) {
        if (recipeRepository.existsById(id)) {
            recipeRepository.deleteById(id);
        }
        return "redirect:/admin/recipes?success=delete";
    }

    @GetMapping("/refunds")
    public String refunds(Model model) {
        List<Refund> allRefunds = refundRepository.findAll().stream()
                .sorted(Comparator.comparing(Refund::getId).reversed())
                .toList();
        long completedCnt = allRefunds.stream()
                .filter(r -> "REFUNDED".equalsIgnoreCase(r.getStatus()) || "REJECTED".equalsIgnoreCase(r.getStatus()))
                .count();
        model.addAttribute("refunds", allRefunds);
        model.addAttribute("refundCompletedCount", completedCnt);
        model.addAttribute("refundPendingCount", allRefunds.size() - completedCnt);
        return "admin/refunds";
    }

    @PostMapping("/refunds/{id}/status")
    @ResponseBody
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> updateRefundStatus(@PathVariable Long id, @RequestParam String status) {
        Optional<Refund> opt = refundRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Không tìm thấy yêu cầu hoàn tiền"));
        }
        Refund ref = opt.get();
        String current = ref.getStatus() != null ? ref.getStatus().trim().toUpperCase() : "PENDING";
        String normalized = status != null ? status.trim().toUpperCase() : "";
        if (!Set.of("PENDING", "APPROVED", "REFUNDED", "REJECTED").contains(normalized)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Trạng thái hoàn tiền không hợp lệ: " + status));
        }
        if (current.equals(normalized)) {
            return ResponseEntity.ok(Map.of("success", true, "status", current, "idempotent", true));
        }
        if ("REFUNDED".equals(current) || "REJECTED".equals(current)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Yêu cầu hoàn tiền đã kết thúc ở trạng thái " + current + ", không thể thay đổi"));
        }
        if ("APPROVED".equals(current) && "PENDING".equals(normalized)) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Không thể quay ngược yêu cầu hoàn tiền từ APPROVED về PENDING"));
        }
        ref.setStatus(normalized);
        if ("REFUNDED".equals(normalized) || "APPROVED".equals(normalized) || "REJECTED".equals(normalized)) {
            ref.setProcessedAt(LocalDateTime.now());
        }
        refundRepository.save(ref);
        return ResponseEntity.ok(Map.of("success", true, "status", normalized));
    }

    @PostMapping("/reservations/auto-expire")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> autoExpireReservations() {
        int expiredCount = tableReservationService.autoExpireOverdueReservations();
        return ResponseEntity.ok(Map.of(
                "success", true,
                "expiredCount", expiredCount,
                "message", "Đã tự động thu hồi " + expiredCount + " lịch đặt bàn quá giờ hẹn 30 phút"
        ));
    }

    @GetMapping("/api/analytics/executive")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.ExecutiveAnalyticsDto> getExecutiveAnalyticsApi() {
        return ResponseEntity.ok(analyticsService.getExecutiveAnalytics());
    }

    @GetMapping("/api/reservations/utilization/{storeId}")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.TableUtilizationDto> getTableUtilizationApi(@PathVariable Long storeId) {
        return ResponseEntity.ok(tableReservationService.getTableUtilization(storeId));
    }

    @GetMapping("/api/analytics/store/{storeId}")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.StoreSalesPerformanceDto> getStoreSalesPerformanceApi(@PathVariable Long storeId) {
        return ResponseEntity.ok(analyticsService.getStoreProductSalesAnalytics(storeId));
    }

    @GetMapping("/api/analytics/rfm")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.CustomerIntelligenceSummaryDto> getRfmAnalyticsApi() {
        return ResponseEntity.ok(customerIntelligenceService.analyzeCustomerSegments());
    }

    @GetMapping("/api/analytics/demand-forecast/{storeId}")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.SupplyChainForecastSummaryDto> getDemandForecastApi(@PathVariable Long storeId) {
        return ResponseEntity.ok(predictiveSupplyChainService.forecastStoreDemand(storeId));
    }

    @GetMapping("/api/analytics/anomalies")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.OperationalAnomalyReportDto> getOperationalAnomaliesApi(
            @RequestParam(required = false) Long storeId) {
        return ResponseEntity.ok(operationalAnomalyDetectionService.detectOperationalAnomalies(storeId));
    }

    @GetMapping("/api/analytics/markov-clv")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.MarkovClvSummaryDto> getMarkovClvApi(
            @RequestParam(defaultValue = "12") int horizonMonths) {
        return ResponseEntity.ok(customerLifetimeValueService.evaluatePortfolioMarkovClv(horizonMonths));
    }

    @GetMapping("/api/audit/merkle-proof")
    @ResponseBody
    public ResponseEntity<com.utecoffe.dto.response.MerkleAuditProofDto> getMerkleProofApi(
            @RequestParam(defaultValue = "PAYMENTS") String scope,
            @RequestParam(defaultValue = "0") int leafIndex) {
        return ResponseEntity.ok(merkleLedgerIntegrityService.auditLedgerAndGenerateProof(scope, leafIndex));
    }

    @GetMapping("/audit-logs")
    public String auditLogs(Model model) {
        model.addAttribute("logs", auditLogRepository.findTop50ByOrderByTimestampDesc());
        return "admin/audit-logs";
    }
}
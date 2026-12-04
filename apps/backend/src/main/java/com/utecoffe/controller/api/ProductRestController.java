package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.dto.response.FlavorPairingDto;
import com.utecoffe.dto.response.FuzzySearchResultDto;
import com.utecoffe.dto.response.TasteMatchResultDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.Product;
import com.utecoffe.service.FuzzySearchService;
import com.utecoffe.service.ProductService;
import com.utecoffe.service.RecommendationService;
import com.utecoffe.service.TasteProfileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductRestController {

    @Autowired
    private ProductService productService;

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private TasteProfileService tasteProfileService;

    @Autowired
    private FuzzySearchService fuzzySearchService;

    @Autowired
    private com.utecoffe.service.ContextualRecommendationService contextualRecommendationService;

    @Autowired
    private com.utecoffe.service.MenuEngineeringService menuEngineeringService;

    @Autowired
    private com.utecoffe.service.SmartComboBundleService smartComboBundleService;

    @Autowired
    private com.utecoffe.service.BeverageThermodynamicsService beverageThermodynamicsService;

    @Autowired
    private com.utecoffe.service.BayesianPriceElasticityService bayesianPriceElasticityService;

    @Autowired
    private com.utecoffe.service.CaffeinePharmacokineticsService caffeinePharmacokineticsService;

    @Autowired
    private com.utecoffe.service.MenuDemandShiftService menuDemandShiftService;

    @Autowired
    private com.utecoffe.service.SvdLatentFactorRecommenderService svdLatentFactorRecommenderService;

    @Autowired
    private com.utecoffe.service.ProductAffinitiesCommunityService productAffinitiesCommunityService;

    @Autowired
    private com.utecoffe.service.VickreyComboAuctionService vickreyComboAuctionService;

    @Autowired
    private com.utecoffe.service.PageRankMenuInfluenceService pageRankMenuInfluenceService;

    @Autowired
    private com.utecoffe.service.ColdBrewSteepDiffusionService coldBrewSteepDiffusionService;

    @Autowired
    private com.utecoffe.service.QuadraticMarkowitzMenuService quadraticMarkowitzMenuService;

    @Autowired
    private com.utecoffe.service.SpectralMenuEmbeddingService spectralMenuEmbeddingService;

    @Autowired
    private com.utecoffe.service.PrincipalComponentMenuPcaService principalComponentMenuPcaService;

    @Autowired
    private com.utecoffe.service.ContextualLinUcbPairingService contextualLinUcbPairingService;

    @Autowired
    private com.utecoffe.service.ShapleyBundleAttributionService shapleyBundleAttributionService;

    @Autowired
    private com.utecoffe.service.ParetoSkylineMenuService paretoSkylineMenuService;

    @Autowired
    private com.utecoffe.service.ChebyshevBlendCenterService chebyshevBlendCenterService;

    @Autowired
    private com.utecoffe.service.AuthService authService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> getAll() {
        return ResponseEntity.ok(ApiResponse.success(productService.getAllAvailable(), "Danh sach thuc don"));
    }

    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<Product>>> getFeatured() {
        return ResponseEntity.ok(ApiResponse.success(productService.getFeaturedProducts(), "San pham dac sac"));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Category>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.success(productService.getAllCategories(), "Danh muc mon"));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<ApiResponse<Product>> getBySlug(@PathVariable("slug") String slug) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductBySlug(slug), "Chi tiet mon"));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Product>>> search(@RequestParam("q") String q) {
        return ResponseEntity.ok(ApiResponse.success(productService.search(q), "Ket qua tim kiem"));
    }

    @GetMapping("/fuzzy-search")
    public ResponseEntity<ApiResponse<List<FuzzySearchResultDto>>> fuzzySearch(
            @RequestParam("q") String q,
            @RequestParam(value = "threshold", defaultValue = "0.35") double threshold,
            @RequestParam(value = "limit", defaultValue = "8") int limit) {
        String safeQ = (q != null && q.length() > 120) ? q.substring(0, 120) : (q != null ? q : "");
        double safeThreshold = Double.isFinite(threshold) ? Math.max(0.05, Math.min(0.99, threshold)) : 0.35;
        int safeLimit = Math.max(1, Math.min(50, limit));
        return ResponseEntity.ok(ApiResponse.success(
                fuzzySearchService.fuzzySearch(safeQ, safeThreshold, safeLimit),
                "Kết quả tìm kiếm sản phẩm"));
    }

    @GetMapping("/taste-match")
    public ResponseEntity<ApiResponse<List<TasteMatchResultDto>>> matchTaste(
            @RequestParam(value = "acidity", defaultValue = "3.5") double acidity,
            @RequestParam(value = "body", defaultValue = "3.5") double body,
            @RequestParam(value = "sweetness", defaultValue = "3.5") double sweetness,
            @RequestParam(value = "bitterness", defaultValue = "3.5") double bitterness,
            @RequestParam(value = "aroma", defaultValue = "3.5") double aroma,
            @RequestParam(value = "limit", defaultValue = "4") int limit) {
        double a = Double.isFinite(acidity) ? Math.max(0.0, Math.min(5.0, acidity)) : 3.5;
        double b = Double.isFinite(body) ? Math.max(0.0, Math.min(5.0, body)) : 3.5;
        double s = Double.isFinite(sweetness) ? Math.max(0.0, Math.min(5.0, sweetness)) : 3.5;
        double bi = Double.isFinite(bitterness) ? Math.max(0.0, Math.min(5.0, bitterness)) : 3.5;
        double ar = Double.isFinite(aroma) ? Math.max(0.0, Math.min(5.0, aroma)) : 3.5;
        int safeLimit = Math.max(1, Math.min(30, limit));
        return ResponseEntity.ok(ApiResponse.success(
                tasteProfileService.matchPalate(a, b, s, bi, ar, safeLimit),
                "Gợi ý hương vị cà phê phù hợp với gu thưởng thức"));
    }

    @GetMapping("/{id}/pairings")
    public ResponseEntity<ApiResponse<List<FlavorPairingDto>>> getPairings(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getPairingsForProduct(id), "Goi y ghep vi thuong hang"));
    }

    @GetMapping("/trending")
    public ResponseEntity<ApiResponse<List<Product>>> getTrending(
            @RequestParam(value = "limit", defaultValue = "4") int limit,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            var user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getTrendingOrPersonalized(userId, limit), "Thuc don thinh hanh"));
    }

    @GetMapping("/contextual-recommendations")
    public ResponseEntity<ApiResponse<List<com.utecoffe.dto.response.ContextualRecommendationDto>>> getContextualRecommendations(
            @RequestParam(value = "hour", required = false) Integer hour,
            @RequestParam(value = "limit", defaultValue = "6") int limit,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            var user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        return ResponseEntity.ok(ApiResponse.success(
                contextualRecommendationService.recommendForContext(userId, hour, limit),
                "Gợi ý cá nhân hóa theo nhịp sinh học và hồ sơ vị giác"));
    }

    @GetMapping("/menu-engineering")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuEngineeringReportDto>> getMenuEngineering(
            @RequestParam(value = "storeId", required = false) Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                menuEngineeringService.analyzeMenuPortfolio(storeId),
                "Ma trận kỹ thuật thực đơn Kasavana-Smith & tối ưu lợi nhuận"));
    }

    @GetMapping("/smart-combos")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SmartComboBundleDto>> getSmartCombos(
            @RequestParam(value = "limit", defaultValue = "6") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                smartComboBundleService.synthesizeParetoCombos(limit),
                "Gợi ý Combo Cà phê & Bánh nướng tối ưu đa mục tiêu Pareto-TOPSIS"));
    }

    @GetMapping("/{id}/thermodynamics")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.BeverageThermodynamicsDto>> getBeverageThermodynamics(
            @PathVariable("id") Long id,
            @RequestParam(value = "transitMinutes", defaultValue = "20") int transitMinutes,
            @RequestParam(value = "ambientTempC", defaultValue = "32.0") double ambientTempC,
            @RequestParam(value = "thermalBag", defaultValue = "true") boolean thermalBag) {
        return ResponseEntity.ok(ApiResponse.success(
                beverageThermodynamicsService.simulateBeverageThermalAndTdsKinetics(id, transitMinutes, ambientTempC, thermalBag),
                "Dự báo nhiệt độ thưởng thức & chỉ số TDS chuẩn SCA khi giao hàng"));
    }

    @GetMapping("/elasticity-markdown")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ElasticityMarkdownPlanDto>> getElasticityMarkdown(
            @RequestParam(value = "storeId", defaultValue = "1") Long storeId,
            @RequestParam(value = "hour", required = false) Integer hour) {
        return ResponseEntity.ok(ApiResponse.success(
                bayesianPriceElasticityService.optimizeStoreMarkdownAndElasticity(storeId, hour),
                "Bảng giá linh hoạt theo độ co giãn cầu Lerner & quy hoạch động thanh lý cuối ngày Gallego-van Ryzin"));
    }

    @GetMapping("/caffeine-pharmacokinetics")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.CaffeinePharmacokineticsDto>> getCaffeinePharmacokinetics(
            @RequestParam(value = "hour", required = false) Integer hour,
            @RequestParam(value = "bedtimeHour", defaultValue = "23") Integer bedtimeHour,
            @RequestParam(value = "halfLifeHours", defaultValue = "5.0") Double halfLifeHours,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            var user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        return ResponseEntity.ok(ApiResponse.success(
                caffeinePharmacokineticsService.analyzeCaffeineProfileAndRecommend(userId, hour, bedtimeHour, halfLifeHours),
                "Hồ sơ dược động học Caffeine cá nhân hóa & gợi ý món bảo vệ giấc ngủ"));
    }

    @GetMapping("/demand-drift")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuDemandDriftDto>> getMenuDemandDrift(
            @RequestParam(value = "limit", defaultValue = "8") int limit) {
        return ResponseEntity.ok(ApiResponse.success(
                menuDemandShiftService.analyzeDemandShiftAndTrends(limit),
                "Cảnh báo dịch chuyển xu hướng thực đơn Jensen-Shannon & Mann-Kendall"));
    }

    @GetMapping("/svd-recommendations")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.LatentFactorRecommendationDto>> getSvdRecommendations(
            @RequestParam(value = "limit", defaultValue = "6") int limit,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            var user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        return ResponseEntity.ok(ApiResponse.success(
                svdLatentFactorRecommenderService.recommendViaAlsMatrixFactorization(userId, limit),
                "Gợi ý cá nhân hóa theo phân rã ma trận nhân tử ẩn Biased SVD"));
    }

    @GetMapping("/tasting-communities")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuCommunityGraphDto>> getTastingCommunities() {
        return ResponseEntity.ok(ApiResponse.success(
                productAffinitiesCommunityService.detectMenuCommunities(),
                "Phân cụm cộng đồng hương vị thực đơn theo thuật toán Louvain"));
    }

    @GetMapping("/vcg-combos")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuBundleVickreyAuctionDto>> getVcgCombos() {
        return ResponseEntity.ok(ApiResponse.success(
                vickreyComboAuctionService.evaluateVcgComboAuction(),
                "Đấu giá combo Vickrey-Clarke-Groves (VCG) trung thực kích cầu giờ vắng"));
    }

    @GetMapping("/pagerank-anchors")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuPageRankReportDto>> getMenuPageRank(
            @RequestParam(value = "topK", defaultValue = "8") int topK) {
        return ResponseEntity.ok(ApiResponse.success(
                pageRankMenuInfluenceService.rankMenuTrafficAnchors(topK),
                "Xếp hạng món mỏ neo thực đơn theo thuật toán PageRank"));
    }

    @GetMapping("/cold-brew-steep")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ColdBrewSteepPlanDto>> getColdBrewSteep(
            @RequestParam(value = "beanProfile", required = false) String beanProfile,
            @RequestParam(value = "steepTempCelsius", defaultValue = "5.0") double steepTempCelsius) {
        return ResponseEntity.ok(ApiResponse.success(
                coldBrewSteepDiffusionService.optimizeColdBrewSteep(beanProfile, steepTempCelsius),
                "Tối ưu thời gian ủ Cold Brew Golden-Section theo nhiệt độ kho lạnh"));
    }

    @GetMapping("/markowitz-mix")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MarkowitzMenuFrontierDto>> getMarkowitzMenuMix(
            @RequestParam(value = "riskAversionLambda", defaultValue = "1.5") double riskAversionLambda) {
        return ResponseEntity.ok(ApiResponse.success(
                quadraticMarkowitzMenuService.optimizeMenuPortfolio(riskAversionLambda),
                "Tối ưu danh mục sản phẩm biên lợi nhuận theo Markowitz Simplex QP"));
    }

    @GetMapping("/spectral-map")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.SpectralMenuMapDto>> getSpectralMap() {
        return ResponseEntity.ok(ApiResponse.success(
                spectralMenuEmbeddingService.embedMenuSpectralManifold(),
                "Nhúng bản đồ phổ thực đơn 2D bằng vectơ riêng Laplacian chuẩn hóa"));
    }

    @GetMapping("/pca-biplot")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.MenuPcaBiplotDto>> getPcaBiplot() {
        return ResponseEntity.ok(ApiResponse.success(
                principalComponentMenuPcaService.projectMenuOntoPrincipalComponents(),
                "Giảm chiều dữ liệu 4D sản phẩm về không gian thành phần chính PCA"));
    }

    @GetMapping("/linucb-contextual")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.LinUcbDaypartSlateDto>> getLinUcbContextual(
            @RequestParam(value = "hour", defaultValue = "9") int hour,
            @RequestParam(value = "rainy", defaultValue = "false") boolean rainy,
            @RequestParam(value = "alpha", defaultValue = "0.45") double alpha) {
        return ResponseEntity.ok(ApiResponse.success(
                contextualLinUcbPairingService.recommendContextualLinUcb(hour, rainy, alpha),
                "Đề xuất đồ uống theo ngữ cảnh với LinUCB Disjoint Ridge Bandit"));
    }

    @GetMapping("/shapley-fairness")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ShapleyMarginFairnessDto>> getShapleyFairness() {
        return ResponseEntity.ok(ApiResponse.success(
                shapleyBundleAttributionService.computeShapleyComboFairness(),
                "Phân bổ giá trị đóng góp công bằng của từng thành phần Combo bằng Shapley Value"));
    }

    @GetMapping("/pareto-skyline")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ParetoSkylineMenuDto>> getParetoSkyline() {
        return ResponseEntity.ok(ApiResponse.success(
                paretoSkylineMenuService.computeParetoMenuFrontier(),
                "Phân tích đường biên tối ưu đa mục tiêu Pareto Skyline & NSGA-II Crowding Distance"));
    }

    @GetMapping("/chebyshev-blend")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.PolytopeBlendMarginDto>> getChebyshevBlend() {
        return ResponseEntity.ok(ApiResponse.success(
                chebyshevBlendCenterService.solveRobustChebyshevBlend(),
                "Tối ưu phối trộn hương vị hạt nội vùng an toàn bằng Chebyshev Polytope Center"));
    }
}

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/brand/logo-horizontal-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset="docs/brand/logo-horizontal-light.svg">
    <img alt="UTECOFFE Master Logo" src="docs/brand/logo-horizontal-dark.svg" width="680">
  </picture>
</p>

<p align="center">
  <strong>Hệ Thống Website Thương Mại Điện Tử Chuỗi Bán Trà & Cà Phê Đặc Sản UTECoffe</strong><br>
  <em>Nền tảng thương mại đa kênh OMO (Online-Merge-Offline) • Quầy Barista thời gian thực KDS • Quản trị chuỗi cửa hàng F&B</em>
</p>

<p align="center">
  <a href="https://utecoffe.io.vn"><img src="https://img.shields.io/badge/Domain-utecoffe.io.vn-D4AF37?style=for-the-badge&logo=googlechrome&logoColor=black" alt="Official Domain"/></a>
  <a href="#-công-nghệ-sử-dụng"><img src="https://img.shields.io/badge/Java-21_LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21"/></a>
  <a href="#-công-nghệ-sử-dụng"><img src="https://img.shields.io/badge/Spring_Boot-3.3.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot 3.3.5"/></a>
  <a href="#-107-động-cơ-thuật-toán-doanh-nghiệp-waves-152"><img src="https://img.shields.io/badge/Algorithms-107_OR%2FML_Engines-FFD700?style=for-the-badge&logo=probot&logoColor=black" alt="107 Enterprise Algorithm Engines"/></a>
  <a href="#-cơ-sở-dữ-liệu-33-bảng-chuẩn-3nf"><img src="https://img.shields.io/badge/Database-33_Tables-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="33 DB Tables"/></a>
  <a href="#-kiểm-thử--ci-cd"><img src="https://img.shields.io/badge/Tests-251_JUnit5_PASS-brightgreen?style=for-the-badge" alt="251 Tests Passing"/></a>
  <a href="#-công-nghệ-sử-dụng"><img src="https://img.shields.io/badge/CI%2FCD-GitHub_Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="GitHub Actions"/></a>
  <a href="#-công-nghệ-sử-dụng"><img src="https://img.shields.io/badge/PRs-Welcome-brightgreen?style=for-the-badge" alt="PRs Welcome"/></a>
</p>

<p align="center">
  <a href="#-tên-miền-chính-thức-utecoffe-iovn">🌐 Tên Miền</a> •
  <a href="#-giới-thiệu-đề-tài">Giới Thiệu</a> •
  <a href="#-nghiệp-vụ-cốt-lõi">Nghiệp Vụ F&B</a> •
  <a href="#-kiến-trúc-hệ-thống">Kiến Trúc</a> •
  <a href="#-107-động-cơ-thuật-toán-doanh-nghiệp-waves-152">107 Thuật Toán</a> •
  <a href="#-cơ-sở-dữ-liệu-33-bảng-chuẩn-3nf">CSDL 33 Bảng</a> •
  <a href="#-cấu-trúc-dự-án--hồ-sơ-báo-cáo">Cấu Trúc & Báo Cáo</a> •
  <a href="#-hướng-dẫn-cài-đặt--chạy-thử-getting-started">Cài Đặt</a> •
  <a href="#-tác-giả--bản-quyền">Tác Giả</a>
</p>

---

## 🌐 Tên Miền Chính Thức: utecoffe.io.vn & Triển Khai 24/7

Hệ thống đã được thiết lập sẵn sàng để chạy trực tiếp trên tên miền chính thức **[https://utecoffe.io.vn](https://utecoffe.io.vn)** hoạt động 24/7 trên toàn thế giới:
- **Triển khai 24/7 Cloud (Render Blueprint):** Đã cấu hình sẵn file [`render.yaml`](render.yaml) và [`infra/railway/railway.json`](infra/railway/railway.json) hỗ trợ 1-click deploy Web + PostgreSQL database miễn phí chạy 24/24. Xem chi tiết tại [Hướng Dẫn Triển Khai 24/7](docs/deployment/render-24x7-deploy-guide.md).
- **DNS Records:** A Record `@` trỏ về IP máy chủ / VPS / Cloud, CNAME `www` trỏ về `utecoffe.io.vn`.
- **Nginx Reverse Proxy & SSL:** Đã tích hợp cấu hình mẫu tại [`infra/nginx/utecoffe.io.vn.conf`](infra/nginx/utecoffe.io.vn.conf) hỗ trợ tự động chuyển hướng HTTPS, HTTP/2, WebSocket STOMP (`/ws-utecoffe`), và nén Gzip.
- **SEO & Meta Tags:** Thẻ Canonical, OpenGraph, Twitter Card, `robots.txt` và `sitemap.xml` đã được cấu hình trỏ chuẩn xác về domain chính thức `https://utecoffe.io.vn`.
- **CORS & Cookies:** Đã cấp quyền CORS và cấu hình Session Cookie phân giải an toàn trên domain `utecoffe.io.vn`.
- **Tài liệu hướng dẫn triển khai:** Xem chi tiết tại [`docs/deployment/domain-setup-guide.md`](docs/deployment/domain-setup-guide.md) và [`docs/deployment/render-24x7-deploy-guide.md`](docs/deployment/render-24x7-deploy-guide.md).

---

---

## 📌 Giới Thiệu Đề Tài

**UTECOFFE** là đồ án xây dựng hệ thống website thương mại điện tử chuyên biệt phục vụ chuỗi cửa hàng bán lẻ trà và cà phê đặc sản, tích hợp mô hình OMO (*Online-Merge-Offline / Bán hàng đa kênh*). Dự án giải quyết trọn vẹn bài toán vận hành thực tế ngành dịch vụ ăn uống (F&B):
- **Đối với Khách hàng:** Đặt món giao tận nơi (*Delivery*) hoặc lấy tại quán (*Takeaway Pickup*), tùy biến kích cỡ/đường/đá/topping, đặt bàn trước trực tuyến, thanh toán đa kênh (VietQR, VNPay, MoMo, COD) và tích lũy điểm hội viên.
- **Đối với Quầy pha chế (Barista):** Màn hình KDS (*Kitchen Display System*) nhận đơn thời gian thực qua WebSocket STOMP, cập nhật tiến độ pha chế 1-chạm phản hồi tức thì về ứng dụng của khách hàng.
- **Đối với Quản lý & Ban điều hành:** Quản lý tồn kho theo từng chi nhánh, định lượng công thức nguyên liệu (BOM), báo cáo doanh thu trực quan bằng Chart.js và phân quyền dữ liệu nghiêm ngặt theo **4 vai trò** (`ROLE_ADMIN`, `ROLE_STORE_MANAGER`, `ROLE_BARISTA`, `ROLE_CUSTOMER`).

- **Đơn vị đào tạo:** Trường Đại học Sư phạm Kỹ thuật TP.HCM (HCMUTE)
- **Học phần:** Đồ án Lập trình Web / Hệ thống Thương mại Điện tử

---

## 🏛 Kiến Trúc Hệ Thống (Architecture Flow)

```mermaid
flowchart TD
    subgraph ClientLayer["Tầng Giao Diện Khách Hàng & Vận Hành"]
        WebClient["Khách Hàng (JSP/JSTL + Bootstrap 5)"]
        BaristaKDS["Màn Hình Barista KDS (WebSocket Realtime)"]
        AdminDashboard["Trang Quản Trị Chuỗi (SiteMesh 3.2.1 + Chart.js)"]
    end

    subgraph SecurityLayer["Tầng Bảo Mật & Xác Thực (Spring Security)"]
        JwtFilter["JWT Authentication Filter (12 REST Controllers / 207 Endpoints)"]
        SessionAuth["Session Cookie UTECOFFE_SESSION (9 MVC Controllers / 65 Handlers)"]
        RBAC["Phân Quyền RBAC (4 Roles)"]
    end

    subgraph ServiceLayer["Tầng Nghiệp Vụ & Động Cơ Xử Lý (Spring Boot 3.3.5 — 123 Services)"]
        OrderService["16 Core Services (Order, Inventory, Loyalty, Payment, Analytics...)"]
        AlgoEngines["107 Enterprise OR/ML/DSP/NLP/Graph Engines (Waves 1–52)"]
        WebSocketBroker["STOMP WebSocket Message Broker (/ws-utecoffe)"]
    end

    subgraph DataLayer["Tầng Lưu Trữ & Dịch Vụ Ngoài"]
        PostgreSQL[("PostgreSQL 16 Prod / H2 Local (33 Entities / 33 Tables)")]
        Cloudinary[("Cloudinary Media CDN")]
        PaymentGateways["Cổng Thanh Toán (VietQR, VNPay, MoMo, COD)"]
    end

    WebClient --> JwtFilter & SessionAuth
    BaristaKDS <--> WebSocketBroker
    AdminDashboard --> SessionAuth

    JwtFilter --> RBAC
    SessionAuth --> RBAC
    RBAC --> ServiceLayer

    OrderService --> WebSocketBroker
    ServiceLayer --> PostgreSQL
    OrderService --> Cloudinary
    OrderService --> PaymentGateways
```

---

## 🎯 14 Khối Nghiệp Vụ F&B Doanh Nghiệp & Chuỗi Cửa Hàng

| Khối Nghiệp Vụ | Mô Tả Chức Năng Chi Tiết |
| :--- | :--- |
| **1. Tùy Biến Đồ Uống (BOM Recipe)** | Hỗ trợ Size S/M/L, chọn % đường (0%, 30%, 50%, 70%, 100%, đường ăn kiêng), chọn mức đá (Nóng, 0%, 30%, 50%, 70%, 100%, Đá riêng), topping đa dạng (Trân châu, kem cheese, pudding). Với cà phê hạt: chọn mức độ rang (Light/Medium/Dark) và cỡ xay (Nguyên hạt, pha phin, pha máy Espresso, Cold Brew). Gợi ý bánh ngọt ăn kèm (Cross-sell). |
| **2. Bán Hàng Đa Kênh (Omnichannel)** | **Giao tận nơi (Delivery):** Tự động xác định chi nhánh gần nhất theo tọa độ địa lý (Haversine), tính phí vận chuyển theo khoảng cách thực tế (km).<br>**Lấy tại quán (Takeaway Pickup):** Khách chọn chi nhánh, đặt giờ hẹn nhận món và nhận mã QR nhận hàng tại quầy. |
| **3. Tồn Kho Đa Chi Nhánh (Store Stock)** | Kiểm soát tồn kho nguyên liệu độc lập tại từng cơ sở. Tự động chuyển trạng thái "Tạm hết món" tại chi nhánh thiếu nguyên liệu mà không làm ảnh hưởng tới việc kinh doanh của các chi nhánh khác. |
| **4. Quầy Pha Chế KDS Thời Gian Thực** | Đẩy đơn hàng mới tức thì qua WebSocket STOMP kèm âm thanh chuông báo tới màn hình Barista của chi nhánh. Xếp hàng pha chế theo cơ chế FIFO (First-In, First-Out), cảnh báo đổi màu theo thời gian chờ. Barista đổi trạng thái 1-chạm (*Tiếp nhận -> Đang pha -> Pha xong*). |
| **5. Cập Nhật Tiến Trình Realtime** | Khi Barista hoàn thành pha chế, WebSocket tự động đẩy dữ liệu cập nhật trạng thái đơn hàng trên thanh tiến trình (Tracking Stepper) của khách hàng mà không cần tải lại trang. |
| **6. Hội Viên & Điểm Thưởng (Loyalty)** | Tích lũy điểm thưởng: **10.000 VNĐ = 1 Coffee Bean (hoặc 10% giá trị đơn)**. Tự động xếp 4 hạng: **Đồng (Bronze) -> Bạc (Silver) -> Vàng (Gold - Giảm 10%) -> Kim Cương (Diamond - Giảm 15%)**. Ví voucher cá nhân, đổi điểm lấy mã giảm giá hoặc quà tặng sinh nhật. |
| **7. Khuyến Mãi Đa Tầng (Promotion Engine)** | Mã giảm giá Coupon, khung giờ vàng Happy Hour, mua 1 tặng 1 (BOGO), combo tiết kiệm (Trà + Bánh). Cơ chế kiểm tra điều kiện áp dụng và giới hạn lượt dùng chống lạm dụng mã. |
| **8. Thanh Toán Đa Kênh & Hoàn Tiền** | Tiền mặt khi nhận hàng (COD), VNPay, MoMo, ZaloPay. **VietQR động:** Tạo mã QR chuyển khoản chứa mã đơn và số tiền chính xác, tự động đối soát giao dịch. Tự động hoàn tiền/hoàn điểm khi hủy đơn do sự cố. |
| **9. Đặt Bàn Trực Tuyến (Table Reservation)** | Chọn 3 chi nhánh Flagship, ngày giờ, số lượng khách và khu vực bàn (*Quầy Barista trải nghiệm, Sofa VIP Lounge, Sân Vườn Xanh, Bàn Đôi Lãng Mạn*). |
| **10. Báo Cáo Kinh Doanh & Phân Quyền** | Báo cáo doanh thu theo ngày/tháng/năm, so sánh doanh thu giữa 3 chi nhánh, thống kê Top 10 đồ uống bán chạy nhất qua biểu đồ Chart.js. Phân quyền chặt chẽ 4 vai trò (`ROLE_ADMIN`, `ROLE_STORE_MANAGER`, `ROLE_BARISTA`, `ROLE_CUSTOMER`) và Audit Log ghi vết thao tác AOP + chứng minh toàn vẹn Merkle Tree. |
| **11. Quản Lý Đánh Giá & CX Khách Hàng (`/admin/reviews`)** | Theo dõi điểm hài lòng trung bình (4.9/5.0 ⭐), tỷ lệ phản hồi 100%, duyệt phản hồi và gửi phản hồi CSKH trực tiếp từ Ban quản trị. |
| **12. Chuỗi Cung Ứng & PO Nhập Kho (`/admin/suppliers`)** | Quản lý đối tác nông trại chiến lược (*Cầu Đất Farm, Mộc Châu Tea, Dalat Milk, Elle & Vire*), theo dõi vòng đời Đơn đặt hàng nhập kho (PO) từ tạo đơn, vận chuyển đến kiểm đếm nhập kho. |
| **13. Chuẩn Hóa Công Thức SOP (`/admin/recipes`)** | Bộ tiêu chuẩn định lượng pha chế: tỷ lệ chiết xuất (1:2 Espresso / 1:10 Cold Brew), nhiệt độ nước (92°C - 94°C), thời gian ủ lạnh (18 - 24 tiếng) bảo đảm chất lượng đồ uống đồng nhất toàn chuỗi. |
| **14. Xử Lý Khiếu Nại & Hoàn Tiền (`/admin/refunds`)** | Theo dõi đối soát đơn lỗi/đổ vỡ, xử lý bồi hoàn 100% vào Ví Điểm Thưởng UTEClub cho thành viên trong vòng 15 phút. |

---

## ⚡ 107 Động Cơ Thuật Toán Doanh Nghiệp (Waves 1–52)

Hệ thống UTECoffe tích hợp **123 Service interfaces** (**16 Core Business/Infra Services** + **107 Động Cơ Thuật Toán Chuyên Sâu** về Vận trù học OR, Học máy ML, Đồ thị, Xử lý tín hiệu DSP, NLP, Chuỗi cung ứng & An toàn giao dịch) phục vụ qua 105 endpoint trình diễn (`/api/v1/algorithms/**`) và các API chuyên ngành (`/api/products/**`, `/api/kds/**`, `/api/inventory/**`, `/api/stores/**`, `/api/reservations/**`, `/api/reviews/**`, `/api/orders/**`, `/admin/api/**`):

```mermaid
flowchart LR
    A["Storefront, Search & Cá Nhân Hóa<br/>(Cosine Palate, BM25F/Damerau-Levenshtein,<br/>SVD, NMF, Jacobi Eigen, Ward Dendrogram, VCG Shelf, Welch A/B)"] --> Core["UTECOFFE 107 ALGORITHM ENGINES"]
    B["KDS Quầy Pha Chế & Điều Phối<br/>(Erlang-C, Pollaczek-Khinchine M/G/1, KDS SOP LCS,<br/>Branch & Bound, Huffman Codec, A* Grid, DTW Traffic)"] --> Core
    C["Kho BOM, Rang Xay & Chuỗi Cung Ứng<br/>(EOQ/ROP, Dinic Cold-Chain Flow, Sinkhorn OT, Floyd-Warshall,<br/>Particle Swarm Roast, Nelder-Mead, Simulated Annealing, Clark-Scarf)"] --> Core
    D["Định Giá, Doanh Thu & Hội Viên<br/>(0/1 Knapsack, Ridge Cholesky Regression, GP Kriging, KDE,<br/>IRLS No-Show, EMSR-b, Markowitz, BOCPD, Markov CLV, HMM)"] --> Core
    E["An Ninh, Gian Lận & Độ Tin Cậy<br/>(SHA-256 Idempotency + Token Bucket, Isolation Forest,<br/>Merkle Audit Proofs, CUSUM/EWMA, Fraud Graph)"] --> Core
```

### Một số nhóm thuật toán tiêu biểu đã hiện thực & kiểm thử (251/251 JUnit 5 PASS):
1. **Tìm Kiếm & Khẩu Vị Storefront:** `TasteProfileService` (Cosine Similarity 5D), `FuzzySearchService` (Damerau-Levenshtein + BM25F + N-Gram Jaccard & Telex), `AgglomerativeFlavorClusterService` (Ward Minimum-Variance Flavor Dendrogram), `VcgShelfPlacementService` (Vickrey-Clarke-Groves Multi-Slot Externality Shelf Auction), `SvdLatentFactorRecommenderService` (Biased SVD), `NmfRoastFlavorTopicService` (Lee-Seung NMF Flavor Topic Factorization), `JacobiMenuCorrelationService` (Cyclic Jacobi Eigenvalues), `WelchExperimentTestService` (Welch Unequal-Variance t-Test & Hedges' g A/B Menu Experiment), `MenuCannibalizationOdeService` (RK4 Lotka-Volterra Cannibalization/Halo ODE), `GradientBoostedUpsellService` (GBDT Decision Stumps), `MarketBasketAnalysisService` (Apriori Lift), `ContextualLinUcbPairingService`, `PageRankMenuInfluenceService`, `SpectralMenuEmbeddingService`, `PrincipalComponentMenuPcaService`, `BeverageThermodynamicsService`, `CaffeinePharmacokineticsService`.
2. **Điều Phối KDS, Nhân Lực & Vận Chuyển:** `KdsDispatchService` (Weighted Fair Queuing + Aging), `HuffmanTicketCodecService` (Optimal Prefix-Free Huffman Modifier Compression & Shannon Entropy), `BranchAndBoundDispatchService` (Exact Lower-Bounded Branch & Bound Dispatch), `KdsSequenceAlignmentService` (Needleman-Wunsch & LCS SOP Audit), `PollaczekKhinchineQueueService` (M/G/1 Prep-Variance Queue Analyzer), `BaristaLearningCurveService` (Levenberg-Marquardt Non-Linear Onboarding Curve), `AStarDeliveryGridService` (Admissible A* Grid Obstacle Pathfinding), `DynamicTimeWarpingTrafficService` (DTW Elastic Intraday Curve Alignment), `Exp3AdversarialStoreRouterService` (Exp3 Adversarial Bandit Hub Router), `JohnsonFlowShopKdsService` (2-stage Flow-Shop makespan), `HungarianDispatchService` ($O(N^3)$ Assignment), `StableMatchingDispatchService` (Gale-Shapley), `Tsp2OptDeliveryService` (2-Opt Crossing Elimination), `ClarkeWrightFleetService` (Savings VRP), `ErlangStaffingQueueService`, `EdmondsKarpBarFlowService`, `TopologicalPrepDagService` (Kahn + CPM), `EspressoEquipmentMdpService`, `WeightedShiftSetCoverService`, `WsptQueueAdmissionPacingService`.
3. **Tồn Kho BOM, Rang Xay & Chuỗi Cung Ứng:** `InventoryOptimizationService` (EOQ + Safety Stock + ROP), `DinicColdChainFlowService` (Dinic $O(V^2 E)$ Blocking-Flow Cold-Chain Max-Flow), `ParticleSwarmRoastService` (Inertia-Weighted PSO Roaster Drum & Airflow Optimizer), `NelderMeadBrewService` (Nelder-Mead Derivative-Free Pour-Over Recipe Simplex Optimizer), `SimulatedAnnealingRoastService` (Metropolis-Hastings Espresso Extraction Optimizer), `SupplyBomTarjanService` (Tarjan SCC Supply Cycle Auditor), `SinkhornOptimalTransportService` (Sinkhorn-Knopp Entropic Optimal Transport), `FloydWarshallStoreNetworkService` (All-Pairs Shortest Transit & Graph Center), `LagrangianInventoryBalancerService` (Lagrangian Dual Subgradient Relaxation), `PredictiveSupplyChainService` (Wagner-Whitin DP), `MultiEchelonSafetyStockService` (Clark-Scarf GSM), `MultiStoreTransshipmentService` (VAM), `BellmanFordTransferRelayService`, `MinimumSpanningStoreNetworkService`, `CoffeeBlendOptimizationService` (Simplex/FISTA), `ChebyshevBlendCenterService`, `ColdChainBinPackingService` (BFD), `BoundedProcurementKnapsackService`, `RoastCurvePidControlService`, `AcousticRoastSpectralService` (FFT First Crack).
4. **Định Giá, Khuyến Mãi, Bàn & Hội Viên:** `CouponOptimizationService` (0/1 Knapsack DP), `RidgeDemandRegressionService` ($L_2$ Tikhonov Ridge Cholesky Demand Elasticity Regression), `GaussianProcessSeatingService` (Gaussian Process 1D RBF Kriging Patio Occupancy & 95% CI Forecast), `KernelDensityTicketService` (Gaussian KDE Silverman Bandwidth), `LogisticNoShowCalibratorService` (Newton-Raphson IRLS L2 Logistic Regression), `BayesianChangepointDemandService` (BOCPD Student-t Run-Length Surge Detector), `SeatingBidPriceRevenueService` (EMSR-b DP), `ReservationYieldService` (Interval Graph), `BayesianPriceElasticityService` & `DynamicPricingService`, `QuadraticMarkowitzMenuService`, `ShapleyBundleAttributionService`, `VickreyComboAuctionService`, `CustomerLifetimeValueService` (Markov CLV), `HmmCustomerStateService` (3-state Viterbi), `KaplanMeierChurnSurvivalService`, `SeasonalHoltWintersDaypartService`, `ConformalRevenueForecastService`, `ThompsonSamplingPromoService`, `WilcoxonAbCampaignTestService`.
5. **An Ninh Giao Dịch & Giám Sát Vận Hành:** `IdempotencyService` (SHA-256 lock + pruning), `IsolationForestFraudService` (Unsupervised Random Subspace iTree Outlier Detector), `RateLimitAspect` (Token Bucket nanoTime), `MerkleLedgerIntegrityService` (SHA-256 Merkle proofs), `GraphFraudRingDetectionService` (Personalized PageRank), `CusumShrinkageMonitorService`, `ExponentialMovingEwmaBaristaService`, `OperationalAnomalyDetectionService` (CUSUM/MAD/SPRT), `NaiveBayesReviewSentimentService`, `MonteCarloSimulationService` (Rush VaR/CVaR).

---

## 🎨 Hệ Thống Thiết Kế Kỹ Nghệ & Đa Ngôn Ngữ (Design Craft & Internationalization)

### 1. Chuẩn Mực Thiết Kế Kỹ Nghệ Thủ Công (Artisanal Craft Design System)
- **Triết lý:** *Quiet Luxury & Artisanal Roastery* — loại bỏ hiệu ứng hào nhoáng của AI (*AI Slop: glow neon, viền vàng dạ quang, font chữ hoa gắt gỏng, nút bấm viên thuốc 9999px*) để trở về với vẻ đẹp mộc mạc, tĩnh lặng của xưởng rang cà phê châu Âu.
- **Hệ màu sắc:**
  - Nền tối: Espresso than chì ấm (`#12100e` & `#171412`), không dùng đen kịt chói mắt.
  - Ánh kim: Đồng thau phay xước (*Brushed Brass* `#d4b47e`), không dùng vàng chanh rực rỡ.
  - Đường viền: Hairline siêu mảnh 1px với độ mờ tinh tế 8% – 18%.
- **Chế độ A/B Live Switcher:** Nút gạt nổi thông minh ở góc trái màn hình cho phép người dùng chuyển đổi tức thì giữa chế độ *Cổ Điển (Classic Gold)* và *Tinh Gọn (Artisanal Craft)*.

### 2. Động Cơ Đa Ngôn Ngữ & Tự Động Quy Đổi Ngoại Tệ (Bilingual & Currency Engine)
- **Chuyển ngữ toàn diện:** Hỗ trợ song ngữ Tiếng Việt (VN) và English (EN) trên toàn bộ danh mục 36+ thức uống, mô tả nguyên liệu nông hộ, câu chuyện thương hiệu và nhãn KDS.
- **Chuyển ngữ thông minh có fallback:** Tự động loại bỏ dấu tiếng Việt chuẩn xác (*Diacritic Stripping*) cho các dòng sản phẩm đặc trưng nếu chưa kịp định nghĩa từ điển.
- **Tự động quy đổi ngoại tệ:**
  - Khi chọn **Tiếng Việt:** Hiển thị tiền tệ bản địa chuẩn xác (`#,##0 ₫` hoặc `VNĐ`).
  - Khi chọn **English:** Tự động quy đổi theo tỷ giá quốc tế hiển thị `$X.XX USD`, tạo trải nghiệm mua sắm quốc tế hoàn hảo.

---

---

## 🔄 Luồng Vận Hành Đơn Hàng (Order State Machine)

```mermaid
stateDiagram-v2
    [*] --> CHỜ_XÁC_NHẬN : Khách tạo đơn (COD)
    [*] --> ĐÃ_XÁC_NHẬN : Thanh toán Online thành công (VietQR / VNPay / MoMo)
    
    CHỜ_XÁC_NHẬN --> ĐÃ_XÁC_NHẬN : Thu ngân/Hệ thống duyệt đơn
    CHỜ_XÁC_NHẬN --> ĐÃ_HỦY : Khách hủy / Quá hạn thanh toán
    
    ĐÃ_XÁC_NHẬN --> ĐANG_PHA_CHẾ : WebSocket bắn đơn tới Barista KDS
    
    state ĐANG_PHA_CHẾ {
        [*] --> TIẾP_NHẬN
        TIẾP_NHẬN --> PHA_CHẾ
        PHA_CHẾ --> ĐÃ_XONG
    }
    
    ĐANG_PHA_CHẾ --> SẴN_SÀNG_LẤY : Đơn Takeaway (Cấp mã QR nhận)
    ĐANG_PHA_CHẾ --> ĐANG_GIAO_HÀNG : Đơn Delivery (Bàn giao Shipper)
    
    SẴN_SÀNG_LẤY --> HOÀN_TẤT : Khách nhận đồ uống tại quầy
    ĐANG_GIAO_HÀNG --> HOÀN_TẤT : Khách nhận hàng thành công
    
    ĐANG_GIAO_HÀNG --> GIAO_THẤT_BẠI : Không liên lạc được khách (sau 3 lần)
    GIAO_THẤT_BẠI --> ĐÃ_HỦY : Chuyển hoàn về cửa hàng
    
    ĐÃ_XÁC_NHẬN --> ĐÃ_HOÀN_TIỀN : Cửa hàng hết nguyên liệu (Tự động hoàn tiền/điểm)
    HOÀN_TẤT --> [*]
    ĐÃ_HỦY --> [*]
    ĐÃ_HOÀN_TIỀN --> [*]
```

---

## 🏛 Cơ Sở Dữ Liệu (33 Bảng Chuẩn 3NF — 33 JPA Entities)

<details>
<summary><strong>👉 Nhấn để xem chi tiết 7 phân hệ và 33 bảng cơ sở dữ liệu thực tế</strong></summary>

```
[1. Người Dùng & Phân Quyền (4 bảng)]
  ├── users (Tài khoản, họ tên, email, số điện thoại, mật khẩu mã hóa BCrypt, khóa ngoại role_id)
  ├── roles (Danh mục 4 vai trò: ROLE_ADMIN, ROLE_STORE_MANAGER, ROLE_BARISTA, ROLE_CUSTOMER)
  ├── user_addresses (Sổ địa chỉ nhận hàng, kinh độ/vĩ độ giao hàng)
  └── user_device_tokens (Token thiết bị nhận thông báo Web Push / FCM)

[2. Chuỗi Cửa Hàng & Quản Trị Kho (5 bảng)]
  ├── stores (Thông tin chi nhánh: tên, địa chỉ, hotline, giờ mở/đóng cửa, tọa độ Lat/Long)
  ├── store_tables (Danh sách bàn tại quán, sức chứa, trạng thái chiếm chỗ)
  ├── ingredients (Danh mục nguyên liệu thô: hạt cà phê Arabica/Robusta, trà khô, sữa, siro, đào ngâm)
  ├── store_inventories (Số lượng tồn kho và safetyStock của từng nguyên liệu tại từng chi nhánh)
  └── inventory_logs (Nhật ký xuất nhập kho, cân đối hao hụt nguyên liệu định kỳ)

[3. Danh Mục Sản Phẩm & Định Lượng BOM (6 bảng)]
  ├── categories (Danh mục: Cà phê đặc sản, Trà thượng hạng, Bánh ngọt thủ công)
  ├── products (Sản phẩm đồ uống, mô tả, ảnh đại diện Cloudinary, vector khẩu vị 5D, trạng thái)
  ├── product_sizes (Các size S, M, L và chênh lệch giá tương ứng)
  ├── toppings (Danh mục các loại topping gọi thêm và đơn giá)
  ├── product_toppings (Quy định loại topping được phép gọi kèm cho từng sản phẩm)
  └── recipes (Công thức định lượng BOM nguyên liệu tiêu hao cho từng đồ uống)

[4. Giỏ Hàng, Đơn Hàng & Đặt Bàn (6 bảng)]
  ├── cart_items (Giỏ hàng lưu trữ cấu hình món, size, % đường, % đá, ghi chú)
  ├── orders (Mã đơn hàng, chi nhánh phục vụ, loại đơn DELIVERY/PICKUP/DINE_IN, trạng thái, tổng tiền)
  ├── order_items (Chi tiết từng món: size, % đường, % đá, ghi chú pha chế của khách)
  ├── order_item_toppings (Danh sách topping đi kèm từng ly)
  ├── order_tracking (Lịch sử mốc thời gian chuyển trạng thái đơn hàng phục vụ Stepper realtime)
  └── table_reservations (Phiếu đặt bàn trước: chi nhánh, ngày giờ đến, số khách, ghi chú)

[5. Khuyến Mãi & Chương Trình Hội Viên (4 bảng)]
  ├── loyalty_cards (Thẻ tích điểm hội viên, hạng thành viên, số dư điểm Bean, tổng chi tiêu tích lũy)
  ├── loyalty_transactions (Lịch sử cộng điểm từ đơn hàng hoặc trừ điểm khi đổi voucher)
  ├── coupons (Mã giảm giá, chương trình khuyến mãi, Happy Hour, điều kiện đơn tối thiểu)
  └── user_coupons (Ví voucher riêng của từng khách hàng)

[6. Thanh Toán & Giám Sát Hệ Thống (5 bảng)]
  ├── payments (Giao dịch thanh toán: mã tham chiếu cổng, phương thức COD/VNPAY/MOMO/VIETQR)
  ├── refunds (Lịch sử hoàn tiền khi hủy đơn hàng, lý do hoàn tiền)
  ├── reviews (Đánh giá chất lượng 1-5 sao, nhận xét, phản hồi CSKH)
  ├── audit_logs (Nhật ký kiểm toán AOP & chữ ký toàn vẹn thao tác)
  └── idempotency_keys (Bảo toàn tính bất biến: idempotency_key, request_hash, response cache)

[7. Chuỗi Cung Ứng & Nhập Kho PO (3 bảng)]
  ├── suppliers (Nhà cung cấp nông trại: Cầu Đất Farm, Mộc Châu Tea, Dalat Milk, Elle & Vire)
  ├── purchase_orders (Đơn đặt hàng nhập kho PO: mã PO, tổng chi phí, trạng thái PENDING/SHIPPED/RECEIVED)
  └── purchase_order_items (Chi tiết từng loại nguyên liệu và số lượng đặt trong PO)
```
</details>

---

## 📁 Cấu Trúc Dự Án & Hồ Sơ Báo Cáo

### Cấu trúc Monorepo chuẩn doanh nghiệp
```text
├── .github/                  # GitHub Actions CI (mvn test + package WAR) & PR/Issue templates
├── apps/
│   ├── backend/              # Spring Boot 3.3.5 / Java 21 / JSP + SiteMesh 3.2.1 (Maven)
│   └── frontend/             # Next.js 14 Edge Proxy & Static CDN (Vercel)
├── docs/                     # Tài liệu dự án thống nhất (docs/README.md)
│   ├── reports/              # 13 báo cáo Word (.docx)
│   ├── specs/                # 12 tài liệu đặc tả Markdown nguồn
│   ├── brand/                # Hệ thống nhận diện thương hiệu & logo SVG/PNG
│   └── deployment/           # Hướng dẫn cấu hình domain & deploy Cloud 24/7
├── infra/                    # Cấu hình Nginx, Fly.io, Railway (render.yaml & Dockerfile tại root)
└── scripts/                  # Tiện ích dev/, qa/ và windows/
```

### Hồ Sơ Báo Cáo Đồ Án (Thư Mục `docs/reports/`)

Hệ thống tài liệu đồ án được biên soạn đầy đủ, khoa học bằng định dạng Microsoft Word (`.docx`) trong `docs/reports/` và đồng bộ 1-1 với bản Markdown nguồn (`docs/specs/`):

| Tệp Báo Cáo | Tên Tài Liệu & Nội Dung Trọng Tâm |
| :---: | :--- |
| **00** | [00-bao-cao-tong-hop-toan-bo-do-an-utecoffe.docx](docs/reports/00-bao-cao-tong-hop-toan-bo-do-an-utecoffe.docx)<br><em>Báo cáo tổng hợp toàn bộ đề tài, tích hợp logo chính thức và đồng bộ trạng thái triển khai thực tế.</em> |
| **01** | [01-khao-sat-thuc-te-cac-chuoi-fnb.docx](docs/reports/01-khao-sat-thuc-te-cac-chuoi-fnb.docx)<br><em>Khảo sát thực trạng quy trình vận hành của các chuỗi F&B lớn (Highlands, Phúc Long, The Coffee House, % Arabica).</em> |
| **02** | [02-phan-tich-nghiep-vu-va-65-quy-tac-br.docx](docs/reports/02-phan-tich-nghiep-vu-va-65-quy-tac-br.docx)<br><em>Từ điển nghiệp vụ, phạm vi P0/P1/P2 và đặc tả 65 quy tắc kinh doanh bắt buộc (BR-01 đến BR-65).</em> |
| **03** | [03-thiet-ke-kien-truc-csdl-va-api.docx](docs/reports/03-thiet-ke-kien-truc-csdl-va-api.docx)<br><em>Thiết kế cơ sở dữ liệu chuẩn 3NF (32 bảng thiết kế nền -> 33 JPA Entities thực tế), cấu hình Spring Data JPA và 207 REST API.</em> |
| **04** | [04-ke-hoach-wbs-33-goi-va-tien-do-24-tuan.docx](docs/reports/04-ke-hoach-wbs-33-goi-va-tien-do-24-tuan.docx)<br><em>Cấu trúc phân rã công việc (33 gói WBS), phân bổ Sprint và biểu đồ tiến độ triển khai chi tiết 24 tuần.</em> |
| **05** | [05-ke-hoach-kiem-thu-chat-luong-191-tc.docx](docs/reports/05-ke-hoach-kiem-thu-chat-luong-191-tc.docx)<br><em>Kế hoạch kiểm thử nghiệm thu toàn diện với 191 Test Cases nghiệp vụ & 251 JUnit 5 automated tests PASS.</em> |
| **06** | [06-nhat-ky-ra-soat-va-quan-ly-quyet-dinh.docx](docs/reports/06-nhat-ky-ra-soat-va-quan-ly-quyet-dinh.docx)<br><em>Nhật ký kiểm soát thay đổi, quản trị rủi ro và các quyết định kiến trúc công nghệ (ADR).</em> |
| **07** | [07-doi-chieu-12-tieu-chi-de-bai-va-cong-nghe.docx](docs/reports/07-doi-chieu-12-tieu-chi-de-bai-va-cong-nghe.docx)<br><em>Ma trận đối chiếu đáp ứng 12 tiêu chí công nghệ đề bài yêu cầu (Spring Boot 3.3.5, JSP, SiteMesh 3.2.1, JPA, JWT, WebSocket...).</em> |
| **08** | [08-dac-ta-chi-tiet-41-luong-nghiep-vu-uc.docx](docs/reports/08-dac-ta-chi-tiet-41-luong-nghiep-vu-uc.docx)<br><em>Đặc tả chi tiết 41 luồng ca sử dụng (Use Cases UC-01 đến UC-41) gồm luồng chính, luồng phụ và xử lý ngoại lệ.</em> |
| **09** | [09-hop-dong-du-lieu-lenh-va-van-hanh-he-thong.docx](docs/reports/09-hop-dong-du-lieu-lenh-va-van-hanh-he-thong.docx)<br><em>Đặc tả cấu trúc sự kiện Payload, WebSocket STOMP Topics, cấu trúc Token JWT và cam kết chất lượng dịch vụ (SLA).</em> |
| **10** | [10-ma-tran-truy-vet-158-chuc-nang-f.docx](docs/reports/10-ma-tran-truy-vet-158-chuc-nang-f.docx)<br><em>Ma trận truy vết 158 yêu cầu chức năng (F-001 đến F-158) nối kết hai chiều giữa BR, Use Case và Test Case.</em> |
| **11** | [11-quy-chuan-logo-va-nhan-dien-thuong-hieu.docx](docs/reports/11-quy-chuan-logo-va-nhan-dien-thuong-hieu.docx)<br><em>Bản thuyết minh ý nghĩa biểu tượng The Golden Drop, tâm lý màu sắc, quy tắc Typography và khoảng cách an toàn.</em> |
| **12** | [12-bao-cao-giai-phap-nghiep-vu-fnb-thuc-te.docx](docs/reports/12-bao-cao-giai-phap-nghiep-vu-fnb-thuc-te.docx)<br><em>Báo cáo chuyên sâu giải quyết 6 nhóm kịch bản biên thực tế (POS Offline, KDS Barista, tồn kho đa chi nhánh, ca làm việc).</em> |

---

## 🎨 Bộ Nhận Diện Thương Hiệu (Brand Identity System)

Hệ thống biểu tượng **UTECOFFE** được thiết kế theo phong cách tối giản hiện đại (*Contemporary Minimalist*), nền trong suốt (*Transparent Background*) và tương thích với cả giao diện tối (*Dark Theme*) lẫn giao diện sáng (*Light Theme*):

<p align="center">
  <img src="docs/brand/logo-horizontal-dark.svg" alt="Logo Nền Tối" width="48%"/>
  &nbsp;
  <img src="docs/brand/logo-horizontal-light.svg" alt="Logo Nền Sáng" width="48%"/>
</p>

### Ý Nghĩa Biểu Tượng (The Golden Drop & Camellia Leaf):
- **Giọt tinh hoa chiết xuất (The Essence Drop):** Tượng trưng cho sự chắt lọc tinh túy qua bàn tay nghệ nhân pha chế (Barista Craft) từ nông trại đến tách đồ uống.
- **Búp trà non Camellia Sinensis (Mạn trái - Vàng Champagne `#C5A463`):** Đại diện cho hương vị thanh thuần, nguồn nguyên liệu tự nhiên của những đồi chè Tây Nguyên/Bảo Lộc.
- **Hạt cà phê Arabica rang mộc (Mạn phải - Đen khói Obsidian `#181615`):** Biểu trưng cho sự đậm đà, chiều sâu, tính kiên định và phong cách thưởng thức cà phê nguyên bản.
- **Điểm giao thoa tâm điểm (Diamond Core):** Điểm nhấn hình thoi biểu trưng cho "Tỷ lệ vàng" trong công thức chiết xuất, đồng thời ẩn dụ ngòi bút tri thức kỹ thuật từ mái trường UTE.
- **Dáng chữ "U" âm bản:** Khéo léo tạo hình chữ U đại diện cho thương hiệu UTECoffe.

---

## ✅ Kiểm Thử & CI/CD

- **Kiểm thử tự động:** `61` test suites JUnit 5 với **`251` test cases** (`Tests run: 251, Failures: 0, Errors: 0, Skipped: 0`).
- **CI Pipeline (`.github/workflows/ci.yml`):** Tự động chạy `mvn test` và đóng gói `apps/backend/target/*.war` trên JDK 21 Temurin cho mọi `push` và `pull_request`.

---

## 🚀 Hướng Dẫn Cài Đặt & Chạy Thử (Getting Started)

### 1. Yêu Cầu Môi Trường (Prerequisites)
- **Java Development Kit (JDK):** Version 21 LTS (Eclipse Temurin / Oracle OpenJDK).
- **Cơ sở dữ liệu:** PostgreSQL 16 (hoặc chế độ Zero-Config H2 In-Memory `MODE=PostgreSQL` khi chạy local).
- **Build Tool:** Apache Maven 3.8+ (hoặc sử dụng Maven Wrapper `mvnw` / `mvnw.cmd` trong `apps/backend/`).
- **Trình duyệt khuyến nghị:** Google Chrome, Microsoft Edge, Mozilla Firefox phiên bản mới nhất.

### 2. Clone Mã Nguồn
```bash
git clone https://github.com/JiaysTM17/UTECoffe.git
cd UTECoffe/apps/backend
```

### 3. Cấu Hình Biến Môi Trường (`apps/backend/src/main/resources/application.properties`)
Hệ thống tự động ưu tiên đọc biến môi trường (`DB_URL`, `DATABASE_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `CLOUDINARY_*`, `MAIL_*`) với cấu hình mặc định tại `apps/backend/src/main/resources/application.properties`:
```properties
# Server Configuration
server.port=${PORT:8080}
server.servlet.context-path=/
spring.profiles.active=${SPRING_PROFILES_ACTIVE:local}

# Database Configuration (PostgreSQL Production / H2 Local Profile)
spring.datasource.url=${DB_URL:${DATABASE_URL:jdbc:postgresql://localhost:5432/utecoffe_db}}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:postgres}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# Cloudinary Storage Configuration
cloudinary.cloud-name=${CLOUDINARY_CLOUD_NAME:utecoffe}
cloudinary.api-key=${CLOUDINARY_API_KEY:your_api_key}
cloudinary.api-secret=${CLOUDINARY_API_SECRET:your_api_secret}

# JWT Configuration (for REST API)
jwt.secret=${JWT_SECRET:UtecoffeSecretKeyForJwtAuthenticationTokenGeneration2026SecureKey}
jwt.expiration=${JWT_EXPIRATION_MS:86400000}
```

### 4. Khởi Chạy Ứng Dụng

#### Cách 1: Chạy Thử Nhanh Không Cần Cài Đặt CSDL (Chế độ Local H2 In-Memory)
Dự án tích hợp sẵn cấu hình Zero-Config (`application-local.properties`) kèm `DatabaseSeeder` tự động nạp 36+ sản phẩm và tài khoản mẫu:
```powershell
# Khởi chạy nhanh bằng script chuẩn hóa (Windows)
.\scripts\dev\run-backend.ps1

# Hoặc chạy trực tiếp qua Maven Wrapper
cd apps/backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local

# Hoặc đóng gói WAR rồi chạy độc lập
.\mvnw.cmd package -DskipTests
java -jar target/utecoffe-platform-1.0.0-SNAPSHOT.war --spring.profiles.active=local
```

#### Cách 2: Chạy Với Cơ Sở Dữ Liệu PostgreSQL Đầy Đủ
```bash
cd apps/backend
# Trên Linux/macOS
./mvnw clean spring-boot:run -Dspring-boot.run.profiles=prod

# Trên Windows PowerShell / Command Prompt
.\mvnw.cmd clean spring-boot:run -Dspring-boot.run.profiles=prod
```

Sau khi ứng dụng khởi chạy thành công, truy cập các cổng chức năng:
- **Cổng Khách Hàng (Artisanal Web Store):** `http://localhost:8080/`
- **Thực Đơn Đặc Sản (Menu & Cupping Notes):** `http://localhost:8080/menu`
- **Màn Hình Quầy Pha Chế Barista KDS:** `http://localhost:8080/barista/kds` (hoặc `/barista/orders`)
- **Trang Quản Trị Hệ Thống (Executive Admin Dashboard):** `http://localhost:8080/admin/dashboard`
- **Quản Lý Tồn Kho & Công Thức Định Lượng BOM:** `http://localhost:8080/admin/inventory`
- **Tài Liệu REST API Tương Tác (Swagger UI / OpenAPI 3.0):** `http://localhost:8080/swagger-ui.html`
- **Hệ Thống Giám Sát & Sức Khỏe Ứng Dụng (Spring Boot Actuator):** `http://localhost:8080/actuator/health`
- **Xuất Báo Cáo Doanh Thu & Đơn Hàng Định Dạng Excel (.xlsx):** `http://localhost:8080/admin/orders/export`
- **H2 Web Console (Chế độ Local):** `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:utecoffe_db`, user: `sa`, password: rỗng)

### 5. Tài Khoản Thử Nghiệm Hệ Thống (Seed Accounts)
Hệ thống cấp sẵn các tài khoản mẫu trong `DatabaseSeeder` với mật khẩu mặc định `Admin@2026` để kiểm thử đầy đủ 4 vai trò phân quyền Spring Security:

| Vai Trò | Email Đăng Nhập | Mật Khẩu | Quyền Hạn & Phạm Vi |
| :--- | :--- | :--- | :--- |
| **Quản Trị Viên (`ROLE_ADMIN`)** | `admin@utecoffe.vn` | `Admin@2026` | Quản trị toàn chuỗi, xem doanh thu, kho BOM, nhân sự, audit |
| **Quản Lý Chi Nhánh (`ROLE_STORE_MANAGER`)** | `manager.thuduc@utecoffe.vn` | `Admin@2026` | Quản lý vận hành chi nhánh, tồn kho, đặt bàn, phản hồi |
| **Pha Chế Trưởng (`ROLE_BARISTA`)** | `barista.thuduc@utecoffe.vn` | `Admin@2026` | Vận hành quầy KDS, nhận đơn, chuyển trạng thái chế biến |
| **Khách Hàng (`ROLE_CUSTOMER`)** | `phuong.bronze@utecoffe.vn` / `bao.silver@utecoffe.vn` / `vy.diamond@utecoffe.vn` / `khachhang@gmail.com` | `Admin@2026` | Đặt hàng, tích điểm UTEClub (Đồng/Bạc/Kim Cương), đặt bàn |

---

## 👥 Tác Giả & Bản Quyền

- **Sinh viên thực hiện:** Trương Gia Kiệt ([@JiaysTM17](https://github.com/JiaysTM17))
- **Email:** `truonggiakiet110806@gmail.com`
- **Đơn vị:** Khoa Công nghệ Thông tin - Trường Đại học Sư phạm Kỹ thuật TP.HCM (HCMUTE)
- **Giấy phép:** Phục vụ mục đích học tập, nghiên cứu khoa học và phát triển phần mềm đồ án.

---

<p align="center">
  <em>Đồ án phát triển phần mềm phục vụ học phần Lập trình Web & Thương mại điện tử • Năm học 2026</em>
</p>

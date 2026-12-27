<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>${product.name} - UTECoffe Specialty Roastery</title>
</head>
<body class="bg-obsidian">
    <div class="container py-4 py-lg-5" style="max-width: 1400px;">
        <!-- Breadcrumb Navigation -->
        <nav aria-label="breadcrumb" class="mb-4">
            <ol class="breadcrumb small font-accent text-uppercase" style="letter-spacing: 0.08em;">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/" class="text-secondary text-decoration-none hover-gold" data-i18n="nav.home">Trang Chủ</a></li>
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/menu" class="text-secondary text-decoration-none hover-gold" data-i18n="nav.menu">Thực Đơn</a></li>
                <li class="breadcrumb-item active text-gold fw-bold product-title-text" aria-current="page" data-slug="${product.slug}">${product.name}</li>
            </ol>
        </nav>

        <div class="row g-4 g-lg-5 mb-5 align-items-start">
            <!-- Left: Product Image & Flavor Profile -->
            <div class="col-lg-5">
                <div class="position-sticky" style="top: 100px;">
                    <div class="card card-luxury overflow-hidden mb-4 p-2">
                        <div class="product-image-container rounded-4 overflow-hidden position-relative" style="aspect-ratio: 1/1;">
                        <c:choose>
                            <c:when test="${empty product.imageUrl}">
                                <c:set var="curProdImg" value="https://images.unsplash.com/photo-1517701550927-30cf4ba1dba5?q=80&w=800"/>
                            </c:when>
                            <c:when test="${product.imageUrl.startsWith('http')}">
                                <c:set var="curProdImg" value="${product.imageUrl}"/>
                            </c:when>
                            <c:otherwise>
                                <c:set var="curProdImg" value="${pageContext.request.contextPath}${product.imageUrl}"/>
                            </c:otherwise>
                        </c:choose>
                        <img src="${curProdImg}" 
                             alt="${product.name}" 
                             class="img-fluid w-100 h-100 object-fit-cover">
                            <span class="badge-luxury-tag position-absolute top-3 start-3">
                                <i class="fa-solid fa-award text-gold me-1"></i> ${product.category.name}
                            </span>
                        </div>
                    </div>

                    <!-- Terroir & Taste Radar Card -->
                    <div class="card-luxury p-4">
                        <h6 class="font-accent text-gold fw-bold text-uppercase small mb-3 border-bottom border-gold pb-2" style="letter-spacing: 0.12em;" data-i18n="detail.terroir_title">
                            <i class="fa-solid fa-compass-drafting me-2"></i>Hồ Sơ Hương Vị &amp; Xuất Xứ (Terroir)
                        </h6>
                        
                        <div class="mb-3">
                            <c:choose>
                                <c:when test="${product.category.id == 2}">
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_tea_region_label">Vùng đồi chè:</span>
                                        <strong class="text-gold">Mộc Châu &amp; Tây Hồ</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_tea_ferment_label">Phương pháp lên men:</span>
                                        <strong class="text-gold">Oolong / Natural 40%</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-3">
                                        <span data-i18n="detail.terroir_tea_dry_label">Công nghệ sấy:</span>
                                        <strong class="text-gold">Cold-Dried Floral Aroma</strong>
                                    </div>
                                </c:when>
                                <c:when test="${product.category.id == 3}">
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_pastry_ing_label">Nguyên liệu hảo hạng:</span>
                                        <strong class="text-gold">Elle &amp; Vire 100% Normandy Butter</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_pastry_ferment_label">Phương pháp ủ bột:</span>
                                        <strong class="text-gold">24h Natural Slow Proof</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-3">
                                        <span data-i18n="detail.terroir_pastry_bake_label">Kỹ thuật nướng:</span>
                                        <strong class="text-gold">Convection GoldenBake</strong>
                                    </div>
                                </c:when>
                                <c:otherwise>
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_region_label">Vùng trồng / Xuất xứ:</span>
                                        <strong class="text-gold" data-i18n="detail.terroir_region_val">Cầu Đất Terroir (1.600m)</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-1">
                                        <span data-i18n="detail.terroir_process_label">Phương pháp sơ chế:</span>
                                        <strong class="text-gold">Honey Process</strong>
                                    </div>
                                    <div class="d-flex justify-content-between small text-secondary mb-3">
                                        <span data-i18n="detail.terroir_roast_label">Mức độ rang:</span>
                                        <strong class="text-gold">Medium Artisanal Roast</strong>
                                    </div>
                                </c:otherwise>
                            </c:choose>
                        </div>

                        <!-- Taste Attributes & Flavor Tags (Domain-Accurate per Category) -->
                        <c:choose>
                            <c:when test="${product.category.id == 3}">
                                <div class="d-flex flex-column gap-2 mb-3">
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.pastry_flaky">Độ Giòn Vỏ Bánh (Flakiness):</span>
                                            <span class="text-gold">5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 100%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.pastry_butter">Độ Béo Bơ Pháp (Richness):</span>
                                            <span class="text-gold">4.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 90%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.pastry_sweet">Vị Ngọt Thanh (Sweetness):</span>
                                            <span class="text-gold">3.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 70%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.pastry_finish">Hậu Vị Bơ Sữa (Finish):</span>
                                            <span class="text-gold">4.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 90%;"></div>
                                        </div>
                                    </div>
                                </div>
                                <div class="d-flex flex-wrap gap-2 pt-2 border-top border-gold">
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.pastry_note1">🥐 Bơ Pháp Elle &amp; Vire</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.pastry_note2">🌾 Ủ men tự nhiên 24h</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.pastry_note3">🍫 Socola &amp; Phô mai Âu</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.pastry_note4">🔥 Nướng mới mỗi sáng</span>
                                </div>
                            </c:when>
                            <c:when test="${product.category.id == 2}">
                                <div class="d-flex flex-column gap-2 mb-3">
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.tea_crisp">Độ Thanh Mát (Crispness):</span>
                                            <span class="text-gold">4.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 90%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.tea_floral">Hương Hoa Tự Nhiên (Aroma):</span>
                                            <span class="text-gold">5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 100%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.tea_tannin">Vị Chát Dịu (Gentle Tannin):</span>
                                            <span class="text-gold">2.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 50%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.taste_after">Hậu Vị Ngọt Sâu (Aftertaste):</span>
                                            <span class="text-gold">4.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 90%;"></div>
                                        </div>
                                    </div>
                                </div>
                                <div class="d-flex flex-wrap gap-2 pt-2 border-top border-gold">
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.tea_note1">🍵 Trà Cổ Thụ Tuyết Shan</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.tea_note2">🌸 Sen Tây Hồ &amp; Nhài</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.tea_note3">🍊 Trái cây tươi theo mùa</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.note_honey">🍯 Mật ong dại</span>
                                </div>
                            </c:when>
                            <c:otherwise>
                                <div class="d-flex flex-column gap-2 mb-3">
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.taste_body">Độ đậm đà (Body):</span>
                                            <span class="text-gold">4 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 80%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.taste_aroma">Hương thơm nồng nàn (Aroma):</span>
                                            <span class="text-gold">5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 100%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.taste_acid">Độ chua thanh hoa quả (Acidity):</span>
                                            <span class="text-gold">3 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 60%;"></div>
                                        </div>
                                    </div>
                                    <div>
                                        <div class="d-flex justify-content-between small text-secondary mb-1">
                                            <span data-i18n="detail.taste_after">Hậu vị ngọt sâu (Aftertaste):</span>
                                            <span class="text-gold">4.5 / 5</span>
                                        </div>
                                        <div class="progress" style="height: 5px; background: rgba(222, 183, 106, 0.15);">
                                            <div class="progress-bar bg-gold" style="width: 90%;"></div>
                                        </div>
                                    </div>
                                </div>
                                <div class="d-flex flex-wrap gap-2 pt-2 border-top border-gold">
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.note_caramel">🍂 Caramel nướng</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.note_orange">🍊 Cam vàng Sunkist</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.note_choco">🍫 Socola đen</span>
                                    <span class="badge bg-espresso border border-gold text-secondary small py-1 px-2" data-i18n="detail.note_honey">🍯 Mật ong dại</span>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>

            <!-- Right: Product Information & Live Customizer -->
            <div class="col-lg-7">
                <div class="ps-lg-3">
                    <div class="d-flex align-items-center gap-2 mb-2">
                        <div class="text-gold small">
                            <i class="fa-solid fa-star"></i>
                            <i class="fa-solid fa-star"></i>
                            <i class="fa-solid fa-star"></i>
                            <i class="fa-solid fa-star"></i>
                            <i class="fa-solid fa-star-half-stroke"></i>
                        </div>
                        <span class="text-gold fw-bold small">${not empty avgRating ? avgRating : '4.9'} / 5.0</span>
                        <span class="text-secondary small">(${not empty reviews ? reviews.size() : 2} <span data-i18n="detail.reviews_unit">đánh giá</span>)</span>
                        <c:choose>
                            <c:when test="${product.category.id == 3}">
                                <span class="badge bg-gold-subtle border border-gold-subtle text-gold small ms-2"><i class="fa-solid fa-circle-check me-1"></i><span data-i18n="detail.available_pastry">Nướng Tươi Mỗi Sáng</span></span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-gold-subtle border border-gold-subtle text-gold small ms-2"><i class="fa-solid fa-circle-check me-1"></i><span data-i18n="detail.available">Sẵn Sàng Phục Vụ</span></span>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <h1 class="display-5 fw-bold font-serif text-primary mb-2 product-title-text" data-slug="${product.slug}">${product.name}</h1>
                    <p class="text-secondary mb-4 leading-relaxed product-desc-text" data-slug="${product.slug}">${product.description}</p>

                    <!-- Price Box -->
                    <div class="p-3 rounded-4 bg-espresso border border-gold mb-4 d-flex justify-content-between align-items-center flex-wrap gap-2">
                        <div>
                            <span class="small text-secondary d-block font-accent text-uppercase" style="letter-spacing: 0.08em;" data-i18n="detail.price_label">Giá Thưởng Thức:</span>
                            <span class="price-gold display-6 fw-bold" id="liveDisplayPrice" data-raw-price="${product.basePrice}">
                                <fmt:formatNumber value="${product.basePrice}" pattern="#,##0"/> VNĐ
                            </span>
                        </div>
                        <div class="badge bg-gold-subtle border border-gold text-gold py-2 px-3 small">
                            <i class="fa-solid fa-bolt me-1"></i> <span data-i18n="detail.club_earn">Tích +10% Điểm Thẻ UTEClub</span>
                        </div>
                    </div>

                    <!-- Specialty Customizer Options (Refined Artisanal Minimalist) -->
                    <div class="card-luxury p-4 mb-4 customizer-box">
                        <c:choose>
                            <%-- 1. BÁNH NGỌT THỦ CÔNG (PASTRY & BAKERY) --%>
                            <c:when test="${product.category.id == 3}">
                                <h5 class="font-serif fw-bold text-gold mb-4 pb-2 border-bottom border-gold d-flex align-items-center justify-content-between">
                                    <span><i class="fa-solid fa-cookie-bite me-2 text-gold"></i><span data-i18n="customizer.pastry_title">Tùy Chọn Thưởng Thức Bánh Nghệ Nhân</span></span>
                                    <span class="badge bg-gold-subtle text-gold small fw-normal font-sans" style="font-size: 0.72rem;" data-i18n="customizer.pastry_badge">100% Bơ Pháp Elle &amp; Vire</span>
                                </h5>

                                <!-- 1. Quy Cách Đóng Gói -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">1.</span> <span data-i18n="customizer.pastry_step1">Quy Cách Đóng Gói:</span></span>
                                        <span class="current-selection-badge" id="selectedPastryPackLabel">1 Chiếc (Tiêu Chuẩn)</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="pastry-pack" data-value="1" data-extra="0" onclick="selectOption('pastry-pack', this)">
                                            <span data-i18n="customizer.pack_1">1 Chiếc (Nguyên Bản)</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="pastry-pack" data-value="2" data-extra="35000" onclick="selectOption('pastry-pack', this)">
                                            <span data-i18n="customizer.pack_2">Hộp Quà 2 Chiếc +35k</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="pastry-pack" data-value="4" data-extra="90000" onclick="selectOption('pastry-pack', this)">
                                            <span data-i18n="customizer.pack_4">Hộp Sang Trọng 4 Chiếc +90k</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 2. Cách Thức Phục Vụ -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">2.</span> <span data-i18n="customizer.pastry_step2">Cách Thức Phục Vụ:</span></span>
                                        <span class="current-selection-badge" id="selectedPastryServeLabel">Làm Nóng Giòn Lại Lò Nướng</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="pastry-serve" data-value="hot" onclick="selectOption('pastry-serve', this)">
                                            <i class="fa-solid fa-fire text-warning me-1"></i> <span data-i18n="customizer.serve_hot">Làm Nóng Giòn Lại</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="pastry-serve" data-value="cold" onclick="selectOption('pastry-serve', this)">
                                            <i class="fa-solid fa-snowflake text-info me-1"></i> <span data-i18n="customizer.serve_cold">Dùng Lạnh Tủ Mát</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="pastry-serve" data-value="room" onclick="selectOption('pastry-serve', this)">
                                            <span data-i18n="customizer.serve_room">Nhiệt Độ Phòng</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 3. Sốt & Topping Ăn Kèm -->
                                <div>
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">3.</span> <span data-i18n="customizer.pastry_step3">Sốt &amp; Topping Ăn Kèm:</span></span>
                                        <span class="text-secondary small font-sans fw-normal" data-i18n="customizer.topping_hint">Chọn nhiều tùy thích</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2">
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="choco-sauce" data-price="10000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ptop_choco">Sốt Socola Bỉ (+10k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="berry-jam" data-price="10000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ptop_berry">Mứt Dâu Rừng (+10k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="whipping-cream" data-price="10000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ptop_cream">Kem Tươi Whipping (+10k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="gelato-scoop" data-price="15000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ptop_gelato">Viên Gelato Vani (+15k)</span>
                                        </label>
                                    </div>
                                    <div class="mt-3 p-2 bg-espresso rounded-3 border border-gold-subtle small text-secondary">
                                        <i class="fa-solid fa-circle-info text-gold me-1"></i> <span data-i18n="customizer.pastry_note">Bánh thủ công nướng tươi mới mỗi sáng từ bơ Pháp thượng hạng Elle &amp; Vire. Không chất bảo quản.</span>
                                    </div>
                                </div>
                            </c:when>

                            <%-- 2. TRÀ THƯỢNG HẠNG (ARTISANAL TEA) --%>
                            <c:when test="${product.category.id == 2}">
                                <h5 class="font-serif fw-bold text-gold mb-4 pb-2 border-bottom border-gold d-flex align-items-center justify-content-between">
                                    <span><i class="fa-solid fa-leaf me-2 text-gold"></i><span data-i18n="customizer.tea_title">Tùy Chỉnh Hương Vị Trà Đạo</span></span>
                                    <span class="badge bg-gold-subtle text-gold small fw-normal font-sans" style="font-size: 0.72rem;" data-i18n="customizer.tea_badge">Trà Cổ Thụ &amp; Sen Tây Hồ</span>
                                </h5>

                                <!-- 1. Kích Cỡ Ly -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">1.</span> <span data-i18n="customizer.step1">Chọn Kích Cỡ Ly:</span></span>
                                        <span class="current-selection-badge" id="selectedSizeLabel">Size M (Grande) Tiêu Chuẩn</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="size" data-value="M" data-extra="0" onclick="selectOption('size', this)">
                                            Size M (Grande)
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="size" data-value="L" data-extra="10000" onclick="selectOption('size', this)">
                                            <span data-i18n="customizer.size_l_tea">Size L (Venti) +10k</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 2. Mức Đá & Nhiệt Độ -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">2.</span> <span data-i18n="customizer.step2">Mức Đá &amp; Nhiệt Độ:</span></span>
                                        <span class="current-selection-badge" id="selectedIceLabel">100% Đá (Tiêu Chuẩn)</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="ice" data-value="100" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_100">100% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="70" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_70">70% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="30" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_30">30% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="0" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_none">Không Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="HOT" onclick="selectOption('ice', this)">
                                            <i class="fa-solid fa-mug-hot text-danger me-1"></i> <span data-i18n="customizer.ice_hot">Dùng Nóng</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 3. Mức Ngọt -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">3.</span> <span data-i18n="customizer.step3">Mức Đường / Ngọt:</span></span>
                                        <span class="current-selection-badge" id="selectedSugarLabel">100% Tiêu Chuẩn</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="sugar" data-value="100" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_100">100% Chuẩn</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="70" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_70">70% Thanh Nhẹ</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="30" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_30">30% Dịu Dàng</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="0" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_0">0% Vị Mộc</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 4. Tùy Chọn Kem & Sữa -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">4.</span> <span data-i18n="customizer.tea_step4">Lớp Foam &amp; Sữa:</span></span>
                                        <span class="current-selection-badge" id="selectedMilkLabel">Không Thêm Kem/Sữa</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="milk" data-value="none" data-extra="0" onclick="selectOption('milk', this)">
                                            <span data-i18n="customizer.milk_none">Trà Nguyên Bản (Không Sữa)</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="milk" data-value="cheese" data-extra="12000" onclick="selectOption('milk', this)">
                                            <i class="fa-solid fa-cheese text-warning me-1"></i> <span data-i18n="customizer.top_cheese">Kem Cheese Phô Mai (+12k)</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="milk" data-value="oat" data-extra="12000" onclick="selectOption('milk', this)">
                                            <i class="fa-solid fa-wheat-awn text-gold me-1"></i> <span data-i18n="customizer.milk_oat">Sữa Yến Mạch Oatly (+12k)</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 5. Topping Trà Thượng Hạng -->
                                <div>
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">5.</span> <span data-i18n="customizer.tea_step5">Topping Trà Thượng Hạng:</span></span>
                                        <span class="text-secondary small font-sans fw-normal" data-i18n="customizer.topping_hint">Chọn nhiều tùy thích</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2">
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="golden-pearl" data-price="8000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ttop_oolong">Trân Châu Oolong (+8k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="aloe" data-price="8000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ttop_aloe">Thạch Nha Đam (+8k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="lotus-seed" data-price="10000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ttop_lotus">Hạt Sen Tây Hồ (+10k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="jasmine-jelly" data-price="8000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.ttop_jasmine">Thạch Hoa Nhài (+8k)</span>
                                        </label>
                                    </div>
                                </div>
                            </c:when>

                            <%-- 3. CÀ PHÊ ĐẶC SẢN (SPECIALTY COFFEE - DEFAULT) --%>
                            <c:otherwise>
                                <h5 class="font-serif fw-bold text-gold mb-4 pb-2 border-bottom border-gold d-flex align-items-center justify-content-between">
                                    <span><i class="fa-solid fa-sliders me-2 text-gold"></i><span data-i18n="customizer.title">Tùy Chỉnh Khẩu Vị Barista</span></span>
                                    <span class="badge bg-gold-subtle text-gold small fw-normal font-sans" style="font-size: 0.72rem;" data-i18n="customizer.badge">Chuẩn Vị Nghệ Nhân</span>
                                </h5>

                                <!-- 1. Size Selection -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">1.</span> <span data-i18n="customizer.step1">Chọn Kích Cỡ Ly:</span></span>
                                        <span class="current-selection-badge" id="selectedSizeLabel">Size S (Tiêu Chuẩn)</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="size" data-value="S" data-extra="0" onclick="selectOption('size', this)">
                                            Size S (Regular)
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="size" data-value="M" data-extra="10000" onclick="selectOption('size', this)">
                                            <span data-i18n="customizer.size_m_coffee">Size M (Grande) +10k</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="size" data-value="L" data-extra="18000" onclick="selectOption('size', this)">
                                            <span data-i18n="customizer.size_l_coffee">Size L (Venti) +18k</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 2. Temperature & Ice -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">2.</span> <span data-i18n="customizer.step2">Mức Đá &amp; Nhiệt Độ:</span></span>
                                        <span class="current-selection-badge" id="selectedIceLabel">100% Đá (Tiêu Chuẩn)</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="ice" data-value="100" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_100">100% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="70" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_70">70% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="30" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_30">30% Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="0" onclick="selectOption('ice', this)">
                                            <span data-i18n="customizer.ice_none">Không Đá</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="ice" data-value="HOT" onclick="selectOption('ice', this)">
                                            <i class="fa-solid fa-mug-hot text-danger me-1"></i> <span data-i18n="customizer.ice_hot">Uống Nóng</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 3. Sweetness -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">3.</span> <span data-i18n="customizer.step3">Mức Đường / Ngọt:</span></span>
                                        <span class="current-selection-badge" id="selectedSugarLabel">100% Tiêu Chuẩn</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="sugar" data-value="100" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_100">100% Chuẩn</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="70" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_70">70% Ngọt Vừa</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="30" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_30">30% Ít Ngọt</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="sugar" data-value="0" onclick="selectOption('sugar', this)">
                                            <span data-i18n="customizer.sugar_0">0% Không Đường</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 4. Milk Choice -->
                                <div class="mb-4">
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">4.</span> <span data-i18n="customizer.step4">Tùy Chọn Sữa:</span></span>
                                        <span class="current-selection-badge" id="selectedMilkLabel">Sữa Thanh Trùng Đà Lạt</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2" role="group">
                                        <button type="button" class="btn-option-pill active" data-type="milk" data-value="fresh" data-extra="0" onclick="selectOption('milk', this)">
                                            <span data-i18n="customizer.milk_fresh">Sữa Đà Lạt (Mặc Định)</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="milk" data-value="oat" data-extra="12000" onclick="selectOption('milk', this)">
                                            <i class="fa-solid fa-wheat-awn me-1 text-gold"></i> <span data-i18n="customizer.milk_oat">Sữa Yến Mạch Oatly (+12k)</span>
                                        </button>
                                        <button type="button" class="btn-option-pill" data-type="milk" data-value="almond" data-extra="12000" onclick="selectOption('milk', this)">
                                            <i class="fa-solid fa-seedling me-1 text-gold"></i> <span data-i18n="customizer.milk_almond">Sữa Hạnh Nhân (+12k)</span>
                                        </button>
                                    </div>
                                </div>

                                <!-- 5. Artisanal Toppings -->
                                <div>
                                    <div class="customizer-section-title">
                                        <span><span class="section-step-num">5.</span> <span data-i18n="customizer.step5">Thêm Topping Thượng Hạng:</span></span>
                                        <span class="text-secondary small font-sans fw-normal" data-i18n="customizer.topping_hint">Chọn nhiều tùy thích</span>
                                    </div>
                                    <div class="d-flex flex-wrap gap-2">
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="jelly" data-price="8000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.top_jelly">Thạch Cà Phê (+8k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="cheese" data-price="12000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.top_cheese">Kem Cheese Macchiato (+12k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="pearl" data-price="8000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.top_pearl">Trân Châu Trắng (+8k)</span>
                                        </label>
                                        <label class="topping-pill-check">
                                            <input type="checkbox" class="form-check-input topping-check" value="shot" data-price="15000" onchange="toggleTopping(this.parentElement)">
                                            <span data-i18n="customizer.top_shot">Extra Double Shot (+15k)</span>
                                        </label>
                                    </div>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <!-- Quantity & Action Buttons -->
                    <div class="d-flex flex-wrap align-items-center gap-3 mb-4">
                        <div class="d-flex align-items-center border border-gold rounded-2 bg-espresso p-1">
                            <button class="btn btn-sm text-gold border-0 px-3 fw-bold" type="button" onclick="changeQty(-1)">
                                <i class="fa-solid fa-minus"></i>
                            </button>
                            <input type="text" id="orderQuantity" class="form-control text-center bg-transparent border-0 text-gold fw-bold" value="1" readonly style="width: 48px;">
                            <button class="btn btn-sm text-gold border-0 px-3 fw-bold" type="button" onclick="changeQty(1)">
                                <i class="fa-solid fa-plus"></i>
                            </button>
                        </div>

                        <button type="button" class="btn btn-gold btn-sm px-4 flex-grow-1 text-nowrap py-3" onclick="handleAddToCart()">
                            <i class="fa-solid fa-bag-shopping me-2"></i> <span data-i18n="customizer.add_to_cart">Thêm Vào Giỏ Hàng</span>
                        </button>

                        <a href="${pageContext.request.contextPath}/cart" class="btn btn-outline-gold btn-sm px-4 text-nowrap py-3">
                            <i class="fa-solid fa-bolt me-2"></i> <span data-i18n="customizer.view_cart">Xem Giỏ Hàng</span>
                        </a>
                    </div>

                    <!-- Commitment Guarantees -->
                    <div class="row g-2 text-secondary small pt-3 border-top border-gold">
                        <div class="col-sm-4 d-flex align-items-center gap-2">
                            <i class="fa-solid fa-shield-heart text-gold"></i> <span data-i18n="detail.guarantee_pure">100% Nguyên Liệu Tuyển Chọn</span>
                        </div>
                        <div class="col-sm-4 d-flex align-items-center gap-2">
                            <i class="fa-solid fa-stopwatch text-gold"></i> <span data-i18n="detail.guarantee_fresh">Pha chế thủ công tươi mới</span>
                        </div>
                        <div class="col-sm-4 d-flex align-items-center gap-2">
                            <i class="fa-solid fa-truck-fast text-gold"></i> <span data-i18n="detail.guarantee_delivery">Giao siêu tốc giữ nhiệt 30'</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- ========================================================================= -->
        <!-- SECTION: CÂU CHUYỆN NGHỆ NHÂN & MINH BẠCH THÀNH PHẦN, LƯU Ý DỊ ỨNG -->
        <!-- ========================================================================= -->
        <div class="card-luxury p-4 p-lg-5 mb-5 position-relative overflow-hidden">
            <div class="position-absolute bottom-0 end-0 p-4 opacity-10 pointer-events-none d-none d-lg-block" style="z-index: 0;">
                <i class="fa-solid fa-leaf text-gold" style="font-size: 9rem;"></i>
            </div>
            
            <div class="row g-4 g-lg-5 position-relative" style="z-index: 1;">
                <!-- Column 1: Câu Chuyện Món & Cảm Hứng Nghệ Nhân -->
                <div class="col-lg-7 border-end-lg border-gold pe-lg-5">
                    <div class="d-flex align-items-center gap-2 mb-3">
                        <span class="badge bg-gold-subtle text-gold small px-2 py-1 text-uppercase font-sans" style="letter-spacing: 0.1em;" data-i18n="detail.heritage_badge">
                            Heritage &amp; Craft
                        </span>
                        <span class="text-secondary small" data-i18n="detail.heritage_sub">&bull; Tuyệt Phẩm Chế Tác Độc Bản</span>
                    </div>

                    <h3 class="font-serif fw-bold text-primary mb-3" data-i18n="detail.story_title">
                        Câu Chuyện Nghệ Nhân &amp; Nguồn Cảm Hứng
                    </h3>

                    <p class="text-secondary leading-relaxed mb-4 detail-story-body" data-cat="${product.category.id}" style="line-height: 1.8;">
                        <c:choose>
                            <c:when test="${product.category.id == 2}">
                                Mỗi búp trà trong <strong>${product.name}</strong> bắt đầu từ những sớm tinh sương trên những triền đồi bạt ngàn sương mù tại Mộc Châu và vùng đầm sen cổ Tây Hồ. Các nghệ nhân UTECoffe tuyển chọn thủ công từng lá trà non một tôm hai lá, sao trên chảo gang truyền thống để giữ trọn vẹn lớp mao trắng và hương hoa tự nhiên tinh tế. Sự hòa quyện nhịp nhàng giữa chất thanh tao cổ truyền và nghệ thuật pha chế đương đại mang đến trải nghiệm thưởng trà sâu lắng, an yên cho tâm hồn.
                            </c:when>
                            <c:when test="${product.category.id == 3}">
                                Ra đời từ gian bếp bánh thủ công với tình yêu sâu sắc dành cho nghệ thuật ẩm thực Pháp, từng mẻ <strong>${product.name}</strong> là một tác phẩm của sự kiên nhẫn. Được nhào nặn hoàn toàn bằng bơ thượng hạng Elle &amp; Vire nhập khẩu từ vùng đất trù phú Normandy và trải qua quá trình lên men chậm tới 24-36 giờ để phát triển cấu trúc hương vị phức hợp. Khi nướng chín tới trong lò đối lưu nhiệt độ chuẩn mực, lớp vỏ bánh đạt được độ giòn tan tinh tế cùng lớp ruột xốp mềm béo ngậy ngát hương thơm bơ sữa tự nhiên.
                            </c:when>
                            <c:otherwise>
                                <strong>${product.name}</strong> khởi nguồn từ những đồn điền cà phê cao nguyên Cầu Đất (Lâm Đồng) ở độ cao lý tưởng 1.600m trên mực nước biển &mdash; nơi thổ nhưỡng đất đỏ bazan và khí hậu se lạnh quanh năm sản sinh ra những hạt Arabica có phẩm chất dải hương phong phú bậc nhất. Từng mẻ hạt chín đỏ mọng 100% được sơ chế theo phương pháp mật ong (Honey Process) giữ trọn lớp vị ngọt tự nhiên, sau đó được chuyên gia Roaster của UTECoffe rang chậm trên máy rang khí nóng hiện đại để tôn vinh trọn vẹn nốt hương caramel, hoa quả chín và hậu vị ngọt sâu lắng.
                            </c:otherwise>
                        </c:choose>
                    </p>

                    <!-- Artisan Highlights Grid -->
                    <div class="row g-3 pt-2">
                        <div class="col-sm-6">
                            <div class="p-3 rounded-3 bg-espresso border border-gold-subtle h-100">
                                <div class="text-gold fw-bold small mb-1">
                                    <i class="fa-solid fa-temperature-arrow-up me-1"></i> <span data-i18n="detail.story_hl1_title">Kiểm Soát Chuẩn Mực</span>
                                </div>
                                <div class="text-secondary small" data-i18n="detail.story_hl1_desc">
                                    Nhiệt độ nước và áp suất pha chế được căn chỉnh vi mô tới từng giây để bộc lộ tầng hương cao nhất.
                                </div>
                            </div>
                        </div>
                        <div class="col-sm-6">
                            <div class="p-3 rounded-3 bg-espresso border border-gold-subtle h-100">
                                <div class="text-gold fw-bold small mb-1">
                                    <i class="fa-solid fa-gem me-1"></i> <span data-i18n="detail.story_hl2_title">Nguyên Liệu Độc Bản</span>
                                </div>
                                <div class="text-secondary small" data-i18n="detail.story_hl2_desc">
                                    Nguồn nông sản và trái cây địa phương đạt chuẩn canh tác hữu cơ bền vững, không hóa chất.
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Column 2: Minh Bạch Thành Phần & Lưu Ý Dị Ứng Cho Khách Hàng -->
                <div class="col-lg-5 ps-lg-4">
                    <div class="d-flex align-items-center gap-2 mb-3">
                        <span class="badge bg-espresso text-gold border border-gold small px-2 py-1 text-uppercase font-sans" style="letter-spacing: 0.08em;">
                            <i class="fa-solid fa-heart-pulse text-danger me-1"></i> <span data-i18n="detail.safety_badge">An Toàn &amp; Sức Khỏe</span>
                        </span>
                    </div>

                    <h4 class="font-serif fw-bold text-gold mb-3" data-i18n="detail.allergen_title">
                        Thành Phần &amp; Lưu Ý Dị Ứng
                    </h4>
                    
                    <p class="text-secondary small mb-3" data-i18n="detail.allergen_intro">
                        UTECoffe luôn tôn trọng quyền được biết và sự an toàn sức khỏe của quý khách. Dưới đây là thông tin về các nhóm nguyên liệu cốt lõi và cảnh báo dị ứng thực phẩm:
                    </p>

                    <!-- Dietary & Allergen Badges -->
                    <div class="d-flex flex-wrap gap-2 mb-4">
                        <c:choose>
                            <c:when test="${product.category.id == 3}">
                                <span class="badge bg-espresso border border-warning text-warning small py-1 px-2">
                                    <i class="fa-solid fa-wheat-awn me-1"></i> <span data-i18n="detail.allergen_pastry_gluten">Chứa Gluten (Bột Mì)</span>
                                </span>
                                <span class="badge bg-espresso border border-info text-info small py-1 px-2">
                                    <i class="fa-solid fa-cow me-1"></i> <span data-i18n="detail.allergen_pastry_dairy">Chứa Sữa &amp; Bơ Pháp (Dairy)</span>
                                </span>
                                <span class="badge bg-espresso border border-light text-secondary small py-1 px-2">
                                    <i class="fa-solid fa-egg me-1"></i> <span data-i18n="detail.allergen_pastry_egg">Có Trứng Thanh Trùng</span>
                                </span>
                                <span class="badge bg-espresso border border-success text-success small py-1 px-2">
                                    <i class="fa-solid fa-ban me-1"></i> <span data-i18n="detail.allergen_pastry_notrans">0% Mỡ Trừ (Trans-Fat)</span>
                                </span>
                            </c:when>
                            <c:when test="${product.category.id == 2}">
                                <c:choose>
                                    <c:when test="${product.slug.contains('cuc-la-ma')}">
                                        <span class="badge bg-espresso border border-success text-success small py-1 px-2">
                                            <i class="fa-solid fa-moon me-1"></i> <span data-i18n="detail.allergen_tea_nocaf">100% Caffeine-Free (Không Caffeine)</span>
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge bg-espresso border border-secondary text-gold small py-1 px-2">
                                            <i class="fa-solid fa-feather me-1"></i> <span data-i18n="detail.allergen_tea_lowcaf">Caffeine Thấp (Thanh Lọc)</span>
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                                <c:choose>
                                    <c:when test="${product.slug.contains('kem') or product.slug.contains('macchiato') or product.slug.contains('sua') or product.slug.contains('latte')}">
                                        <span class="badge bg-espresso border border-info text-info small py-1 px-2">
                                            <i class="fa-solid fa-cheese me-1"></i> <span data-i18n="detail.allergen_tea_dairy">Chứa Sữa &amp; Kem Phô Mai</span>
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge bg-espresso border border-success text-success small py-1 px-2">
                                            <i class="fa-solid fa-seedling me-1"></i> <span data-i18n="detail.allergen_tea_vegan">Thuần Chay (Vegan Friendly)</span>
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                                <span class="badge bg-espresso border border-success text-success small py-1 px-2">
                                    <i class="fa-solid fa-apple-whole me-1"></i> <span data-i18n="detail.allergen_tea_fruit">100% Trái Cây Tự Nhiên</span>
                                </span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-espresso border border-warning text-warning small py-1 px-2">
                                    <i class="fa-solid fa-bolt me-1"></i> <span data-i18n="detail.allergen_coffee_caffeine">Chứa Caffeine Tự Nhiên</span>
                                </span>
                                <c:choose>
                                    <c:when test="${product.slug.contains('latte') or product.slug.contains('bac-xiu') or product.slug.contains('flat-white') or product.slug.contains('muoi')}">
                                        <span class="badge bg-espresso border border-info text-info small py-1 px-2">
                                            <i class="fa-solid fa-cow me-1"></i> <span data-i18n="detail.allergen_coffee_dairy">Chứa Lactose (Đổi Yến Mạch Được)</span>
                                        </span>
                                    </c:when>
                                    <c:when test="${product.slug.contains('trung')}">
                                        <span class="badge bg-espresso border border-warning text-warning small py-1 px-2">
                                            <i class="fa-solid fa-egg me-1"></i> <span data-i18n="detail.allergen_coffee_egg">Chứa Lòng Đỏ Trứng Gà</span>
                                        </span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge bg-espresso border border-success text-success small py-1 px-2">
                                            <i class="fa-solid fa-seedling me-1"></i> <span data-i18n="detail.allergen_coffee_vegan">Thuần Thực Vật (Black Coffee)</span>
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                                <span class="badge bg-espresso border border-gold text-gold small py-1 px-2">
                                    <i class="fa-solid fa-circle-check me-1"></i> <span data-i18n="detail.allergen_coffee_pure">Không Phẩm Màu &amp; Hương Liệu</span>
                                </span>
                            </c:otherwise>
                        </c:choose>
                    </div>

                    <!-- Transparent Base Ingredients List (Customer-centric, no recipe leak) -->
                    <div class="bg-espresso p-3 rounded-3 border border-gold-subtle mb-3">
                        <div class="text-gold fw-bold small mb-2">
                            <i class="fa-solid fa-list-check me-1"></i> <span data-i18n="detail.ingredients_title">Nhóm Nguyên Liệu Chính:</span>
                        </div>
                        <ul class="text-secondary small mb-0 ps-3" style="line-height: 1.7;">
                            <c:choose>
                                <c:when test="${product.category.id == 3}">
                                    <li data-i18n="detail.ing_pastry_1">Bột lúa mì chuyên dụng cho bánh nướng thủ công.</li>
                                    <li data-i18n="detail.ing_pastry_2">100% Bơ lạt tinh khiết Elle &amp; Vire cao cấp từ vùng Normandy (Pháp).</li>
                                    <li data-i18n="detail.ing_pastry_3">Đường mía tự nhiên, men sống tự nhiên ủ men chậm, muối biển tinh khiết.</li>
                                    <li data-i18n="detail.ing_pastry_4">Tùy món: Socola Bỉ nguyên chất, phô mai Cheddar/Mascarpone, dâu tây hoặc thịt nguội Jambon.</li>
                                </c:when>
                                <c:when test="${product.category.id == 2}">
                                    <li data-i18n="detail.ing_tea_1">Lá trà búp thượng hạng (Oolong nướng Mộc Châu, Trà hoa sen Tây Hồ, Trà nhài hữu cơ).</li>
                                    <li data-i18n="detail.ing_tea_2">Trái cây tươi dầm nguyên chất (bưởi hồng Ruby, dâu tây Đà Lạt, đào, vải, mãng cầu).</li>
                                    <li data-i18n="detail.ing_tea_3">Mật ong hoa rừng tự nhiên và nước khoáng tinh lọc đa tầng.</li>
                                    <li data-i18n="detail.ing_tea_4">Lớp foam béo ngậy chế tác từ kem tươi phô mai tiệt trùng (với các dòng Macchiato).</li>
                                </c:when>
                                <c:otherwise>
                                    <li data-i18n="detail.ing_coffee_1">100% Hạt cà phê Specialty Arabica &amp; Robusta hái chín từ thổ nhưỡng Cầu Đất (1.600m).</li>
                                    <li data-i18n="detail.ing_coffee_2">Nước khoáng tinh khiết tiêu chuẩn Specialty Coffee Association (SCA).</li>
                                    <li data-i18n="detail.ing_coffee_3">Sữa tươi thanh trùng Đà Lạt Milk nguyên kem (hoặc sữa yến mạch Oatly Thụy Điển thuần chay).</li>
                                    <li data-i18n="detail.ing_coffee_4">Nguyên liệu phụ trợ tự nhiên: muối biển hầm caramel, nước cốt dừa Bến Tre tươi, trứng gà sạch.</li>
                                </c:otherwise>
                            </c:choose>
                        </ul>
                    </div>

                    <!-- Allergen & Health Advisory Notice -->
                    <div class="p-3 rounded-3" style="background: rgba(222, 183, 106, 0.08); border-left: 3px solid var(--accent-gold);">
                        <div class="text-gold small fw-bold mb-1">
                            <i class="fa-solid fa-circle-exclamation me-1"></i> <span data-i18n="detail.advisory_title">Khuyến Nghị Dành Cho Khách Hàng:</span>
                        </div>
                        <p class="text-secondary small mb-0" style="font-size: 0.8rem; line-height: 1.5;" data-i18n="detail.advisory_desc">
                            Nếu quý khách có tiền sử dị ứng nghiêm trọng với sữa bò (Lactose), gluten lúa mì, trứng hoặc các loại hạt dinh dưỡng, vui lòng thông báo cho Barista hoặc lựa chọn phiên bản sữa yến mạch thuần chay trong mục <strong>Tùy Chỉnh</strong> phía trên.
                        </p>
                    </div>
                </div>
            </div>
        </div>

        <!-- Smart Flavor Pairing Section (Recommendation Algorithm) -->
        <c:if test="${not empty pairings}">
            <div class="card-luxury p-4 p-lg-5 mb-5 border-gold">
                <div class="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">
                    <div>
                        <span class="badge bg-gold text-obsidian px-3 py-1 rounded-2 small fw-semibold mb-2">
                            <i class="fa-solid fa-wand-magic-sparkles me-1"></i> <span data-i18n="detail.pairing_badge">Nghệ Thuật Ghép Vị Thượng Hạng</span>
                        </span>
                        <h4 class="font-serif fw-bold text-primary mb-1" data-i18n="detail.pairing_title">
                            Gợi Ý Kết Hợp Hoàn Hảo (Artisanal Flavor Pairing)
                        </h4>
                        <p class="text-secondary small mb-0" data-i18n="detail.pairing_sub">Các chuyên gia pha chế UTECoffe đề xuất món dùng kèm tối ưu nhất để bùng nổ trọn vẹn tầng hương Terroir.</p>
                    </div>
                </div>

                <div class="row g-4">
                    <c:forEach var="pair" items="${pairings}">
                        <div class="col-md-4">
                            <div class="card card-luxury h-100 p-3 border-gold-subtle bg-espresso product-hover-lift d-flex flex-column">
                                <div class="position-relative overflow-hidden rounded-3 mb-3" style="aspect-ratio: 16/10;">
                                    <img loading="lazy" decoding="async" src="${not empty pair.recommendedProduct.imageUrl ? pair.recommendedProduct.imageUrl : 'https://images.unsplash.com/photo-1541167760496-1628856ab772?auto=format&fit=crop&w=500&q=80'}" 
                                         alt="${pair.recommendedProduct.name}" 
                                         class="w-100 h-100 object-fit-cover">
                                    <span class="badge bg-gold text-obsidian position-absolute top-0 end-0 m-2 px-2 py-1 rounded-2 small fw-bold">
                                        <fmt:formatNumber value="${pair.pairingScore * 100}" pattern="#0"/>% <span data-i18n="detail.pairing_match_word">Hòa Hợp</span>
                                    </span>
                                </div>
                                <span class="badge bg-dark-roast text-gold border border-gold-subtle mb-2 align-self-start small font-accent" style="font-size: 0.7rem;">
                                    ${pair.pairingTag}
                                </span>
                                <h6 class="font-serif fw-bold text-primary mb-1">
                                    <a href="${pageContext.request.contextPath}/menu/${pair.recommendedProduct.slug}" class="text-primary text-decoration-none hover-gold product-title-text" data-slug="${pair.recommendedProduct.slug}">
                                        ${pair.recommendedProduct.name}
                                    </a>
                                </h6>
                                <p class="text-secondary small mb-3 flex-grow-1 pairing-reason-text" style="font-size: 0.8rem; line-height: 1.6;">
                                    ${pair.harmonyReason}
                                </p>
                                <div class="d-flex justify-content-between align-items-center flex-wrap gap-2 pt-2 border-top border-gold-subtle">
                                    <span class="price-gold fw-bold product-price-val text-nowrap" data-raw-price="${pair.recommendedProduct.basePrice}" data-vnd="${pair.recommendedProduct.basePrice}"><fmt:formatNumber value="${pair.recommendedProduct.basePrice}" pattern="#,##0"/>₫</span>
                                    <a href="${pageContext.request.contextPath}/menu/${pair.recommendedProduct.slug}" class="btn btn-outline-gold btn-sm rounded-2 px-3 py-1 text-nowrap">
                                        <i class="fa-solid fa-plus me-1"></i> <span data-i18n="detail.pairing_btn">Xem Món</span>
                                    </a>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </c:if>

        <!-- Customer Reviews & Tasting Notes Section -->
        <div class="card-luxury p-4 p-lg-5 mb-5">
            <h4 class="font-serif fw-bold text-primary mb-4">
                <i class="fa-regular fa-comments text-gold me-2"></i><span data-i18n="detail.reviews_title">Cảm Nhận Từ Khách Hàng Thưởng Thức</span>
            </h4>

            <div class="row g-4 mb-4">
                <div class="col-md-4 text-center border-end border-gold">
                    <div class="display-3 fw-bold text-gold mb-0">${not empty avgRating ? avgRating : '4.9'}</div>
                    <div class="text-gold mb-2 fs-5">
                        <i class="fa-solid fa-star"></i>
                        <i class="fa-solid fa-star"></i>
                        <i class="fa-solid fa-star"></i>
                        <i class="fa-solid fa-star"></i>
                        <i class="fa-solid fa-star"></i>
                    </div>
                    <p class="text-secondary small" data-i18n="detail.reviews_basis">Xếp hạng dựa trên trải nghiệm thực tế</p>
                </div>

                <div class="col-md-8">
                    <h6 class="font-serif fw-bold text-gold mb-3" data-i18n="detail.reviews_sub">Chia Sẻ Cảm Nhận Của Bạn</h6>
                    <form id="reviewForm" onsubmit="submitReview(event)">
                        <div class="row g-3 mb-3">
                            <div class="col-lg-5 col-md-6">
                                <label class="form-label small text-gold" data-i18n="detail.reviews_rating_label">Điểm đánh giá:</label>
                                <select class="form-select form-control-luxury" id="reviewRating">
                                    <option value="5" data-i18n="detail.reviews_opt5">5 / 5 — Tuyệt hảo</option>
                                    <option value="4" data-i18n="detail.reviews_opt4">4 / 5 — Hài lòng</option>
                                    <option value="3" data-i18n="detail.reviews_opt3">3 / 5 — Bình thường</option>
                                    <option value="2" data-i18n="detail.reviews_opt2">2 / 5 — Chưa hài lòng</option>
                                    <option value="1" data-i18n="detail.reviews_opt1">1 / 5 — Không đạt yêu cầu</option>
                                </select>
                            </div>
                            <div class="col-lg-7 col-md-6">
                                <label class="form-label small text-gold" data-i18n="detail.reviews_comment_label">Cảm nhận hương vị chi tiết:</label>
                                <input type="text" class="form-control form-control-luxury" id="reviewComment" placeholder="Ví dụ: Vị chua thanh rất êm, hương cam thơm bừng khi mở nắp..." data-i18n-placeholder="detail.reviews_placeholder" required>
                            </div>
                        </div>
                        <button type="submit" class="btn btn-gold btn-sm px-4">
                            <i class="fa-solid fa-paper-plane me-1"></i> <span data-i18n="detail.reviews_submit">Gửi Đánh Giá Hương Vị</span>
                        </button>
                    </form>
                </div>
            </div>

            <!-- List of Reviews -->
            <div class="border-top border-gold pt-4">
                <div class="d-flex flex-column gap-3" id="reviewsListWrap">
                    <c:forEach var="rev" items="${reviews}">
                        <div class="p-3 rounded-3 bg-espresso border border-gold">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <div class="d-flex align-items-center gap-2">
                                    <i class="fa-solid fa-circle-user text-gold fa-lg"></i>
                                    <strong class="text-gold font-accent">${not empty rev.user and not empty rev.user.fullName ? rev.user.fullName : 'Khách Hàng UTECoffe'}</strong>
                                    <span class="badge bg-gold-subtle text-gold small border border-gold" data-i18n="detail.badge_verified">Khách Đã Mua</span>
                                </div>
                                <div class="text-gold small">
                                    <c:forEach begin="1" end="${not empty rev.rating and rev.rating >= 1 ? rev.rating : 5}"><i class="fa-solid fa-star"></i></c:forEach>
                                </div>
                            </div>
                            <p class="text-secondary small mb-0">${rev.comment}</p>
                            <c:if test="${not empty rev.adminReply}">
                                <div class="mt-2 p-2 rounded-2 bg-dark-roast border-start border-2 border-gold small">
                                    <span class="text-gold fw-bold"><i class="fa-solid fa-reply me-1"></i> Phản hồi từ UTECoffe CSKH:</span>
                                    <span class="text-primary ms-1">${rev.adminReply}</span>
                                </div>
                            </c:if>
                        </div>
                    </c:forEach>
                    <c:if test="${empty reviews}">
                        <!-- Seeded Curated Reviews when no user reviews yet -->
                        <div class="p-3 rounded-3 bg-espresso border border-gold curated-review-card">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <div class="d-flex align-items-center gap-2">
                                    <i class="fa-solid fa-circle-user text-gold fa-lg"></i>
                                    <strong class="text-gold font-accent">Trần Minh Quân (SCA Certified Taster)</strong>
                                    <span class="badge bg-gold-subtle text-gold small border border-gold" data-i18n="detail.badge_expert">Chuyên Gia Cà Phê</span>
                                </div>
                                <div class="text-gold small">
                                    <i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i>
                                </div>
                            </div>
                            <p class="text-secondary small mb-0">Hương thơm hoa cam bùng nổ ngay từ ngụm đầu tiên. Vị chua thanh sáng rất êm của vùng Cầu Đất, hậu vị kéo dài ngọt ngào như mật ong rừng.</p>
                        </div>

                        <div class="p-3 rounded-3 bg-espresso border border-gold curated-review-card">
                            <div class="d-flex justify-content-between align-items-center mb-2">
                                <div class="d-flex align-items-center gap-2">
                                    <i class="fa-solid fa-circle-user text-gold fa-lg"></i>
                                    <strong class="text-gold font-accent">Lê Hoàng Yến</strong>
                                    <span class="badge bg-gold-subtle text-gold small border border-gold" data-i18n="detail.badge_diamond">Hội Viên Kim Cương</span>
                                </div>
                                <div class="text-gold small">
                                    <i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i><i class="fa-solid fa-star"></i>
                                </div>
                            </div>
                            <p class="text-secondary small mb-0">Món ruột của mình mỗi buổi chiều. Pha chế rất đúng gu ít ngọt, đóng gói ly giấy thân thiện môi trường và giữ lạnh cực tốt!</p>
                        </div>
                    </c:if>
                </div>
            </div>
        </div>
    </div>

    <!-- Live Customizer Calculation Engine -->
    <script>
        const BASE_PRICE = parseFloat('${product.basePrice}') || 55000;
        let selectedSizeExtra = 0;
        let selectedMilkExtra = 0;
        let quantity = 1;

        function selectOption(type, btn) {
            const container = btn.parentElement;
            container.querySelectorAll('.btn-option-pill').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');

            const val = btn.getAttribute('data-value');
            const extra = parseFloat(btn.getAttribute('data-extra')) || 0;
            const currentLang = localStorage.getItem('utecoffe_lang') || 'vi';
            const isEn = (currentLang === 'en');

            if (type === 'size') {
                selectedSizeExtra = extra;
                const extraStr = extra > 0 ? (isEn ? '+$' + (extra / 24500).toFixed(2) : '+' + extra.toLocaleString('vi-VN') + '₫') : (isEn ? 'Standard' : 'Tiêu Chuẩn');
                const label = val === 'S' 
                    ? (isEn ? 'Size S (Regular)' : 'Size S (Tiêu Chuẩn)') 
                    : val === 'M' 
                        ? 'Size M (Grande) ' + extraStr
                        : 'Size L (Venti) ' + extraStr;
                const el = document.getElementById('selectedSizeLabel');
                if (el) el.innerText = label;
            } else if (type === 'pastry-pack') {
                selectedSizeExtra = extra;
                const label = val === '1' 
                    ? (isEn ? '1 Piece (Standard)' : '1 Chiếc (Tiêu Chuẩn)') 
                    : val === '2' 
                        ? (isEn ? 'Gift Box 2 Pieces (+$1.43)' : 'Hộp Quà 2 Chiếc (+35.000₫)') 
                        : (isEn ? 'Luxury Box 4 Pieces (+$3.67)' : 'Hộp Sang Trọng 4 Chiếc (+90.000₫)');
                const el = document.getElementById('selectedPastryPackLabel');
                if (el) el.innerText = label;
            } else if (type === 'pastry-serve') {
                const label = val === 'hot' 
                    ? (isEn ? 'Reheated Warm & Crispy' : 'Làm Nóng Giòn Lại Lò Nướng') 
                    : val === 'cold' 
                        ? (isEn ? 'Fresh Chilled (Chiller)' : 'Dùng Lạnh Tươi Mới (Tủ Mát)') 
                        : (isEn ? 'Room Temperature' : 'Nhiệt Độ Phòng Nguyên Bản');
                const el = document.getElementById('selectedPastryServeLabel');
                if (el) el.innerText = label;
            } else if (type === 'ice') {
                const label = val === 'HOT' 
                    ? (isEn ? 'Hot Serve (Cup)' : 'Uống Nóng (Hot Cup)') 
                    : (val + '% ' + (isEn ? (val === '100' ? 'Ice (Standard)' : 'Ice') : (val === '100' ? 'Đá (Tiêu Chuẩn)' : 'Đá')));
                const el = document.getElementById('selectedIceLabel');
                if (el) el.innerText = label;
            } else if (type === 'sugar') {
                const label = val === '100' 
                    ? (isEn ? '100% Standard' : '100% Tiêu Chuẩn') 
                    : val === '70' 
                        ? (isEn ? '70% Medium Sweet' : '70% Ngọt Vừa') 
                        : val === '30' 
                            ? (isEn ? '30% Light Sweet' : '30% Ít Ngọt') 
                            : (isEn ? '0% Unsweetened' : '0% Không Đường');
                const el = document.getElementById('selectedSugarLabel');
                if (el) el.innerText = label;
            } else if (type === 'milk') {
                selectedMilkExtra = extra;
                const label = val === 'none' 
                    ? (isEn ? 'No Milk (Pure Tea)' : 'Không Thêm Kem/Sữa')
                    : val === 'cheese'
                        ? (isEn ? 'Macchiato Cheese (+12,000 VND)' : 'Kem Cheese Phô Mai (+12.000 VNĐ)')
                    : val === 'fresh' 
                        ? (isEn ? 'Dalat Fresh Milk (Default)' : 'Sữa Thanh Trùng Đà Lạt') 
                    : val === 'oat' 
                        ? (isEn ? 'Oatly Oat Milk (+12,000 VND)' : 'Sữa Yến Mạch Oatly (+12.000 VNĐ)') 
                        : (isEn ? 'Almond Milk (+12,000 VND)' : 'Sữa Hạnh Nhân (+12.000 VNĐ)');
                const el = document.getElementById('selectedMilkLabel');
                if (el) el.innerText = label;
            }

            calculateLiveTotal();
        }

        function toggleTopping(labelEl) {
            const cb = labelEl.querySelector('.topping-check');
            if (cb.checked) {
                labelEl.classList.add('active');
            } else {
                labelEl.classList.remove('active');
            }
            calculateLiveTotal();
        }

        function calculateLiveTotal() {
            let toppingsTotal = 0;
            document.querySelectorAll('.topping-check:checked').forEach(cb => {
                toppingsTotal += parseFloat(cb.getAttribute('data-price')) || 0;
            });

            const unitPrice = BASE_PRICE + selectedSizeExtra + selectedMilkExtra + toppingsTotal;
            const totalPrice = unitPrice * quantity;

            const currentLang = localStorage.getItem('utecoffe_lang') || 'vi';
            const isEn = (currentLang === 'en');
            const formatted = isEn 
                ? '$' + (totalPrice / 24500).toFixed(2) 
                : Math.round(totalPrice).toLocaleString('vi-VN') + '₫';
            
            const displayEl = document.getElementById('liveDisplayPrice');
            if (displayEl) {
                displayEl.innerText = formatted;
                displayEl.setAttribute('data-raw-price', totalPrice);
            }
        }

        function syncDetailLangBadges() {
            calculateLiveTotal();
            ['size', 'ice', 'sugar', 'milk', 'pastry-pack', 'pastry-serve'].forEach(t => {
                const activeBtn = document.querySelector('.btn-option-pill[data-type="' + t + '"].active');
                if (activeBtn) selectOption(t, activeBtn);
            });
        }

        window.addEventListener('utecoffe:langchange', syncDetailLangBadges);

        function changeQty(delta) {
            quantity = Math.max(1, quantity + delta);
            document.getElementById('orderQuantity').value = quantity;
            calculateLiveTotal();
        }

        function handleAddToCart() {
            const defaultSize = '${product.category.id == 1 ? "S" : (product.category.id == 2 ? "M" : "1")}';
            let selectedSize = defaultSize;
            const sizeActive = document.querySelector('.btn-option-pill[data-type="size"].active');
            const pastryPackActive = document.querySelector('.btn-option-pill[data-type="pastry-pack"].active');
            if (sizeActive) {
                selectedSize = sizeActive.getAttribute('data-value') || defaultSize;
            } else if (pastryPackActive) {
                selectedSize = pastryPackActive.getAttribute('data-value') || '1';
            }

            let selectedSugar = 100;
            const sugarActive = document.querySelector('.btn-option-pill[data-type="sugar"].active');
            if (sugarActive) selectedSugar = parseInt(sugarActive.getAttribute('data-value'), 10);
            if (Number.isNaN(selectedSugar)) selectedSugar = 100;

            let selectedIce = 100;
            const iceActive = document.querySelector('.btn-option-pill[data-type="ice"].active');
            if (iceActive) {
                selectedIce = iceActive.getAttribute('data-value') === 'HOT'
                    ? 0
                    : parseInt(iceActive.getAttribute('data-value'), 10);
            }
            if (Number.isNaN(selectedIce)) selectedIce = 100;

            const milkActive = document.querySelector('.btn-option-pill[data-type="milk"].active');
            const selectedMilk = milkActive ? (milkActive.getAttribute('data-value') || '') : '';

            const pastryServeActive = document.querySelector('.btn-option-pill[data-type="pastry-serve"].active');
            const pastryServe = pastryServeActive ? (pastryServeActive.getAttribute('data-value') || '') : '';

            const selectedToppings = Array.from(document.querySelectorAll('.topping-check:checked'))
                .map(cb => cb.value)
                .filter(Boolean);

            const formData = new URLSearchParams();
            formData.append('productId', '${product.id}');
            formData.append('size', selectedSize);
            formData.append('sugar', selectedSugar);
            formData.append('ice', selectedIce);
            formData.append('quantity', quantity);
            if (selectedMilk) formData.append('milk', selectedMilk);
            if (pastryServe) formData.append('pastryServe', pastryServe);
            if (selectedToppings.length > 0) {
                formData.append('customToppings', selectedToppings.join(','));
            }

            fetch('${pageContext.request.contextPath}/cart/add', {
                method: 'POST',
                keepalive: true,
                credentials: 'include',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'X-CSRF-TOKEN': '${_csrf.token}'
                },
                body: formData.toString()
            })
            .then(res => res.json().then(data => ({ ok: res.ok, data })))
            .then(({ ok, data }) => {
                const isEn = (localStorage.getItem('utecoffe_lang') === 'en');
                if (!ok || !data || data.success === false) {
                    throw new Error((data && data.message) ? data.message : (isEn ? 'Could not add to cart.' : 'Không thể thêm món vào giỏ hàng.'));
                }
                const toastTitle = isEn ? 'Added to cart!' : 'Đã thêm vào giỏ hàng!';
                const prodTitleEl = document.querySelector('h1.product-title-text');
                const prodDisplay = prodTitleEl ? prodTitleEl.textContent.trim() : '${product.name}';
                const badgeEl = document.getElementById('cartBadgeCount');
                if (badgeEl && data.cartItemCount != null) {
                    badgeEl.textContent = data.cartItemCount;
                }
                const toast = document.createElement('div');
                toast.className = 'position-fixed p-3 bg-espresso border border-gold rounded-3 shadow-lg text-gold d-flex align-items-center gap-3';
                toast.style.zIndex = '9999';
                toast.style.bottom = '24px';
                toast.style.right = '24px';
                toast.innerHTML = '<i class="fa-solid fa-circle-check fs-4"></i> <div><strong>' + toastTitle + '</strong><div class="small text-secondary"></div></div>';
                toast.querySelector('.small').textContent = prodDisplay + ' (x' + quantity + ')';
                document.body.appendChild(toast);

                setTimeout(() => {
                    toast.style.opacity = '0';
                    toast.style.transition = 'opacity 0.5s ease';
                    setTimeout(() => toast.remove(), 500);
                }, 3000);
            })
            .catch(e => {
                console.warn('Cart sync note:', e);
                const isEn = (localStorage.getItem('utecoffe_lang') === 'en');
                const toast = document.createElement('div');
                toast.className = 'position-fixed p-3 bg-espresso border border-danger rounded-3 shadow-lg text-danger d-flex align-items-center gap-3';
                toast.style.zIndex = '9999';
                toast.style.bottom = '24px';
                toast.style.right = '24px';
                toast.innerHTML = '<i class="fa-solid fa-circle-exclamation fs-4"></i> <div><strong>' + (isEn ? 'Error' : 'Không thể thêm món') + '</strong><div class="small text-secondary"></div></div>';
                toast.querySelector('.small').textContent = (e && e.message) ? e.message : (isEn ? 'Please try again.' : 'Vui lòng thử lại.');
                document.body.appendChild(toast);
                setTimeout(() => toast.remove(), 3500);
            });
        }

        function submitReview(e) {
            e.preventDefault();
            const isEn = (localStorage.getItem('utecoffe_lang') === 'en');
            const ratingEl = document.getElementById('reviewRating');
            const commentEl = document.getElementById('reviewComment');
            const submitBtn = e.target ? e.target.querySelector('button[type="submit"]') : null;

            const ratingVal = parseInt(ratingEl ? ratingEl.value : '5', 10) || 5;
            const commentVal = commentEl ? commentEl.value.trim() : '';
            if (!commentVal) return;

            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> ' + (isEn ? 'Submitting...' : 'Đang gửi...');
            }

            const reqFetch = window.uteFetchWithTimeout || fetch;
            reqFetch('${pageContext.request.contextPath}/menu/reviews', {
                method: 'POST',
                credentials: 'include',
                headers: {
                    'Content-Type': 'application/json',
                    'X-CSRF-TOKEN': '${_csrf.token}'
                },
                body: JSON.stringify({
                    productId: ${product.id},
                    rating: ratingVal,
                    comment: commentVal
                })
            }, 12000)
            .then(res => res.json().then(body => ({ status: res.status, ok: res.ok, body })))
            .then(({ status, ok, body }) => {
                if (status === 401) {
                    window.location.href = '${pageContext.request.contextPath}/auth/login';
                    return;
                }
                if (!ok || !body || body.success === false) {
                    throw new Error((body && body.message) ? body.message : (isEn ? 'Could not submit review.' : 'Không thể gửi đánh giá lúc này.'));
                }
                const listWrap = document.getElementById('reviewsListWrap');
                if (listWrap) {
                    const card = document.createElement('div');
                    card.className = 'p-3 rounded-3 bg-espresso border border-gold';
                    let starsHtml = '';
                    for (let i = 0; i < Math.max(1, Math.min(5, ratingVal)); i++) {
                        starsHtml += '<i class="fa-solid fa-star"></i>';
                    }
                    card.innerHTML =
                        '<div class="d-flex justify-content-between align-items-center mb-2">' +
                            '<div class="d-flex align-items-center gap-2">' +
                                '<i class="fa-solid fa-circle-user text-gold fa-lg"></i>' +
                                '<strong class="text-gold font-accent"></strong>' +
                                '<span class="badge bg-gold-subtle text-gold small border border-gold">' + (isEn ? 'Just Posted' : 'Vừa Đánh Giá') + '</span>' +
                            '</div>' +
                            '<div class="text-gold small">' + starsHtml + '</div>' +
                        '</div>' +
                        '<p class="text-secondary small mb-0"></p>';
                    card.querySelector('strong').textContent = (body.reviewerName || (isEn ? 'UTECoffe Member' : 'Thành Viên UTECoffe'));
                    card.querySelector('p').textContent = commentVal;
                    listWrap.insertBefore(card, listWrap.firstChild);
                }
                if (commentEl) commentEl.value = '';
                const toast = document.createElement('div');
                toast.className = 'position-fixed p-3 bg-espresso border border-gold rounded-3 shadow-lg text-gold d-flex align-items-center gap-3';
                toast.style.zIndex = '9999';
                toast.style.bottom = '24px';
                toast.style.right = '24px';
                toast.innerHTML = '<i class="fa-solid fa-circle-check fs-4"></i> <div><strong>' + (isEn ? 'Review Published' : 'Đã Đăng Đánh Giá') + '</strong><div class="small text-secondary"></div></div>';
                toast.querySelector('.small').textContent = body.message || (isEn ? 'Thank you for your tasting review!' : 'Cảm ơn bạn đã chia sẻ cảm nhận hương vị!');
                document.body.appendChild(toast);
                setTimeout(() => { toast.remove(); }, 3500);
            })
            .catch(err => {
                const toast = document.createElement('div');
                toast.className = 'position-fixed p-3 bg-espresso border border-danger rounded-3 shadow-lg text-danger d-flex align-items-center gap-3';
                toast.style.zIndex = '9999';
                toast.style.bottom = '24px';
                toast.style.right = '24px';
                toast.innerHTML = '<i class="fa-solid fa-circle-exclamation fs-4"></i> <div><strong>' + (isEn ? 'Review Error' : 'Không Thể Gửi Đánh Giá') + '</strong><div class="small text-secondary"></div></div>';
                toast.querySelector('.small').textContent = (err && err.message) ? err.message : (isEn ? 'Unable to submit review.' : 'Không thể kết nối máy chủ đánh giá.');
                document.body.appendChild(toast);
                setTimeout(() => { toast.remove(); }, 3500);
            })
            .finally(() => {
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.innerHTML = '<i class="fa-solid fa-paper-plane me-1"></i> <span data-i18n="detail.reviews_submit">' + (isEn ? 'Submit Review' : 'Gửi Đánh Giá Hương Vị') + '</span>';
                }
            });
        }

        // Initialize Calculation & Localized Labels
        document.addEventListener('DOMContentLoaded', syncDetailLangBadges);
    </script>
</body>

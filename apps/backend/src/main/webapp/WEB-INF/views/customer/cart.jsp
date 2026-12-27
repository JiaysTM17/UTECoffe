<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<head>
    <title>Giỏ Hàng Của Bạn - UTECoffe Specialty Roastery</title>
</head>
<body class="bg-obsidian">

    <!-- Header Banner: Compact & Elegant -->
    <div class="py-3 bg-espresso border-bottom border-gold text-center">
        <div class="container py-1">
            <span class="badge bg-gold-subtle text-gold px-3 py-1 rounded-2 small mb-2 fw-medium" style="font-size: 0.72rem;" data-i18n="cart.badge">
                <i class="fa-solid fa-bag-shopping me-1"></i> Túi Thưởng Thức Nghệ Nhân
            </span>
            <h1 class="font-serif h3 fw-bold text-primary mb-1" data-i18n="cart.title">
                Giỏ Hàng Thức Uống
            </h1>
            <p class="text-secondary mx-auto small mb-0" style="max-width: 540px; font-size: 0.84rem;" data-i18n="cart.desc">
                Mỗi thức uống được pha chế thủ công ngay khi nhận đơn để đảm bảo hương vị trọn vẹn nhất.
            </p>
        </div>
    </div>

    <!-- Main Content Container: Tightly Bounded to Prevent Stretched Elements -->
    <div class="container py-4 cart-container-compact">
        <c:choose>
            <c:when test="${not empty cart and not empty cart.items}">
                <!-- Free Shipping Progress Tracker: Compact & Neat -->
                <div class="card-luxury p-3 mb-3 bg-espresso border-gold-subtle">
                    <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
                        <span class="small fw-bold text-primary" id="freeShippingNotice" style="font-size: 0.84rem;">
                            <i class="fa-solid fa-truck-fast text-gold me-2"></i>
                            <span data-i18n="cart.freeship_notice">Đơn hàng từ 150.000₫ được MIỄN PHÍ VẬN CHUYỂN TOÀN QUỐC</span>
                        </span>
                        <span class="badge bg-gold text-obsidian fw-semibold px-3 py-1 rounded-2" id="shippingStatusBadge" style="font-size: 0.72rem;" data-i18n="cart.freeship_badge">
                            FREESHIP
                        </span>
                    </div>
                    <div class="progress" style="height: 6px; background-color: rgba(212, 175, 55, 0.18);">
                        <div class="progress-bar bg-gold" role="progressbar" id="freeShippingBar" style="width: 80%;" aria-valuenow="80" aria-valuemin="0" aria-valuemax="100"></div>
                    </div>
                </div>

                <div class="row g-3">
                    <!-- Left: Cart Items & Smart Pairing Suggestions -->
                    <div class="col-lg-8">
                        <div class="card-luxury p-3 p-md-4 mb-3">
                            <div class="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom border-gold gap-2 flex-wrap">
                                <h6 class="font-serif fw-bold text-gold mb-0" style="font-size: 0.98rem;">
                                    <span data-i18n="cart.item_list">Danh Sách Thức Uống</span> (${cart.items.size()})
                                </h6>
                                <a href="${pageContext.request.contextPath}/menu" class="btn btn-outline-gold btn-sm px-3 py-1 rounded-2" style="font-size: 0.78rem;">
                                    <i class="fa-solid fa-plus me-1"></i> <span data-i18n="cart.add_more">Chọn Thêm Món</span>
                                </a>
                            </div>

                            <div class="table-responsive">
                                <table class="table table-luxury table-cart-compact align-middle mb-0">
                                    <thead>
                                        <tr class="small text-secondary">
                                            <th data-i18n="cart.th_beverage">Thức Uống</th>
                                            <th class="d-none d-sm-table-cell" data-i18n="cart.th_unit_price">Đơn Giá</th>
                                            <th class="text-center" data-i18n="cart.th_quantity">Số Lượng</th>
                                            <th class="text-end" data-i18n="cart.th_total">Tạm Tính</th>
                                            <th style="width: 36px;"></th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        <c:forEach var="item" items="${cart.items}">
                                            <tr class="cart-item-row" data-item-id="${item.id}" data-unit-price="${item.unitPrice}">
                                                <td>
                                                    <div class="d-flex align-items-center">
                                                        <div class="flex-shrink-0 me-2 me-sm-3 position-relative" style="width: 48px; height: 48px;">
                                                            <img loading="lazy" decoding="async" src="${not empty item.product.imageUrl ? item.product.imageUrl : 'https://images.unsplash.com/photo-1541167760496-1628856ab772?auto=format&fit=crop&w=200&q=80'}" 
                                                                 class="rounded-3 border border-gold-subtle object-fit-cover shadow-sm w-100 h-100" 
                                                                 alt="${item.product.name}">
                                                        </div>
                                                        <div class="flex-grow-1 min-w-0">
                                                            <div class="cart-product-title font-serif fw-bold text-primary mb-1 product-title-text" data-slug="${item.product.slug}" style="word-break: break-word;">${item.product.name}</div>
                                                            <div class="cart-product-meta d-flex align-items-center flex-wrap gap-1">
                                                                <span class="badge bg-espresso border border-gold-subtle px-2 py-1 text-gold" style="font-size: 0.72rem; letter-spacing: 0.04em;">
                                                                    <c:choose>
                                                                        <c:when test="${not empty item.productSize and not empty item.productSize.name and item.productSize.name.toLowerCase().startsWith('size')}">
                                                                            ${item.productSize.name}
                                                                        </c:when>
                                                                        <c:when test="${not empty item.productSize and not empty item.productSize.name}">
                                                                            Size ${item.productSize.name}
                                                                        </c:when>
                                                                        <c:otherwise>
                                                                            Size M
                                                                        </c:otherwise>
                                                                    </c:choose>
                                                                </span>
                                                                <span class="text-secondary small font-monospace">${item.sugarLevel}% <span data-i18n="cart.sugar_unit">Đường</span></span>
                                                                <span class="text-gold opacity-50">•</span>
                                                                <span class="text-secondary small font-monospace">${item.iceLevel}% <span data-i18n="cart.ice_unit">Đá</span></span>
                                                            </div>
                                                            <c:if test="${not empty item.toppingNames or not empty item.note}">
                                                                <div class="text-secondary small mt-1" style="font-size: 0.72rem;">
                                                                    <c:if test="${not empty item.toppingNames}">
                                                                        <span class="text-gold"><i class="fa-solid fa-plus-circle me-1"></i><c:forEach var="tName" items="${item.toppingNames}" varStatus="tLoop">${tName}${!tLoop.last ? ', ' : ''}</c:forEach></span>
                                                                    </c:if>
                                                                    <c:if test="${not empty item.note}">
                                                                        <span class="${not empty item.toppingNames ? 'ms-2' : ''}"><i class="fa-regular fa-note-sticky text-gold me-1"></i>${item.note}</span>
                                                                    </c:if>
                                                                </div>
                                                            </c:if>
                                                        </div>
                                                    </div>
                                                </td>
                                                <td class="d-none d-sm-table-cell font-monospace text-secondary text-nowrap product-price-val" data-raw-price="${item.unitPrice}" data-vnd="${item.unitPrice}" style="font-size: 0.88rem; white-space: nowrap !important;">
                                                    <fmt:formatNumber value="${item.unitPrice}" pattern="#,##0"/>₫
                                                </td>
                                                <td class="text-center">
                                                    <div class="input-group input-group-sm mx-auto" style="width: 92px;">
                                                        <button class="btn btn-outline-gold px-2 btn-qty-minus" type="button" aria-label="Decrease quantity"><i class="fa-solid fa-minus fa-2xs"></i></button>
                                                        <input type="text" class="form-control form-control-luxury text-center font-monospace fw-bold item-qty-input px-1" style="font-size: 0.84rem; min-height: 32px; height: 32px;" value="${item.quantity}" readonly>
                                                        <button class="btn btn-outline-gold px-2 btn-qty-plus" type="button" aria-label="Increase quantity"><i class="fa-solid fa-plus fa-2xs"></i></button>
                                                    </div>
                                                </td>
                                                <td class="text-end fw-bold text-gold font-monospace item-subtotal-cell text-nowrap product-price-val" data-raw-price="${item.subtotal}" data-vnd="${item.subtotal}" style="font-size: 0.92rem; white-space: nowrap !important;">
                                                    <fmt:formatNumber value="${item.subtotal}" pattern="#,##0"/>₫
                                                </td>
                                                <td class="text-end">
                                                    <form action="${pageContext.request.contextPath}/cart/remove/${item.id}" method="post" class="d-inline">
                                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                        <button type="submit" class="btn btn-sm btn-outline-danger border-0 rounded-circle p-2 text-secondary hover-danger" title="Xóa món" data-i18n-title="cart.remove_item" aria-label="Remove item">
                                                            <i class="fa-regular fa-trash-can fa-sm"></i>
                                                        </button>
                                                    </form>
                                                </td>
                                            </tr>
                                        </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </div>

                        <!-- Recommendations: Compact Shelf -->
                        <c:if test="${not empty cart.pairingRecommendations}">
                            <div class="cart-rec-shelf p-3 mb-3">
                                <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
                                    <h6 class="font-serif fw-bold text-gold mb-0 d-flex align-items-center gap-2" style="font-size: 0.9rem;">
                                        <i class="fa-solid fa-wand-magic-sparkles text-gold"></i> <span data-i18n="cart.pairing_title">Gợi Ý Món Dùng Kèm Hoàn Hảo</span>
                                    </h6>
                                    <span class="badge bg-gold-subtle text-gold font-accent" style="font-size: 0.7rem;" data-i18n="cart.pairing_sub">
                                        Phổ biến cùng đơn hàng
                                    </span>
                                </div>
                                <div class="row g-2">
                                    <c:forEach var="rec" items="${cart.pairingRecommendations}">
                                        <div class="col-sm-4">
                                            <div class="cart-rec-item p-2 h-100 d-flex flex-column justify-content-between">
                                                <div class="d-flex align-items-center gap-2 mb-2">
                                                    <img loading="lazy" decoding="async" src="${not empty rec.targetImageUrl ? rec.targetImageUrl : 'https://images.unsplash.com/photo-1541167760496-1628856ab772?auto=format&fit=crop&w=200&q=80'}" 
                                                         class="rounded-2 border border-gold-subtle object-fit-cover flex-shrink-0" 
                                                         style="width: 44px; height: 44px;" 
                                                         alt="${rec.targetProductName}">
                                                    <div class="min-w-0 flex-grow-1">
                                                        <div class="text-primary fw-bold lh-sm product-title-text" data-slug="${rec.targetProductSlug}" title="${rec.targetProductName}" style="font-size: 0.84rem; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; min-height: 2.1em;">
                                                            ${rec.targetProductName}
                                                        </div>
                                                        <div class="price-gold font-monospace fw-bold mt-1 product-price-val" data-raw-price="${rec.targetPrice}" data-vnd="${rec.targetPrice}" style="font-size: 0.82rem;">
                                                            <fmt:formatNumber value="${rec.targetPrice}" pattern="#,##0"/>₫
                                                        </div>
                                                    </div>
                                                </div>
                                                <button type="button" class="btn btn-outline-gold btn-sm w-100 py-1 rounded-pill font-accent d-flex align-items-center justify-content-center gap-1" style="font-size: 0.75rem;" onclick="quickAddPairing(${rec.targetProductId})">
                                                    <i class="fa-solid fa-plus fa-xs"></i> <span data-i18n="cart.pairing_add">Thêm Nhanh</span>
                                                </button>
                                            </div>
                                        </div>
                                    </c:forEach>
                                </div>
                            </div>
                        </c:if>
                    </div>

                    <!-- Right: Order Summary & Voucher Promo Box (Compact & Balanced) -->
                    <div class="col-lg-4">
                        <div class="card-luxury p-3 p-md-4 sticky-top" style="top: 85px;">
                            <h6 class="font-serif fw-bold text-primary mb-3 border-bottom border-gold pb-2 d-flex align-items-center gap-2" style="font-size: 0.98rem;">
                                <i class="fa-solid fa-receipt text-gold"></i><span data-i18n="cart.order_summary">Tóm Tắt Đơn Hàng</span>
                            </h6>
                            
                            <!-- Voucher Promo Input -->
                            <div class="mb-3">
                                <label class="form-label small text-gold fw-bold mb-1" style="font-size: 0.78rem;" data-i18n="cart.voucher_label">Mã Ưu Đãi / Voucher:</label>
                                <div class="input-group input-group-sm">
                                    <input type="text" id="voucherCodeInput" class="form-control form-control-luxury font-monospace text-uppercase" placeholder="VD: DIAMOND15, FREESHIP" data-i18n-placeholder="cart.voucher_placeholder" value="${cart.couponCode}" style="font-size: 0.82rem; min-height: 38px;">
                                    <button class="btn btn-outline-gold px-3 font-accent fw-bold" type="button" id="applyVoucherBtn" style="font-size: 0.8rem;">
                                        <span data-i18n="cart.voucher_apply">Áp Dụng</span>
                                    </button>
                                </div>
                                <div class="d-flex flex-wrap gap-1 mt-2">
                                    <c:if test="${isNewUser}">
                                        <button type="button" class="badge bg-espresso border border-gold-subtle text-gold py-1 px-2 cursor-pointer voucher-quick-pill" style="font-size: 0.7rem;" onclick="quickApplyVoucher('UTE2026')">
                                            <i class="fa-solid fa-gift me-1"></i> UTE2026 (-20%)
                                        </button>
                                    </c:if>
                                    <c:if test="${not hasFreeshipInWallet}">
                                        <button type="button" class="badge bg-espresso border border-gold-subtle text-gold py-1 px-2 cursor-pointer voucher-quick-pill" style="font-size: 0.7rem;" onclick="quickApplyVoucher('FREESHIP')">
                                            <i class="fa-solid fa-truck-fast me-1"></i> FREESHIP
                                        </button>
                                    </c:if>
                                    <c:forEach var="uc" items="${userCoupons}">
                                        <button type="button" class="badge bg-espresso border border-gold-subtle text-gold py-1 px-2 cursor-pointer voucher-quick-pill" style="font-size: 0.7rem;" onclick="quickApplyVoucher('${uc.coupon.code}')" title="${uc.coupon.title}">
                                            <i class="fa-solid fa-gem me-1"></i> ${uc.coupon.code} <c:if test="${uc.coupon.discountType == 'PERCENTAGE'}">(-${uc.coupon.discountValue}%)</c:if>
                                        </button>
                                    </c:forEach>
                                </div>

                                <!-- Open Voucher Wallet Modal Button -->
                                <button type="button" class="btn btn-outline-gold btn-sm w-100 mt-2 d-flex align-items-center justify-content-between py-1 px-3" data-bs-toggle="modal" data-bs-target="#userVoucherModal" style="font-size: 0.78rem;">
                                    <span class="fw-semibold">
                                        <i class="fa-solid fa-ticket text-gold me-1"></i> <span data-i18n="cart.voucher_wallet">Ví Voucher Của Bạn</span>
                                        <c:if test="${not empty userCoupons}">
                                            <span class="badge bg-gold text-obsidian ms-1 font-monospace">${fn:length(userCoupons)}</span>
                                        </c:if>
                                    </span>
                                    <span class="text-gold" style="font-size: 0.74rem;"><span data-i18n="cart.voucher_pick">Chọn mã</span> <i class="fa-solid fa-chevron-right ms-1"></i></span>
                                </button>

                                <div id="voucherFeedback" class="small mt-2 d-flex justify-content-between align-items-center gap-2 text-success ${not empty cart.couponCode ? '' : 'd-none'}" style="font-size: 0.78rem;">
                                    <span><i class="fa-solid fa-circle-check me-1"></i> <span id="voucherFeedbackText">${not empty cart.couponCode ? 'Đã áp dụng mã: '.concat(cart.couponCode) : ''}</span></span>
                                    <button type="button" id="clearVoucherBtn" class="btn btn-link btn-sm text-danger p-0 text-decoration-none ${not empty cart.couponCode ? '' : 'd-none'}" style="font-size: 0.74rem;">Bỏ mã</button>
                                </div>
                            </div>

                            <!-- Cost Breakdown -->
                            <div class="d-flex justify-content-between mb-2 small text-secondary" style="font-size: 0.84rem;">
                                <span data-i18n="cart.subtotal_label">Tổng tiền món:</span>
                                <span class="text-primary fw-bold font-monospace product-price-val" id="cartSubtotalText" data-raw-price="${cart.totalAmount}" data-vnd="${cart.totalAmount}">
                                    <fmt:formatNumber value="${cart.totalAmount}" pattern="#,##0"/>₫
                                </span>
                            </div>
                            <div class="d-flex justify-content-between mb-2 small text-secondary" style="font-size: 0.84rem;">
                                <span data-i18n="cart.shipping_label">Phí vận chuyển:</span>
                                <c:choose>
                                    <c:when test="${cart.shippingFee == 0}">
                                        <span class="text-success fw-bold" id="cartShippingText" data-raw-shipping="0" data-i18n="cart.free_text">Miễn Phí</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="text-primary fw-bold font-monospace product-price-val" id="cartShippingText" data-raw-shipping="${cart.shippingFee}" data-raw-price="${cart.shippingFee}" data-vnd="${cart.shippingFee}">
                                            <fmt:formatNumber value="${cart.shippingFee}" pattern="#,##0"/>₫
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <div class="d-flex justify-content-between mb-2 small text-secondary" style="font-size: 0.84rem;">
                                <span data-i18n="cart.discount_label">Giảm giá voucher:</span>
                                <span class="text-gold fw-bold font-monospace" id="cartDiscountText" data-raw-discount="${not empty cart.discountAmount ? cart.discountAmount : 0}">-<fmt:formatNumber value="${not empty cart.discountAmount ? cart.discountAmount : 0}" pattern="#,##0"/>₫</span>
                            </div>

                            <hr class="border-gold-subtle my-2">
                            <div class="d-flex justify-content-between align-items-center mb-3">
                                <span class="fw-bold" style="font-size: 0.94rem;" data-i18n="cart.final_total_label">Thành Tiền:</span>
                                <span class="price-gold fs-4 fw-bold product-price-val" id="cartFinalTotalText" data-raw-price="${cart.finalAmount}" data-vnd="${cart.finalAmount}">
                                    <fmt:formatNumber value="${cart.finalAmount}" pattern="#,##0"/>₫
                                </span>
                            </div>

                            <a href="${pageContext.request.contextPath}/cart/checkout" class="btn btn-gold w-100 py-3 fw-semibold fs-6">
                                <i class="fa-solid fa-credit-card me-2"></i> <span data-i18n="cart.btn_checkout">Tiến Hành Thanh Toán</span>
                            </a>

                            <div class="text-center mt-3">
                                <span class="text-secondary" style="font-size: 0.74rem;">
                                    <i class="fa-solid fa-shield-halved text-gold me-1"></i> <span data-i18n="cart.ssl_notice">Thanh toán bảo mật SSL 256-bit</span>
                                </span>
                            </div>
                        </div>
                    </div>
                </div>
            </c:when>
            <c:otherwise>
                <div class="text-center py-4">
                    <div class="card-luxury p-4 mx-auto" style="max-width: 480px;">
                        <div class="mb-3">
                            <i class="fa-solid fa-bag-shopping text-gold display-3 opacity-50"></i>
                        </div>
                        <h4 class="font-serif fw-bold text-primary mb-2" data-i18n="cart.empty_title">Giỏ Hàng Của Bạn Đang Trống</h4>
                        <p class="text-secondary small mb-3" style="font-size: 0.82rem;" data-i18n="cart.empty_desc">
                            Hãy khám phá thực đơn cà phê rang mộc thủ công và trà hoa tinh tuyển của UTECoffe để chọn cho mình thức uống ưng ý.
                        </p>
                        <a href="${pageContext.request.contextPath}/menu" class="btn btn-gold px-4 py-2 fw-semibold" style="font-size: 0.85rem;">
                            <i class="fa-solid fa-arrow-right me-1"></i> <span data-i18n="cart.empty_btn">Khám Phá Thực Đơn Ngay</span>
                        </a>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <!-- Interactive Dynamic Cart Engine with Algorithmic Voucher & Free Shipping Progress -->
    <script>
        document.addEventListener('DOMContentLoaded', function () {
            const voucherInput = document.getElementById('voucherCodeInput');
            const applyVoucherBtn = document.getElementById('applyVoucherBtn');
            const voucherFeedback = document.getElementById('voucherFeedback');
            const voucherFeedbackText = document.getElementById('voucherFeedbackText');
            const discountText = document.getElementById('cartDiscountText');
            const subtotalText = document.getElementById('cartSubtotalText');
            const shippingText = document.getElementById('cartShippingText');
            const finalTotalText = document.getElementById('cartFinalTotalText');
            const freeShippingBar = document.getElementById('freeShippingBar');
            const freeShippingNotice = document.getElementById('freeShippingNotice');
            const shippingStatusBadge = document.getElementById('shippingStatusBadge');

            function isEnLang() {
                return localStorage.getItem('utecoffe_lang') === 'en';
            }

            function formatCurrency(val) {
                const v = Number(val) || 0;
                if (isEnLang()) {
                    return '$' + (v / 24500).toFixed(2);
                }
                return Math.round(v).toLocaleString('vi-VN') + '₫';
            }

            function syncShippingText(shippingFee) {
                if (!shippingText) return;
                const ship = Number(shippingFee || 0);
                const isEn = isEnLang();
                if (ship <= 0) {
                    shippingText.className = 'text-success fw-bold';
                    shippingText.textContent = isEn ? 'Free' : 'Miễn Phí';
                } else {
                    shippingText.className = 'text-primary fw-bold font-monospace product-price-val';
                    shippingText.setAttribute('data-vnd', ship);
                    shippingText.setAttribute('data-raw-price', ship);
                    shippingText.textContent = formatCurrency(ship);
                }
            }

            function updateFreeShippingProgress(subtotal, shippingFeeOverride) {
                const threshold = 150000;
                const percent = Math.min(100, Math.round((subtotal / threshold) * 100));
                const isEn = isEnLang();
                if (freeShippingBar) {
                    freeShippingBar.style.width = percent + '%';
                    freeShippingBar.setAttribute('aria-valuenow', percent);
                }
                if (freeShippingNotice) {
                    if (subtotal >= threshold) {
                        freeShippingNotice.innerHTML = isEn
                            ? '<i class="fa-solid fa-circle-check text-success me-2"></i>Your order qualifies for <strong>FREE NATIONWIDE SHIPPING!</strong>'
                            : '<i class="fa-solid fa-circle-check text-success me-2"></i>Đơn hàng đã đủ điều kiện <strong>MIỄN PHÍ VẬN CHUYỂN TOÀN QUỐC!</strong>';
                        if (shippingStatusBadge) {
                            shippingStatusBadge.className = 'badge bg-success text-white fw-bold font-monospace px-3 py-1 rounded-2';
                            shippingStatusBadge.textContent = isEn ? 'FREESHIP UNLOCKED' : 'FREESHIP ĐẠT';
                        }
                        syncShippingText(0);
                    } else {
                        const remaining = threshold - subtotal;
                        freeShippingNotice.innerHTML = isEn
                            ? '<i class="fa-solid fa-truck-fast text-gold me-2"></i>Add <strong>' + formatCurrency(remaining) + '</strong> more for <strong>FREE SHIPPING!</strong>'
                            : '<i class="fa-solid fa-truck-fast text-gold me-2"></i>Mua thêm <strong>' + formatCurrency(remaining) + '</strong> để được <strong>MIỄN PHÍ VẬN CHUYỂN!</strong>';
                        if (shippingStatusBadge) {
                            shippingStatusBadge.className = 'badge bg-gold text-obsidian fw-bold font-monospace px-3 py-1 rounded-2';
                            shippingStatusBadge.textContent = percent + '%';
                        }
                        if (shippingFeeOverride !== undefined) {
                            syncShippingText(shippingFeeOverride);
                        }
                    }
                }
            }

            // Initial calculation
            let latestSubtotal = parseFloat(subtotalText ? subtotalText.getAttribute('data-vnd') : 0) || 0;
            const initialShipAttr = shippingText ? parseFloat(shippingText.getAttribute('data-raw-shipping') || '0') : 0;
            updateFreeShippingProgress(latestSubtotal, initialShipAttr);

            window.addEventListener('utecoffe:langchange', function () {
                const sub = parseFloat(subtotalText ? subtotalText.getAttribute('data-vnd') : 0) || latestSubtotal;
                updateFreeShippingProgress(sub);
                const disc = parseFloat(discountText ? discountText.getAttribute('data-raw-discount') : 0) || 0;
                if (discountText) discountText.textContent = '-' + formatCurrency(disc);
            });

            // Each update returns totals for the entire cart. Serialize updates across rows.
            let quantityPending = false;
            function refreshQuantityButtons() {
                document.querySelectorAll('.cart-item-row').forEach(item => {
                    const value = Number(item.querySelector('.item-qty-input')?.value);
                    const plus = item.querySelector('.btn-qty-plus');
                    const minus = item.querySelector('.btn-qty-minus');
                    if (plus) plus.disabled = quantityPending || value >= 50;
                    if (minus) minus.disabled = quantityPending;
                });
            }
            refreshQuantityButtons();
            document.querySelectorAll('.cart-item-row').forEach(row => {
                const itemId = row.getAttribute('data-item-id');
                const unitPrice = parseFloat(row.getAttribute('data-unit-price')) || 0;
                const qtyInput = row.querySelector('.item-qty-input');
                const subtotalCell = row.querySelector('.item-subtotal-cell');
                const btnPlus = row.querySelector('.btn-qty-plus');
                const btnMinus = row.querySelector('.btn-qty-minus');

                function updateItemQuantity(newQty) {
                    if (quantityPending || newQty > 50 || newQty < 0) return;
                    quantityPending = true;
                    refreshQuantityButtons();
                    const formData = new URLSearchParams();
                    formData.append('itemId', itemId);
                    formData.append('quantity', newQty);

                    const reqFetch = window.uteFetchWithTimeout || fetch;
                    reqFetch('${pageContext.request.contextPath}/cart/update', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-TOKEN': '${_csrf.token}'
                        },
                        body: formData.toString()
                    }, 10000)
                    .then(res => {
                        if (!res.ok) throw new Error('HTTP ' + res.status);
                        return res.json();
                    })
                    .then(data => {
                        if (data.success) {
                            if (newQty <= 0) {
                                row.remove();
                                if (document.querySelectorAll('.cart-item-row').length === 0) {
                                    window.location.reload();
                                }
                            } else {
                                if (qtyInput) qtyInput.value = newQty;
                                if (subtotalCell) {
                                    const sub = unitPrice * newQty;
                                    subtotalCell.setAttribute('data-vnd', sub);
                                    subtotalCell.setAttribute('data-raw-price', sub);
                                    subtotalCell.textContent = formatCurrency(sub);
                                }
                            }
                            latestSubtotal = data.totalAmount;
                            if (subtotalText) {
                                subtotalText.setAttribute('data-vnd', data.totalAmount);
                                subtotalText.setAttribute('data-raw-price', data.totalAmount);
                                subtotalText.textContent = formatCurrency(data.totalAmount);
                            }
                            if (discountText && data.discountAmount !== undefined) {
                                discountText.setAttribute('data-raw-discount', data.discountAmount || 0);
                                discountText.textContent = '-' + formatCurrency(data.discountAmount);
                            }
                            if (finalTotalText) {
                                finalTotalText.setAttribute('data-vnd', data.finalAmount);
                                finalTotalText.setAttribute('data-raw-price', data.finalAmount);
                                finalTotalText.textContent = formatCurrency(data.finalAmount);
                            }
                            updateFreeShippingProgress(data.totalAmount, data.shippingFee);
                            if (voucherFeedback && voucherFeedback.classList.contains('text-danger')) {
                                voucherFeedback.classList.add('d-none');
                            }
                        }
                    })
                    .catch(() => {
                        window.alert('Không thể xác nhận số lượng. Vui lòng tải lại giỏ hàng.');
                    })
                    .finally(() => {
                        quantityPending = false;
                        refreshQuantityButtons();
                    });
                }

                if (btnPlus) {
                    btnPlus.addEventListener('click', function () {
                        const curQty = parseInt(qtyInput ? qtyInput.value : 1) || 1;
                        updateItemQuantity(curQty + 1);
                    });
                }

                if (btnMinus) {
                    btnMinus.addEventListener('click', function () {
                        const curQty = parseInt(qtyInput ? qtyInput.value : 1) || 1;
                        if (curQty > 1) {
                            updateItemQuantity(curQty - 1);
                        } else if (confirm('Bạn có muốn xóa thức uống này khỏi giỏ hàng?')) {
                            updateItemQuantity(0);
                        }
                    });
                }
            });

            // Voucher Application with Knapsack Optimization Feedback
            const clearVoucherBtn = document.getElementById('clearVoucherBtn');
            if (clearVoucherBtn) {
                clearVoucherBtn.addEventListener('click', function () {
                    fetch('${pageContext.request.contextPath}/cart/clear-voucher', {
                        method: 'POST',
                        headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
                    })
                    .then(res => res.json())
                    .then(data => {
                        if (voucherInput) voucherInput.value = '';
                        if (voucherFeedback) voucherFeedback.classList.add('d-none');
                        clearVoucherBtn.classList.add('d-none');
                        if (discountText) {
                            discountText.setAttribute('data-raw-discount', 0);
                            discountText.textContent = '-' + formatCurrency(0);
                        }
                        if (finalTotalText && data.finalAmount !== undefined) {
                            finalTotalText.setAttribute('data-vnd', data.finalAmount);
                            finalTotalText.setAttribute('data-raw-price', data.finalAmount);
                            finalTotalText.textContent = formatCurrency(data.finalAmount);
                        }
                        if (data.shippingFee !== undefined) {
                            syncShippingText(data.shippingFee);
                        }
                    });
                });
            }

            if (applyVoucherBtn && voucherInput) {
                applyVoucherBtn.addEventListener('click', function () {
                    const code = voucherInput.value.trim().toUpperCase();
                    if (!code) return;

                    const formData = new URLSearchParams();
                    formData.append('code', code);

                    fetch('${pageContext.request.contextPath}/cart/apply-voucher', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-TOKEN': '${_csrf.token}'
                        },
                        body: formData.toString()
                    })
                    .then(res => res.json())
                    .then(data => {
                        if (data.success) {
                            voucherFeedback.className = 'small mt-2 d-flex justify-content-between align-items-center gap-2 text-success';
                            const isEn = isEnLang();
                            if (code === 'UTE2026') {
                                voucherFeedbackText.textContent = isEn
                                    ? ('Code UTE2026: 20% off (Saved ' + formatCurrency(data.discountAmount) + ')!')
                                    : ('Mã UTE2026: Giảm 20% (Tiết kiệm ' + formatCurrency(data.discountAmount) + ')!');
                            } else if (code === 'FREESHIP') {
                                voucherFeedbackText.textContent = isEn
                                    ? 'Code FREESHIP: Free nationwide shipping applied!'
                                    : 'Mã FREESHIP: Miễn phí vận chuyển toàn quốc!';
                            } else {
                                voucherFeedbackText.textContent = data.message || (isEn ? 'Applied code ' + code : 'Đã áp dụng mã ' + code);
                            }
                            voucherFeedback.classList.remove('d-none');
                            if (clearVoucherBtn) clearVoucherBtn.classList.remove('d-none');

                            if (discountText) {
                                discountText.setAttribute('data-raw-discount', data.discountAmount || 0);
                                discountText.textContent = '-' + formatCurrency(data.discountAmount);
                            }
                            if (finalTotalText) {
                                finalTotalText.setAttribute('data-vnd', data.finalAmount);
                                finalTotalText.setAttribute('data-raw-price', data.finalAmount);
                                finalTotalText.textContent = formatCurrency(data.finalAmount);
                            }
                            syncShippingText(data.shippingFee);
                        } else {
                            voucherFeedback.className = 'small mt-2 d-flex justify-content-between align-items-center gap-2 text-danger';
                            voucherFeedbackText.textContent = data.message || (isEnLang() ? 'Invalid or ineligible voucher code.' : 'Mã ưu đãi không hợp lệ.');
                            voucherFeedback.classList.remove('d-none');
                        }
                    })
                    .catch(() => {
                        voucherFeedback.className = 'small mt-1 text-danger';
                        voucherFeedbackText.textContent = 'Không thể kết nối máy chủ để kiểm tra voucher.';
                        voucherFeedback.classList.remove('d-none');
                    });
                });
            }
        });

        function quickApplyVoucher(code) {
            const input = document.getElementById('voucherCodeInput');
            if (input) {
                input.value = code;
                const btn = document.getElementById('applyVoucherBtn');
                if (btn) btn.click();
            }
        }

        function quickAddPairing(productId) {
            const formData = new URLSearchParams();
            formData.append('productId', productId);
            formData.append('size', 'M');
            formData.append('sugar', '100');
            formData.append('ice', '100');
            formData.append('quantity', '1');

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
            .then(res => res.json())
            .then(data => {
                if (data.success) {
                    window.location.reload();
                }
            })
            .catch(e => console.warn('Quick add error:', e));
        }
    </script>
    <!-- Voucher Wallet Modal -->
    <div class="modal fade" id="userVoucherModal" tabindex="-1" aria-labelledby="userVoucherModalLabel" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered modal-lg modal-dialog-scrollable">
            <div class="modal-content bg-espresso border-gold shadow-lg">
                <div class="modal-header border-bottom border-gold pb-2">
                    <h5 class="modal-title font-serif fw-bold text-gold fs-5" id="userVoucherModalLabel">
                        <i class="fa-solid fa-wallet me-2"></i><span data-i18n="cart.voucher_wallet">Ví Voucher Ưu Đãi Của Bạn</span>
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body p-3 p-md-4">
                    <!-- Search input inside modal -->
                    <div class="input-group input-group-sm mb-3">
                        <span class="input-group-text bg-espresso border-gold text-gold"><i class="fa-solid fa-magnifying-glass"></i></span>
                        <input type="text" id="voucherModalSearch" class="form-control form-control-luxury" placeholder="Tìm voucher theo tên, mã hoặc ưu đãi..." style="min-height: 38px;" onkeyup="filterVoucherModal()">
                    </div>

                    <div class="row g-3" id="voucherModalList">
                        <c:choose>
                            <c:when test="${not empty userCoupons}">
                                <c:forEach var="uc" items="${userCoupons}">
                                    <div class="col-md-6 voucher-modal-item" data-code="${uc.coupon.code}" data-title="${uc.coupon.title}" data-desc="${uc.coupon.description}">
                                        <div class="p-3 bg-espresso rounded-3 border border-gold-subtle d-flex flex-column justify-content-between h-100">
                                            <div>
                                                <div class="d-flex justify-content-between align-items-center mb-2">
                                                    <span class="badge bg-gold text-obsidian fw-bold font-monospace px-3 py-1" style="font-size: 0.82rem;">${uc.coupon.code}</span>
                                                    <span class="badge bg-espresso border border-gold-subtle text-gold small" style="font-size: 0.72rem;">HSD: 31/12/2026</span>
                                                </div>
                                                <div class="fw-bold text-primary small mb-1" style="font-size: 0.88rem;">${uc.coupon.title}</div>
                                                <div class="text-secondary small mb-2" style="font-size: 0.78rem; line-height: 1.4;">${uc.coupon.description}</div>
                                            </div>
                                            <div class="d-flex justify-content-between align-items-center pt-2 border-top border-secondary border-opacity-25 mt-2">
                                                <span class="text-gold fw-bold font-monospace small">
                                                    <c:choose>
                                                        <c:when test="${fn:startsWith(uc.coupon.code, 'FREESHIP')}">
                                                            Miễn Phí Vận Chuyển (tới 15.000₫)
                                                        </c:when>
                                                        <c:when test="${uc.coupon.discountType == 'PERCENTAGE'}">
                                                            Giảm ${uc.coupon.discountValue}%
                                                        </c:when>
                                                        <c:when test="${uc.coupon.discountValue > 0}">
                                                            Giảm <fmt:formatNumber value="${uc.coupon.discountValue}" pattern="#,##0"/> VNĐ
                                                        </c:when>
                                                        <c:otherwise>
                                                            Đặc Quyền Hội Viên
                                                        </c:otherwise>
                                                    </c:choose>
                                                </span>
                                                <button type="button" class="btn btn-gold btn-sm px-3 fw-semibold" onclick="applyVoucherFromModal('${uc.coupon.code}')">
                                                    Áp Dụng
                                                </button>
                                            </div>
                                        </div>
                                    </div>
                                </c:forEach>
                            </c:when>
                            <c:otherwise>
                                <div class="col-12 text-center py-4 text-secondary small">
                                    <i class="fa-solid fa-ticket text-gold fs-2 mb-2 d-block opacity-50"></i>
                                    Bạn chưa có voucher nào trong ví cá nhân. Hãy tham gia tích điểm cùng <strong>UTEClub</strong> để nhận voucher nhé!
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script>
        function applyVoucherFromModal(code) {
            const modalEl = document.getElementById('userVoucherModal');
            if (modalEl) {
                const modal = bootstrap.Modal.getInstance(modalEl);
                if (modal) modal.hide();
            }
            quickApplyVoucher(code);
        }

        function filterVoucherModal() {
            const query = (document.getElementById('voucherModalSearch')?.value || '').toLowerCase().trim();
            const items = document.querySelectorAll('.voucher-modal-item');
            items.forEach(it => {
                const code = (it.getAttribute('data-code') || '').toLowerCase();
                const title = (it.getAttribute('data-title') || '').toLowerCase();
                const desc = (it.getAttribute('data-desc') || '').toLowerCase();
                if (!query || code.includes(query) || title.includes(query) || desc.includes(query)) {
                    it.style.display = '';
                } else {
                    it.style.display = 'none';
                }
            });
        }

        document.addEventListener('DOMContentLoaded', function () {
            const voucherModal = document.getElementById('userVoucherModal');
            if (voucherModal) {
                voucherModal.addEventListener('show.bs.modal', function () {
                    const modalSearch = document.getElementById('voucherModalSearch');
                    if (modalSearch) {
                        modalSearch.value = '';
                        filterVoucherModal();
                    }
                });
            }
        });
    </script>
</body>

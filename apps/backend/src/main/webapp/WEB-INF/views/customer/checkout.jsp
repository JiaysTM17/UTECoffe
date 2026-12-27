<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Thanh Toán Đơn Hàng - UTECoffe Specialty Roastery</title>
</head>
<body class="bg-obsidian">

    <!-- Header Banner: Compact & Balanced -->
    <div class="py-3 bg-espresso border-bottom border-gold text-center">
        <div class="container py-1">
            <span class="badge bg-gold-subtle text-gold px-3 py-1 rounded-2 small mb-2 fw-medium" style="font-size: 0.72rem;" data-i18n="checkout.badge">
                <i class="fa-solid fa-lock me-1"></i> Bảo Mật &amp; Chính Xác
            </span>
            <h1 class="font-serif h3 fw-bold text-primary mb-1" data-i18n="checkout.title">
                Xác Nhận Đơn Hàng
            </h1>
            <p class="text-secondary mx-auto small mb-0" style="max-width: 540px; font-size: 0.84rem;" data-i18n="checkout.desc">
                Quý khách vui lòng kiểm tra kỹ thông tin nhận hàng và phương thức thanh toán trước khi hoàn tất.
            </p>
        </div>
    </div>

    <!-- Main Container: Centered & Bounded to Prevent Stretched/Drifting Layout on Wide Screens -->
    <div class="container py-4" style="max-width: 1140px; margin: 0 auto;">
        <form action="${pageContext.request.contextPath}/checkout/place-order" method="post" id="checkoutForm">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            
            <div class="row g-3">
                <!-- Left Column: Shipping Info & Payment Gateways -->
                <div class="col-lg-7">
                    <!-- Method Selector -->
                    <div class="card-luxury p-3 p-md-4 mb-3">
                        <h6 class="font-serif fw-bold text-primary mb-3 border-bottom border-gold pb-2 d-flex align-items-center gap-2" style="font-size: 0.98rem;">
                            <i class="fa-solid fa-truck-fast text-gold"></i><span data-i18n="checkout.step1">1. Phương Thức Nhận Thức Uống</span>
                        </h6>

                        <div class="row g-2 mb-3">
                            <div class="col-sm-6">
                                <input type="radio" class="btn-check" name="orderType" id="typeDelivery" value="DELIVERY" checked>
                                <label class="delivery-option-btn py-2 px-2" for="typeDelivery">
                                    <i class="fa-solid fa-motorcycle fs-4 mb-1 text-gold"></i>
                                    <span class="fw-bold font-accent d-block text-gold" style="font-size: 0.88rem;" data-i18n="checkout.delivery">GIAO TẬN NƠI</span>
                                    <small class="text-secondary d-block mt-1" style="font-size: 0.72rem;" data-i18n="checkout.delivery_hint">Siêu tốc 20 - 35 phút</small>
                                </label>
                            </div>
                            <div class="col-sm-6">
                                <input type="radio" class="btn-check" name="orderType" id="typeTakeaway" value="TAKE_AWAY">
                                <label class="delivery-option-btn py-2 px-2" for="typeTakeaway">
                                    <i class="fa-solid fa-store fs-4 mb-1 text-gold"></i>
                                    <span class="fw-bold font-accent d-block text-gold" style="font-size: 0.88rem;" data-i18n="checkout.takeaway">LẤY TẠI QUÁN</span>
                                    <small class="text-secondary d-block mt-1" style="font-size: 0.72rem;" data-i18n="checkout.takeaway_hint">Chuẩn bị sẵn không chờ</small>
                                </label>
                            </div>
                        </div>

                        <!-- Store Branch Selection with Geolocation Detection -->
                        <div class="mb-3">
                            <div class="d-flex justify-content-between align-items-center mb-1 gap-2 flex-wrap">
                                <label class="form-label small text-gold fw-bold mb-0" style="font-size: 0.78rem;" data-i18n="checkout.store_label">Chi Nhánh Chế Biến Thức Uống:</label>
                                <button type="button" class="btn btn-outline-gold btn-sm py-0 px-2 rounded-pill font-accent" style="font-size: 0.7rem;" onclick="detectNearestStore()">
                                    <i class="fa-solid fa-location-crosshairs text-gold me-1"></i> <span data-i18n="checkout.gps_btn">Định Vị Gần Nhất</span>
                                </button>
                            </div>
                            <select class="form-select form-control-luxury" name="storeId" id="storeSelect" style="font-size: 0.84rem;" required>
                                <c:forEach var="st" items="${stores}">
                                    <option value="${st.id}">${st.name} — ${st.address}</option>
                                </c:forEach>
                            </select>
                            <div id="nearestStoreNotice" class="small text-gold mt-1 d-none" style="font-size: 0.75rem;">
                                <i class="fa-solid fa-circle-check me-1 text-success"></i> <span id="nearestStoreText"></span>
                            </div>
                            <input type="hidden" name="idempotencyKey" id="idempotencyKeyInput" value="">
                        </div>

                        <!-- Recipient Name & Phone -->
                        <div class="row g-2 mb-3">
                            <div class="col-md-6">
                                <label class="form-label small text-gold fw-bold mb-1" style="font-size: 0.78rem;" data-i18n="checkout.name_label">Họ và Tên Quý Khách:</label>
                                <input type="text" class="form-control form-control-luxury" style="font-size: 0.84rem;" name="recipientName" autocomplete="shipping name" value="${not empty currentUser ? currentUser.fullName : ''}" placeholder="Ví dụ: Nguyễn Văn An" data-i18n-placeholder="checkout.placeholder_name" required>
                            </div>
                            <div class="col-md-6">
                                <label class="form-label small text-gold fw-bold mb-1" style="font-size: 0.78rem;" data-i18n="checkout.phone_label">Số Điện Thoại Nhận Hàng:</label>
                                <input type="tel" class="form-control form-control-luxury" style="font-size: 0.84rem;" name="recipientPhone" autocomplete="shipping tel" value="${not empty currentUser ? currentUser.phoneNumber : ''}" placeholder="Ví dụ: 0901234567" data-i18n-placeholder="checkout.placeholder_phone" required>
                            </div>
                        </div>

                        <!-- Delivery Address Group -->
                        <div class="mb-3" id="deliveryAddressGroup">
                            <label class="form-label small text-gold fw-bold mb-1" style="font-size: 0.78rem;" data-i18n="checkout.addr_label">Địa Chỉ Giao Tận Tay:</label>
                            <input type="text" class="form-control form-control-luxury" style="font-size: 0.84rem;" name="deliveryAddress" autocomplete="shipping street-address" placeholder="Số nhà, tên đường, phường/xã, quận/huyện..." data-i18n-placeholder="checkout.placeholder_addr">
                            <small class="text-secondary" style="font-size: 0.72rem;">
                                <i class="fa-solid fa-circle-info text-gold me-1"></i> <span data-i18n="checkout.shipper_hint">Shipper sẽ gọi điện trước khi giao 5 - 10 phút.</span>
                            </small>
                        </div>

                        <!-- Notes for Barista -->
                        <div>
                            <label class="form-label small text-gold fw-bold mb-1" style="font-size: 0.78rem;" data-i18n="checkout.note_label">Ghi Chú Cho Barista / Shipper:</label>
                            <textarea class="form-control form-control-luxury" style="font-size: 0.84rem;" name="note" rows="2" placeholder="Ví dụ: Giao lên lầu 3, để đá riêng, ít ngọt..." data-i18n-placeholder="checkout.placeholder_note"></textarea>
                        </div>
                    </div>

                    <!-- Payment Gateways Selection: Spacious & High-End -->
                    <div class="card-luxury p-3 p-md-4">
                        <div class="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom border-gold gap-2 flex-wrap">
                            <h6 class="font-serif fw-bold text-primary mb-0 d-flex align-items-center gap-2" style="font-size: 1.05rem;">
                                <i class="fa-solid fa-shield-halved text-gold"></i><span data-i18n="checkout.step2">2. Cổng Thanh Toán Bảo Mật</span>
                            </h6>
                            <span class="badge bg-gold-subtle text-gold small px-3 py-1 rounded-2" style="font-size: 0.72rem;" data-i18n="checkout.ssl_badge">
                                Mã hóa SSL 256-bit
                            </span>
                        </div>

                        <div class="d-flex flex-column gap-3">
                            <!-- Option 1: VietQR Dynamic -->
                            <label class="payment-option-card position-relative" for="payVietQR">
                                <input type="radio" name="paymentMethod" id="payVietQR" value="VIETQR" checked class="form-check-input d-none">
                                <div class="payment-radio-circle flex-shrink-0">
                                    <i class="fa-solid fa-check fa-xs"></i>
                                </div>
                                <div class="payment-icon-wrap flex-shrink-0">
                                    <i class="fa-solid fa-qrcode fs-5 text-gold"></i>
                                </div>
                                <div class="flex-grow-1">
                                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                                        <span class="font-serif fw-bold text-primary fs-6" data-i18n="checkout.pay_vietqr_title">Chuyển Khoản Ngân Hàng (VietQR Động)</span>
                                        <span class="badge bg-gold text-obsidian small px-2 py-1 rounded-2 fw-semibold" style="font-size: 0.68rem;" data-i18n="checkout.recommended">Khuyên dùng</span>
                                    </div>
                                    <div class="text-secondary small" style="font-size: 0.8rem; line-height: 1.4;" data-i18n="checkout.pay_vietqr_desc">
                                        Hệ thống tự động sinh mã QR đúng số tiền và nội dung đơn. Xác thực giao dịch tự động trong 3 giây.
                                    </div>
                                </div>
                            </label>

                            <!-- Option 2: VNPay In-App QR -->
                            <label class="payment-option-card position-relative" for="payVNPay">
                                <input type="radio" name="paymentMethod" id="payVNPay" value="VNPAY" class="form-check-input d-none">
                                <div class="payment-radio-circle flex-shrink-0">
                                    <i class="fa-solid fa-check fa-xs"></i>
                                </div>
                                <div class="payment-icon-wrap flex-shrink-0">
                                    <i class="fa-solid fa-wallet fs-5 text-gold"></i>
                                </div>
                                <div class="flex-grow-1">
                                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                                        <span class="font-serif fw-bold text-primary fs-6" data-i18n="checkout.pay_vnpay_title">Cổng VNPay-QR Trực Tiếp</span>
                                        <span class="badge bg-espresso border border-gold-subtle text-gold small px-2 py-1 rounded-pill font-accent" style="font-size: 0.68rem;" data-i18n="checkout.no_redirect">Không chuyển hướng</span>
                                    </div>
                                    <div class="text-secondary small" style="font-size: 0.8rem; line-height: 1.4;" data-i18n="checkout.pay_vnpay_desc">
                                        Mở ứng dụng ngân hàng quét mã thanh toán an toàn trực tiếp trên giao diện UTECoffe.
                                    </div>
                                </div>
                            </label>

                            <!-- Option 3: MoMo In-App QR -->
                            <label class="payment-option-card position-relative" for="payMoMo">
                                <input type="radio" name="paymentMethod" id="payMoMo" value="MOMO" class="form-check-input d-none">
                                <div class="payment-radio-circle flex-shrink-0">
                                    <i class="fa-solid fa-check fa-xs"></i>
                                </div>
                                <div class="payment-icon-wrap flex-shrink-0">
                                    <i class="fa-solid fa-mobile-screen fs-5 text-gold"></i>
                                </div>
                                <div class="flex-grow-1">
                                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                                        <span class="font-serif fw-bold text-primary fs-6" data-i18n="checkout.pay_momo_title">Ví Điện Tử MoMo QR</span>
                                    </div>
                                    <div class="text-secondary small" style="font-size: 0.8rem; line-height: 1.4;" data-i18n="checkout.pay_momo_desc">
                                        Quét mã QR động qua ứng dụng MoMo, thanh toán tức thì và tích lũy điểm thưởng.
                                    </div>
                                </div>
                            </label>

                            <!-- Option 4: COD -->
                            <label class="payment-option-card position-relative" for="payCOD">
                                <input type="radio" name="paymentMethod" id="payCOD" value="COD" class="form-check-input d-none">
                                <div class="payment-radio-circle flex-shrink-0">
                                    <i class="fa-solid fa-check fa-xs"></i>
                                </div>
                                <div class="payment-icon-wrap flex-shrink-0">
                                    <i class="fa-solid fa-money-bill-wave fs-5 text-gold"></i>
                                </div>
                                <div class="flex-grow-1">
                                    <div class="d-flex align-items-center gap-2 mb-1 flex-wrap">
                                        <span class="font-serif fw-bold text-primary fs-6" data-i18n="checkout.pay_cod_title">Tiền Mặt Khi Nhận Hàng (COD)</span>
                                    </div>
                                    <div class="text-secondary small" style="font-size: 0.8rem; line-height: 1.4;" data-i18n="checkout.pay_cod_desc">
                                        Thanh toán tiền mặt trực tiếp cho nhân viên giao hàng khi nhận thức uống tận tay.
                                    </div>
                                </div>
                            </label>
                        </div>
                    </div>
                </div>

                <!-- Right Column: Order Review & Submit (Balanced Height & Content) -->
                <div class="col-lg-5">
                    <div class="card-luxury p-3 p-md-4 sticky-top" style="top: 85px;">
                        <h6 class="font-serif fw-bold text-primary mb-3 border-bottom border-gold pb-2 d-flex align-items-center gap-2" style="font-size: 0.98rem;">
                            <i class="fa-solid fa-bag-shopping text-gold"></i><span><span data-i18n="checkout.order_title">Đơn Hàng Thưởng Thức</span> <c:if test="${not empty cart and not empty cart.items}">(${cart.items.size()})</c:if></span>
                        </h6>

                        <!-- Item Review List in Summary -->
                        <c:if test="${not empty cart and not empty cart.items}">
                            <div class="mb-3 pe-1 border-bottom border-gold-subtle" style="max-height: 240px; overflow-y: auto;">
                                <c:forEach var="item" items="${cart.items}">
                                    <div class="d-flex align-items-center justify-content-between py-2 border-bottom border-gold-subtle">
                                        <div class="d-flex align-items-center gap-2 overflow-hidden">
                                            <img loading="lazy" decoding="async" src="${not empty item.product.imageUrl ? item.product.imageUrl : 'https://images.unsplash.com/photo-1541167760496-1628856ab772?auto=format&fit=crop&w=200&q=80'}" 
                                                 class="rounded-2 border border-gold-subtle object-fit-cover flex-shrink-0" 
                                                 style="width: 44px; height: 44px;" 
                                                 alt="${item.product.name}">
                                            <div class="text-truncate">
                                                <div class="text-primary fw-bold text-truncate product-title-text" data-slug="${item.product.slug}" style="font-size: 0.86rem;">${item.product.name}</div>
                                                <small class="text-gold d-block" style="font-size: 0.72rem;">
                                                    <c:choose>
                                                        <c:when test="${item.product != null && item.product.category != null && item.product.category.id == 3}">
                                                            <c:choose>
                                                                <c:when test="${item.productSize != null && item.productSize.name == '2'}">Hộp Quà 2 Chiếc</c:when>
                                                                <c:when test="${item.productSize != null && item.productSize.name == '4'}">Hộp 4 Chiếc</c:when>
                                                                <c:otherwise>1 Chiếc</c:otherwise>
                                                            </c:choose>
                                                        </c:when>
                                                        <c:otherwise>Size ${item.productSize.name} • ${item.sugarLevel}%Đ/${item.iceLevel}%Đá</c:otherwise>
                                                    </c:choose>
                                                    • x${item.quantity}
                                                </small>
                                                <c:if test="${not empty item.toppingNames}">
                                                    <small class="text-secondary d-block text-truncate" style="font-size: 0.7rem;">
                                                        + <c:forEach var="tName" items="${item.toppingNames}" varStatus="tLoop">${tName}${!tLoop.last ? ', ' : ''}</c:forEach>
                                                    </small>
                                                </c:if>
                                                <c:if test="${not empty item.note}">
                                                    <small class="text-secondary d-block text-truncate" style="font-size: 0.7rem;">
                                                        <i class="fa-regular fa-note-sticky text-gold me-1"></i>${item.note}
                                                    </small>
                                                </c:if>
                                            </div>
                                        </div>
                                        <div class="price-gold font-monospace fw-bold text-end flex-shrink-0 ps-2 product-price-val" data-raw-price="${item.subtotal}" data-vnd="${item.subtotal}" style="font-size: 0.84rem;">
                                            <fmt:formatNumber value="${item.subtotal}" pattern="#,##0"/>₫
                                        </div>
                                    </div>
                                </c:forEach>
                            </div>
                        </c:if>

                        <!-- Cost Breakdown -->
                        <div class="mb-3">
                            <div class="d-flex justify-content-between small text-secondary mb-2" style="font-size: 0.84rem;">
                                <span data-i18n="cart.subtotal_label">Tổng tiền món:</span>
                                <span class="text-primary fw-bold font-monospace product-price-val" data-raw-price="${not empty cart ? cart.totalAmount : 125000}" data-vnd="${not empty cart ? cart.totalAmount : 125000}">
                                    <fmt:formatNumber value="${not empty cart ? cart.totalAmount : 125000}" pattern="#,##0"/>₫
                                </span>
                            </div>
                            <div class="d-flex justify-content-between small text-secondary mb-2" style="font-size: 0.84rem;">
                                <span data-i18n="cart.shipping_label">Phí vận chuyển:</span>
                                <c:choose>
                                    <c:when test="${not empty cart and cart.shippingFee == 0}">
                                        <span class="text-success fw-bold" id="checkoutShippingVal" data-raw-shipping="0" data-i18n="cart.free_text">Miễn Phí</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="text-primary fw-bold font-monospace product-price-val" id="checkoutShippingVal" data-raw-shipping="${not empty cart ? cart.shippingFee : 15000}" data-raw-price="${not empty cart ? cart.shippingFee : 15000}" data-vnd="${not empty cart ? cart.shippingFee : 15000}">
                                            <fmt:formatNumber value="${not empty cart ? cart.shippingFee : 15000}" pattern="#,##0"/>₫
                                        </span>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                            <div class="d-flex justify-content-between small text-secondary mb-2" style="font-size: 0.84rem;">
                                <span data-i18n="cart.discount_label">Giảm giá voucher:</span>
                                <span class="text-gold font-monospace fw-bold product-price-val" data-price-prefix="-" data-raw-price="${not empty cart ? cart.discountAmount : 0}" data-vnd="${not empty cart ? cart.discountAmount : 0}">
                                    -<fmt:formatNumber value="${not empty cart ? cart.discountAmount : 0}" pattern="#,##0"/>₫
                                </span>
                            </div>
                        </div>

                        <hr class="border-gold-subtle my-2">

                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <span class="fw-bold" style="font-size: 0.94rem;" data-i18n="cart.final_total_label">Thành Tiền:</span>
                            <span class="price-gold fs-4 fw-bold product-price-val" id="checkoutFinalVal"
                                  data-base-subtotal="${not empty cart ? cart.totalAmount : 0}"
                                  data-base-discount="${not empty cart ? cart.discountAmount : 0}"
                                  data-base-shipping="${not empty cart ? cart.shippingFee : 0}"
                                  data-raw-price="${not empty cart ? cart.finalAmount : 125000}" data-vnd="${not empty cart ? cart.finalAmount : 125000}">
                                <fmt:formatNumber value="${not empty cart ? cart.finalAmount : 125000}" pattern="#,##0"/>₫
                            </span>
                        </div>

                        <!-- Submit Button -->
                        <button type="submit" class="btn btn-gold w-100 py-3 fw-semibold fs-6" id="submitOrderBtn">
                            <i class="fa-solid fa-lock me-2"></i> <span data-i18n="checkout.submit_btn">Xác Nhận &amp; Đặt Hàng</span>
                        </button>

                        <div class="text-center mt-3">
                            <small class="text-secondary" style="font-size: 0.74rem;">
                                <span data-i18n="checkout.terms_prefix">Bằng việc bấm đặt hàng, quý khách đồng ý với</span> <a href="${pageContext.request.contextPath}/policy/terms" target="_blank" class="text-gold text-decoration-none hover-gold" data-i18n="checkout.terms_link">Điều khoản dịch vụ</a>.
                            </small>
                        </div>
                    </div>

                    <!-- Roastery Quality & Care Guarantee Card -->
                    <div class="card-luxury p-3 mt-3 bg-espresso border-gold-subtle">
                        <div class="d-flex align-items-center gap-2 mb-2 pb-2 border-bottom border-gold-subtle">
                            <i class="fa-solid fa-medal text-gold"></i>
                            <span class="font-serif fw-bold text-primary" style="font-size: 0.88rem;" data-i18n="checkout.guarantee_title">Cam Kết Hương Vị Nghệ Nhân</span>
                        </div>
                        <ul class="list-unstyled mb-0 small text-secondary d-flex flex-column gap-2" style="font-size: 0.78rem;">
                            <li class="d-flex align-items-start gap-2">
                                <i class="fa-solid fa-seedling text-gold mt-1 flex-shrink-0" style="font-size: 0.7rem;"></i>
                                <span data-i18n="checkout.g1">100% Cà phê Arabica Cầu Đất rang mộc thủ công, chiết xuất tươi mới ngay khi có đơn.</span>
                            </li>
                            <li class="d-flex align-items-start gap-2">
                                <i class="fa-solid fa-box text-gold mt-1 flex-shrink-0" style="font-size: 0.7rem;"></i>
                                <span data-i18n="checkout.g2">Đóng gói túi cách nhiệt chuyên dụng, đá viên để riêng bảo toàn độ đậm vị.</span>
                            </li>
                            <li class="d-flex align-items-start gap-2">
                                <i class="fa-solid fa-headset text-gold mt-1 flex-shrink-0" style="font-size: 0.7rem;"></i>
                                <span><span data-i18n="checkout.g3_prefix">Hotline Barista hỗ trợ nhanh:</span> <strong class="text-gold font-monospace">1900 2026</strong> (06:30 - 23:00).</span>
                            </li>
                        </ul>
                    </div>
                </div>
            </div>
        </form>
    </div>

    <!-- Toggle Delivery Address, Idempotency & Geolocation Script -->
    <script>
        // Generate UUID v4 for strict Idempotency Key
        function generateUUID() {
            return 'idemp-' + 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
                var r = Math.random() * 16 | 0, v = c == 'x' ? r : (r & 0x3 | 0x8);
                return v.toString(16);
            });
        }

        // Automatic Store Detection using Geolocation API
        function detectNearestStore() {
            const noticeEl = document.getElementById('nearestStoreNotice');
            const textEl = document.getElementById('nearestStoreText');
            const storeSelect = document.getElementById('storeSelect');

            if (!navigator.geolocation) {
                alert('Trình duyệt của bạn không hỗ trợ định vị địa lý.');
                return;
            }

            if (noticeEl) {
                noticeEl.classList.remove('d-none');
                textEl.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> Đang tìm chi nhánh gần vị trí của bạn nhất...';
            }

            navigator.geolocation.getCurrentPosition(function (position) {
                const lat = position.coords.latitude;
                const lng = position.coords.longitude;

                fetch('${pageContext.request.contextPath}/api/stores/nearest?lat=' + encodeURIComponent(lat) + '&lng=' + encodeURIComponent(lng))
                    .then(res => {
                        if (!res.ok) throw new Error('HTTP ' + res.status);
                        return res.json();
                    })
                    .then(data => {
                        if (data.success && data.data && data.data.length > 0) {
                            const nearest = data.data[0];
                            if (storeSelect && nearest.store && nearest.store.id) {
                                storeSelect.value = nearest.store.id;
                            }
                            if (textEl) {
                                const safeName = String((nearest.store && nearest.store.name) || '')
                                    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
                                const safeDist = String(nearest.formattedDistance || '')
                                    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
                                const safeMins = Math.round(Number(nearest.estimatedDeliveryMinutes || 15));
                                textEl.innerHTML = 'Đã chọn chi nhánh gần bạn nhất: <strong>' + safeName + '</strong> (Khoảng cách: <strong>' + safeDist + '</strong> • Dự kiến: <strong>' + safeMins + ' phút</strong>)';
                            }
                        }
                    })
                    .catch(() => {
                        if (textEl) textEl.textContent = 'Mặc định chọn chi nhánh đầu tiên trong danh sách.';
                    });
            }, function (error) {
                if (textEl) {
                    textEl.textContent = 'Chưa thể lấy vị trí GPS (vui lòng chọn chi nhánh thủ công).';
                }
            }, { timeout: 10000 });
        }

        document.addEventListener('DOMContentLoaded', function () {
            // Set Idempotency Key on load
            const keyInput = document.getElementById('idempotencyKeyInput');
            if (keyInput && !keyInput.value) {
                keyInput.value = generateUUID();
            }

            const typeDelivery = document.getElementById('typeDelivery');
            const typeTakeaway = document.getElementById('typeTakeaway');
            const addressGroup = document.getElementById('deliveryAddressGroup');
            const checkoutForm = document.getElementById('checkoutForm');
            const submitBtn = document.getElementById('submitOrderBtn');

            function toggleAddress() {
                const shipEl = document.getElementById('checkoutShippingVal');
                const finalEl = document.getElementById('checkoutFinalVal');
                const isEn = (localStorage.getItem('utecoffe_lang') === 'en');
                const fmtMoney = (v) => isEn ? '$' + (Number(v || 0) / 24500).toFixed(2) : Math.round(Number(v || 0)).toLocaleString('vi-VN') + '₫';

                if (typeTakeaway && typeTakeaway.checked) {
                    if (addressGroup) addressGroup.classList.add('d-none');
                    if (shipEl) {
                        shipEl.className = 'text-success fw-bold';
                        shipEl.textContent = isEn ? 'Free (Pickup)' : 'Miễn Phí (Tại Quán)';
                    }
                    if (finalEl) {
                        const sub = parseFloat(finalEl.getAttribute('data-base-subtotal')) || 0;
                        const disc = parseFloat(finalEl.getAttribute('data-base-discount')) || 0;
                        const net = Math.max(0, sub - disc);
                        finalEl.setAttribute('data-raw-price', net);
                        finalEl.setAttribute('data-vnd', net);
                        finalEl.textContent = fmtMoney(net);
                    }
                } else {
                    if (addressGroup) addressGroup.classList.remove('d-none');
                    if (finalEl) {
                        const sub = parseFloat(finalEl.getAttribute('data-base-subtotal')) || 0;
                        const disc = parseFloat(finalEl.getAttribute('data-base-discount')) || 0;
                        const ship = parseFloat(finalEl.getAttribute('data-base-shipping')) || 0;
                        const net = Math.max(0, sub - disc + ship);
                        finalEl.setAttribute('data-raw-price', net);
                        finalEl.setAttribute('data-vnd', net);
                        finalEl.textContent = fmtMoney(net);
                        if (shipEl) {
                            if (ship <= 0) {
                                shipEl.className = 'text-success fw-bold';
                                shipEl.textContent = isEn ? 'Free' : 'Miễn Phí';
                            } else {
                                shipEl.className = 'text-primary fw-bold font-monospace product-price-val';
                                shipEl.setAttribute('data-raw-price', ship);
                                shipEl.setAttribute('data-vnd', ship);
                                shipEl.textContent = fmtMoney(ship);
                            }
                        }
                    }
                }
            }

            if (typeDelivery) typeDelivery.addEventListener('change', toggleAddress);
            if (typeTakeaway) typeTakeaway.addEventListener('change', toggleAddress);

            // Double-Submit Protection (Idempotency UI Shield)
            let isSubmitting = false;
            window.addEventListener('pageshow', event => {
                if (!event.persisted || !isSubmitting) return;
                // A previous submission may have changed the cart. Refresh before another order.
                window.location.reload();
            });
            if (checkoutForm) {
                checkoutForm.addEventListener('submit', function (e) {
                    if (e.defaultPrevented) return;
                    if (isSubmitting) {
                        e.preventDefault();
                        return false;
                    }
                    isSubmitting = true;
                    if (submitBtn) {
                        submitBtn.disabled = true;
                        submitBtn.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-2"></i> Đang Bảo Mật & Xác Nhận Đơn Hàng...';
                    }
                });
            }
        });
    </script>
</body>

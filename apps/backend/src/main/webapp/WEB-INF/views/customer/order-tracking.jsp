<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Theo Dõi Đơn Hàng #${order.orderCode} - UTECoffe Specialty Roastery</title>
</head>
<body class="bg-obsidian">

    <!-- Header Section: Compact & Refined -->
    <div class="py-3 bg-espresso border-bottom border-gold text-center">
        <div class="container py-1">
            <span class="badge bg-gold-subtle text-gold px-3 py-1 rounded-pill small font-accent mb-1 text-uppercase" style="letter-spacing: 0.1em; font-size: 0.72rem;" data-i18n="track.badge">
                <i class="fa-solid fa-satellite-dish me-1 fa-fade text-gold"></i> CẬP NHẬT TRẠNG THÁI TRỰC TIẾP TỪ BARISTA
            </span>
            <h1 class="font-serif fs-4 fw-bold text-gold-gradient mb-1" data-i18n="track.title">
                Hành Trình Tách Cà Phê Của Bạn
            </h1>
            <div class="d-flex justify-content-center align-items-center gap-2 flex-wrap text-secondary" style="font-size: 0.82rem;">
                <span><span data-i18n="track.code_label">Mã Đơn Hàng:</span> <strong class="text-gold font-monospace">#${order.orderCode}</strong></span>
                <span>•</span>
                <span><span data-i18n="track.time_label">Đặt lúc:</span> <strong class="text-primary">${not empty order.formattedCreatedAt ? order.formattedCreatedAt : order.createdAt}</strong></span>
            </div>
        </div>
    </div>

    <!-- Main Order Tracker Container: Centered & Bounded -->
    <div class="container py-4" style="max-width: 1140px; margin: 0 auto;">
        
        <!-- 4-Stage Luxury Status Stepper Card: Compact & Sleek -->
        <div class="card-luxury p-3 p-md-4 mb-3 shadow-lg">
            <div class="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom border-gold flex-wrap gap-2">
                <div>
                    <span class="small text-secondary text-uppercase font-accent" style="letter-spacing: 0.08em; font-size: 0.72rem;" data-i18n="track.status_label">Trạng Thái Hiện Tại</span>
                    <h5 class="font-serif fw-bold text-gold mb-0 mt-1 d-flex align-items-center gap-2" style="font-size: 1.05rem;">
                        <span class="spinner-grow spinner-grow-sm text-gold" role="status"></span>
                        <span id="currentStatusText">
                            <c:choose>
                                <c:when test="${order.status == 'PENDING'}">Chờ Xử Lý</c:when>
                                <c:when test="${order.status == 'CONFIRMED'}">Đã Xác Nhận</c:when>
                                <c:when test="${order.status == 'PREPARING'}">Đang Pha Chế</c:when>
                                <c:when test="${order.status == 'READY' || order.status == 'SHIPPING' || order.status == 'DELIVERING'}">${order.orderType == 'DELIVERY' ? 'Đang Giao Hàng' : 'Sẵn Sàng Tại Quầy'}</c:when>
                                <c:when test="${order.status == 'COMPLETED'}">Hoàn Tất</c:when>
                                <c:when test="${order.status == 'CANCELLED'}">Đã Hủy</c:when>
                                <c:otherwise>${order.status}</c:otherwise>
                            </c:choose>
                        </span>
                    </h5>
                </div>
                <div class="text-md-end d-flex flex-column align-items-md-end gap-2">
                    <div>
                        <span class="text-secondary d-block" style="font-size: 0.75rem;" data-i18n="track.eta_label">Dự kiến hoàn tất trong:</span>
                        <c:choose>
                            <c:when test="${order.status == 'CANCELLED'}">
                                <span class="badge bg-danger-subtle border border-danger text-danger px-3 py-1 rounded-pill font-monospace" style="font-size: 0.82rem;" id="estimatedTimeBadge">
                                    <i class="fa-solid fa-ban me-1"></i> Đơn Đã Hủy
                                </span>
                            </c:when>
                            <c:otherwise>
                                <span class="badge bg-espresso border border-gold text-gold px-3 py-1 rounded-pill font-monospace" style="font-size: 0.82rem;" id="estimatedTimeBadge">
                                    <i class="fa-regular fa-clock me-1"></i> <span data-i18n="track.eta_val">${order.orderType == 'TAKE_AWAY' ? '~10 - 15 Phút' : '~15 - 25 Phút'}</span>
                                </span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <c:if test="${order.status == 'PENDING'}">
                        <button type="button" id="cancelOrderBtn" class="btn btn-outline-danger btn-sm rounded-pill px-3 font-accent" style="font-size: 0.76rem;" onclick="cancelTrackingOrder('${order.orderCode}')">
                            <i class="fa-solid fa-ban me-1"></i> Hủy Đơn Hàng
                        </button>
                    </c:if>
                </div>
            </div>

            <!-- Visual Timeline Stepper -->
            <div class="order-stepper-wrap py-2">
                <div class="stepper-track-bg"></div>
                <div class="stepper-track-progress" id="stepperProgressBar" style="width: 25%;"></div>

                <div class="row text-center position-relative g-0" style="z-index: 2;">
                    <!-- Step 1: Order Placed -->
                    <div class="col-3 stepper-step" id="step-PENDING">
                        <div class="step-circle active mx-auto mb-2">
                            <i class="fa-solid fa-clipboard-check"></i>
                        </div>
                        <div class="step-label fw-bold font-accent text-gold" style="font-size: 0.82rem;" data-i18n="track.step1">Tiếp Nhận</div>
                        <div class="step-sub text-secondary d-none d-md-block" style="font-size: 0.72rem;" data-i18n="track.step1_sub">Hệ thống xác nhận</div>
                    </div>

                    <!-- Step 2: Barista Crafting -->
                    <div class="col-3 stepper-step" id="step-PREPARING">
                        <div class="step-circle mx-auto mb-2">
                            <i class="fa-solid fa-mug-hot"></i>
                        </div>
                        <div class="step-label fw-bold font-accent text-secondary" style="font-size: 0.82rem;" data-i18n="track.step2">Pha Chế</div>
                        <div class="step-sub text-secondary d-none d-md-block" style="font-size: 0.72rem;" data-i18n="track.step2_sub">Barista chiết xuất</div>
                    </div>

                    <!-- Step 3: Shipping / Ready -->
                    <div class="col-3 stepper-step" id="step-SHIPPING">
                        <div class="step-circle mx-auto mb-2">
                            <i class="fa-solid ${order.orderType == 'DELIVERY' ? 'fa-motorcycle' : 'fa-bell-concierge'}"></i>
                        </div>
                        <div class="step-label fw-bold font-accent text-secondary" style="font-size: 0.82rem;" data-i18n="${order.orderType == 'DELIVERY' ? 'track.step3' : 'track.step3_pickup'}">
                            ${order.orderType == 'DELIVERY' ? 'Giao Hàng' : 'Sẵn Sàng'}
                        </div>
                        <div class="step-sub text-secondary d-none d-md-block" style="font-size: 0.72rem;" data-i18n="${order.orderType == 'DELIVERY' ? 'track.step3_sub' : 'track.step3_pickup_sub'}">
                            ${order.orderType == 'DELIVERY' ? 'Đang trên đường tới' : 'Chờ nhận tại quầy'}
                        </div>
                    </div>

                    <!-- Step 4: Delivered / Completed -->
                    <div class="col-3 stepper-step" id="step-COMPLETED">
                        <div class="step-circle mx-auto mb-2">
                            <i class="fa-solid fa-champagne-glasses"></i>
                        </div>
                        <div class="step-label fw-bold font-accent text-secondary" style="font-size: 0.82rem;" data-i18n="track.step4">Thưởng Thức</div>
                        <div class="step-sub text-secondary d-none d-md-block" style="font-size: 0.72rem;" data-i18n="${order.orderType == 'DELIVERY' ? 'track.step4_sub' : 'track.step4_pickup_sub'}">
                            ${order.orderType == 'DELIVERY' ? 'Giao thành công' : 'Hoàn tất tại quán'}
                        </div>
                    </div>
                </div>
            </div>

            <!-- Real-Time Activity Log Card -->
            <div class="p-3 bg-espresso rounded-3 border border-gold-subtle d-flex align-items-center gap-3 mt-2">
                <div class="text-gold fs-4 ps-1">
                    <i class="fa-solid fa-circle-info"></i>
                </div>
                <div class="flex-grow-1">
                    <div class="fw-bold text-primary" style="font-size: 0.82rem;" id="statusMessageHeader" data-i18n="track.barista_note">Thông điệp từ quầy Barista:</div>
                    <div class="text-secondary" style="font-size: 0.78rem;" id="statusDescText">
                        <c:choose>
                            <c:when test="${order.status == 'CANCELLED'}">
                                Đơn hàng #${order.orderCode} đã được hủy thành công.
                            </c:when>
                            <c:otherwise>
                                Đơn hàng #${order.orderCode} đã được chuyển tới máy in hóa đơn quầy Barista chi nhánh ${order.store.name}.
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
        </div>

        <!-- Balanced 2-Column Section: Left (Order Items & Delivery Info) vs Right (Interactive QR Payment Box) -->
        <div class="row g-3">
            <!-- Left Column: Items & Delivery Details -->
            <div class="col-lg-5">
                <!-- Card 1: Items Ordered -->
                <div class="card-luxury p-3 mb-3">
                    <h6 class="font-serif fw-bold text-primary mb-2 pb-2 border-bottom border-gold d-flex align-items-center gap-2" style="font-size: 0.95rem;">
                        <i class="fa-solid fa-receipt text-gold"></i><span data-i18n="track.items_title">Chi Tiết Thức Uống Đã Đặt</span>
                    </h6>

                    <div class="table-responsive mb-2" style="max-height: 240px; overflow-y: auto;">
                        <table class="table table-luxury table-cart-compact align-middle mb-0">
                            <thead>
                                <tr class="text-secondary" style="font-size: 0.72rem;">
                                    <th data-i18n="track.col_item">Thức Uống</th>
                                    <th class="text-center" data-i18n="track.col_qty">SL</th>
                                    <th class="text-end" data-i18n="track.col_total">Thành Tiền</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="item" items="${order.items}">
                                    <tr>
                                        <td>
                                            <div class="fw-bold font-serif text-primary" style="font-size: 0.88rem;">${item.product.name}</div>
                                            <small class="text-gold d-block" style="font-size: 0.72rem;">
                                                <c:choose>
                                                    <c:when test="${item.product != null && item.product.category != null && item.product.category.id == 3}">
                                                        <c:choose>
                                                            <c:when test="${item.productSize != null && item.productSize.name == '2'}">Quy cách: Hộp Quà 2 Chiếc</c:when>
                                                            <c:when test="${item.productSize != null && item.productSize.name == '4'}">Quy cách: Hộp 4 Chiếc</c:when>
                                                            <c:otherwise>Quy cách: 1 Chiếc (Tiêu chuẩn)</c:otherwise>
                                                        </c:choose>
                                                    </c:when>
                                                    <c:otherwise>
                                                        Size: ${not empty item.productSize ? item.productSize.name : 'M'} • ${not empty item.sugarLevel ? item.sugarLevel : 100}% Đường • ${not empty item.iceLevel ? item.iceLevel : 100}% Đá
                                                    </c:otherwise>
                                                </c:choose>
                                            </small>
                                            <c:if test="${not empty item.toppings}">
                                                <div class="d-flex flex-wrap gap-1 mt-1">
                                                    <c:forEach var="oit" items="${item.toppings}">
                                                        <span class="badge bg-espresso border border-gold-subtle text-gold" style="font-size: 0.68rem;">
                                                            + ${oit.topping != null ? oit.topping.name : 'Topping'}
                                                        </span>
                                                    </c:forEach>
                                                </div>
                                            </c:if>
                                            <c:if test="${not empty item.note}">
                                                <small class="text-secondary d-block mt-1" style="font-size: 0.7rem;">
                                                    <i class="fa-regular fa-note-sticky text-gold me-1"></i>${item.note}
                                                </small>
                                            </c:if>
                                        </td>
                                        <td class="text-center font-monospace fw-bold" style="font-size: 0.85rem;">${item.quantity}</td>
                                        <td class="text-end fw-bold text-gold font-monospace text-nowrap" style="font-size: 0.85rem;">
                                            <fmt:formatNumber value="${item.subtotal}" pattern="#,##0"/>₫
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>

                    <div class="d-flex justify-content-between align-items-center pt-2 border-top border-secondary border-opacity-25">
                        <span class="fw-bold" style="font-size: 0.9rem;" data-i18n="track.total_paid">Tổng Thanh Toán:</span>
                        <span class="price-gold fs-5 fw-bold font-monospace">
                            <fmt:formatNumber value="${order.finalAmount}" pattern="#,##0"/>₫
                        </span>
                    </div>
                </div>

                <!-- Card 2: Delivery & Store Info -->
                <div class="card-luxury p-3">
                    <h6 class="font-serif fw-bold text-primary mb-3 pb-2 border-bottom border-gold d-flex align-items-center gap-2" style="font-size: 0.95rem;">
                        <i class="fa-solid fa-location-crosshairs text-gold"></i><span data-i18n="track.shipping_title">Thông Tin Giao Nhận</span>
                    </h6>

                    <div class="mb-2">
                        <span class="text-secondary d-block" style="font-size: 0.75rem;" data-i18n="track.recipient">Người nhận:</span>
                        <div class="fw-bold text-primary" style="font-size: 0.86rem;">${order.recipientName}</div>
                        <div class="text-gold font-monospace" style="font-size: 0.82rem;"><i class="fa-solid fa-phone me-1"></i>${order.recipientPhone}</div>
                    </div>

                    <div class="mb-2">
                        <span class="text-secondary d-block" style="font-size: 0.75rem;" data-i18n="track.address">Địa chỉ giao:</span>
                        <div class="text-primary" style="font-size: 0.82rem;">
                            <i class="fa-solid fa-house-chimney text-gold me-1"></i>
                            ${not empty order.deliveryAddress ? order.deliveryAddress : 'Nhận trực tiếp tại quầy UTECoffe Roastery'}
                        </div>
                    </div>

                    <div class="mb-2">
                        <span class="text-secondary d-block" style="font-size: 0.75rem;" data-i18n="track.store">Chi nhánh chế biến:</span>
                        <div class="text-primary fw-bold" style="font-size: 0.84rem;">${order.store.name}</div>
                        <div class="text-secondary" style="font-size: 0.76rem;">${order.store.address}</div>
                    </div>

                    <div>
                        <span class="text-secondary d-block mb-1" style="font-size: 0.75rem;" data-i18n="track.payment_method">Phương thức thanh toán:</span>
                        <span class="badge bg-gold-subtle text-gold border border-gold-subtle px-2 py-1 rounded-pill" style="font-size: 0.75rem;">
                            <i class="fa-solid fa-credit-card me-1"></i> ${order.paymentMethod}
                        </span>
                    </div>
                </div>
            </div>

            <!-- Right Column: Interactive Universal QR Payment Center -->
            <div class="col-lg-7">
                <c:choose>
                    <c:when test="${order.paymentMethod != 'COD' and (order.status == 'PENDING' or param.showQr == 'true' or showQr == true)}">
                        <div class="card-luxury p-3 p-md-4 text-center border-gold bg-espresso shadow-lg h-100 d-flex flex-column justify-content-between" id="vietQrPaymentBox">
                            <div>
                                <div class="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom border-gold flex-wrap gap-2">
                                    <span class="badge bg-gold text-obsidian small font-accent fw-bold px-3 py-1 rounded-pill" style="font-size: 0.75rem;">
                                        <i class="fa-solid fa-qrcode me-1"></i> THANH TOÁN QR TRỰC TIẾP
                                    </span>
                                    <span class="text-secondary font-monospace" style="font-size: 0.78rem;">
                                        <i class="fa-regular fa-clock me-1 text-gold"></i> Hết hạn sau: <strong class="text-gold" id="qrCountdown">14:59</strong>
                                    </span>
                                </div>

                                <!-- Bank / Wallet Segmented Control -->
                                <div class="text-center mb-3">
                                    <div class="bank-segment-wrap">
                                        <button type="button" class="bank-segment-btn active qr-tab-btn" onclick="selectQrTab('ICB', 'VietinBank (Chi nhánh Thủ Đức)', '108868686868', this)">
                                            VietinBank
                                        </button>
                                        <button type="button" class="bank-segment-btn qr-tab-btn" onclick="selectQrTab('TCB', 'Techcombank (Chi nhánh TP.HCM)', '190368202699', this)">
                                            Techcombank
                                        </button>
                                        <button type="button" class="bank-segment-btn qr-tab-btn" onclick="selectQrTab('970415', 'Ví MoMo / VNPay-QR', '108868686868', this)">
                                            MoMo / VNPay
                                        </button>
                                    </div>
                                </div>

                                <!-- Dynamic High-Resolution Universal QR Code Frame -->
                                <div class="qr-token-card mx-auto mb-3 p-3 position-relative d-inline-block">
                                    <img id="dynamicQrImage" 
                                         src="${not empty vietQrUrl ? vietQrUrl : 'https://img.vietqr.io/image/ICB-108868686868-compact2.png?amount=' += order.finalAmount += '&addInfo=THANH+TOAN+DON+' += order.orderCode += '&accountName=UTECOFFE+SPECIALTY'}"
                                         class="img-fluid rounded-2 d-block mx-auto"
                                         style="max-width: 195px; height: auto;"
                                         alt="Mã QR Thanh Toán UTECoffe">
                                    <div class="mt-2 text-center">
                                        <span class="badge bg-espresso text-gold border border-gold-subtle px-3 py-1 rounded-pill" style="font-size: 0.72rem; letter-spacing: 0.05em;">
                                            <i class="fa-solid fa-qrcode me-1 text-gold"></i> Quét Bằng Mọi App Ngân Hàng
                                        </span>
                                    </div>
                                </div>

                                <!-- Transfer Details: Luxury Invoice Slate -->
                                <div class="transfer-slate p-3 mb-3 text-start">
                                    <div class="d-flex justify-content-between align-items-center py-2 transfer-line">
                                        <span class="text-secondary small">Ngân Hàng Thụ Hưởng:</span>
                                        <strong class="text-primary" id="qrBankName" style="font-size: 0.88rem;">VietinBank (Chi nhánh Thủ Đức)</strong>
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center py-2 transfer-line">
                                        <span class="text-secondary small">Số Tài Khoản:</span>
                                        <div class="d-flex align-items-center gap-2">
                                            <strong class="text-gold font-monospace fs-5" id="qrAccNo">108868686868</strong>
                                            <button type="button" id="qrCopyAccBtn" class="btn btn-outline-gold btn-sm py-1 px-2 rounded-pill font-accent d-flex align-items-center gap-1" style="font-size: 0.72rem;" data-copy="108868686868" onclick="copyToClipboard(this.getAttribute('data-copy') || '108868686868', this)">
                                                <i class="fa-regular fa-copy"></i> <span>Sao Chép</span>
                                            </button>
                                        </div>
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center py-2 transfer-line">
                                        <span class="text-secondary small">Chủ Tài Khoản:</span>
                                        <strong class="text-primary text-uppercase font-serif" style="font-size: 0.85rem; letter-spacing: 0.03em;">UTECOFFE SPECIALTY</strong>
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center py-2 transfer-line">
                                        <span class="text-secondary small">Số Tiền Cần Chuyển:</span>
                                        <strong class="price-gold fs-5 font-monospace">
                                            <fmt:formatNumber value="${order.finalAmount}" pattern="#,##0"/>₫
                                        </strong>
                                    </div>
                                    <div class="d-flex justify-content-between align-items-center py-2">
                                        <span class="text-secondary small">Nội Dung Chuyển Khoản:</span>
                                        <div class="d-flex align-items-center gap-2">
                                            <span class="badge bg-espresso border border-gold text-gold font-monospace px-3 py-1" style="font-size: 0.86rem; letter-spacing: 0.05em;" id="qrMemoText">THANH TOAN DON ${order.orderCode}</span>
                                            <button type="button" class="btn btn-outline-gold btn-sm py-1 px-2 rounded-pill font-accent d-flex align-items-center gap-1" style="font-size: 0.72rem;" onclick="copyToClipboard('THANH TOAN DON ${order.orderCode}', this)">
                                                <i class="fa-regular fa-copy"></i> <span>Sao Chép</span>
                                            </button>
                                        </div>
                                    </div>
                                </div>
                            </div>

                            <!-- User Action Buttons -->
                            <div>
                                <button type="button" class="btn btn-gold w-100 py-3 rounded-pill fw-bold shadow-gold mb-1 font-accent fs-6" id="btnConfirmPaid" onclick="executePaymentVerification()">
                                    <i class="fa-solid fa-circle-check me-2"></i> Xác Nhận Đã Chuyển Khoản
                                </button>

                                <button type="button" class="btn btn-link text-gold text-decoration-none small mx-auto d-block opacity-75 hover-opacity-100" style="font-size: 0.78rem;" id="btnSimulateScan" onclick="simulateDemoFastPayment()">
                                    <i class="fa-solid fa-wand-magic-sparkles me-1 text-warning"></i> Thử nghiệm: Giả lập quét QR thành công
                                </button>
                            </div>
                        </div>

                        <script>
                            function copyToClipboard(text, btnElement) {
                                navigator.clipboard.writeText(text).then(() => {
                                    const originalHtml = btnElement.innerHTML;
                                    btnElement.innerHTML = '<i class="fa-solid fa-check text-success"></i>';
                                    setTimeout(() => { btnElement.innerHTML = originalHtml; }, 2000);
                                });
                            }

                            function selectQrTab(bankCode, bankName, accNo, btn) {
                                document.querySelectorAll('.qr-tab-btn').forEach(b => b.classList.remove('active'));
                                if (btn) btn.classList.add('active');

                                const qrImg = document.getElementById('dynamicQrImage');
                                const bankNameEl = document.getElementById('qrBankName');
                                const accNoEl = document.getElementById('qrAccNo');
                                const copyAccBtn = document.getElementById('qrCopyAccBtn');

                                if (bankNameEl) bankNameEl.textContent = bankName;
                                if (accNoEl) accNoEl.textContent = accNo;
                                if (copyAccBtn) copyAccBtn.setAttribute('data-copy', accNo);

                                if (qrImg) {
                                    const amount = '${order.finalAmount}';
                                    const memo = 'THANH+TOAN+DON+${order.orderCode}';
                                    const accountName = 'UTECOFFE+SPECIALTY';
                                    qrImg.src = 'https://img.vietqr.io/image/' + bankCode + '-' + accNo + '-compact2.png?amount=' + amount + '&addInfo=' + memo + '&accountName=' + accountName;
                                }
                            }

                            (function initQrTimer() {
                                let totalSeconds = 15 * 60;
                                const timerEl = document.getElementById('qrCountdown');
                                if (!timerEl) return;

                                const interval = setInterval(() => {
                                    totalSeconds--;
                                    if (totalSeconds <= 0) {
                                        clearInterval(interval);
                                        timerEl.textContent = 'Đã hết hạn';
                                        return;
                                    }
                                    const minutes = Math.floor(totalSeconds / 60);
                                    const seconds = totalSeconds % 60;
                                    timerEl.textContent = (minutes < 10 ? '0' : '') + minutes + ':' + (seconds < 10 ? '0' : '') + seconds;
                                }, 1000);
                                window.addEventListener('beforeunload', () => clearInterval(interval));
                            })();

                            function executePaymentVerification() {
                                const btn = document.getElementById('btnConfirmPaid');
                                const btnDemo = document.getElementById('btnSimulateScan');
                                if (btn) {
                                    btn.disabled = true;
                                    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-2"></i> Đang xác thực với cổng Napas 247...';
                                }
                                if (btnDemo) btnDemo.disabled = true;

                                const reqFetch = window.uteFetchWithTimeout || fetch;
                                reqFetch('${pageContext.request.contextPath}/api/payments/vietqr/verify/${order.orderCode}', {
                                    method: 'POST',
                                    headers: {
                                        'X-CSRF-TOKEN': '${_csrf.token}'
                                    }
                                }, 15000)
                                .then(res => res.json().then(body => ({ ok: res.ok, body })))
                                .then(({ ok, body }) => {
                                    if (!ok || !body || body.success === false) {
                                        throw new Error((body && body.message) ? body.message : 'Không thể xác nhận thanh toán');
                                    }
                                    showPaymentSuccessUI(body.message || 'Xác nhận thanh toán thành công!');
                                })
                                .catch(err => {
                                    alert((err && err.message) ? err.message : 'Có lỗi kết nối khi xác nhận thanh toán. Vui lòng thử lại.');
                                    if (btn) {
                                        btn.disabled = false;
                                        btn.innerHTML = '<i class="fa-solid fa-circle-check me-2"></i> Xác Nhận Đã Chuyển Khoản';
                                    }
                                    if (btnDemo) btnDemo.disabled = false;
                                });
                            }

                            function simulateDemoFastPayment() {
                                const btnDemo = document.getElementById('btnSimulateScan');
                                if (btnDemo) {
                                    btnDemo.disabled = true;
                                    btnDemo.innerHTML = '<i class="fa-solid fa-bolt fa-fade text-warning me-2"></i> Đang giả lập quét mã QR...';
                                }
                                setTimeout(() => {
                                    executePaymentVerification();
                                }, 800);
                            }

                            function showPaymentSuccessUI(msg) {
                                const paymentBox = document.getElementById('vietQrPaymentBox');
                                if (paymentBox) {
                                    paymentBox.innerHTML = `
                                        <div class="py-4 text-center animate-fade-in">
                                            <div class="d-inline-flex p-3 rounded-circle bg-success bg-opacity-25 border border-success mb-3 shadow-lg">
                                                <i class="fa-solid fa-circle-check text-success display-4"></i>
                                            </div>
                                            <h5 class="font-serif fw-bold text-primary mb-2">Thanh Toán Thành Công!</h5>
                                            <p class="small text-secondary mb-3">Khoản thanh toán đã được ghi nhận. Lệnh pha chế đã được chuyển tới quầy Barista.</p>
                                            <span class="badge bg-gold-subtle border border-gold text-gold font-monospace px-3 py-1 rounded-pill">
                                                <i class="fa-solid fa-mug-hot me-2 fa-bounce"></i> Barista đang bắt đầu pha chế
                                            </span>
                                        </div>
                                    `;
                                }

                                const statusText = document.getElementById('currentStatusText');
                                if (statusText) statusText.textContent = 'Đang Pha Chế';

                                const cancelBtn = document.getElementById('cancelOrderBtn');
                                if (cancelBtn) cancelBtn.classList.add('d-none');

                                const progressBar = document.getElementById('stepperProgressBar');
                                if (progressBar) progressBar.style.width = '50%';

                                const step2 = document.getElementById('step-PREPARING');
                                if (step2) {
                                    const circle = step2.querySelector('.step-circle');
                                    if (circle) circle.classList.add('active');
                                    const label = step2.querySelector('.step-label');
                                    if (label) {
                                        label.classList.remove('text-secondary');
                                        label.classList.add('text-gold');
                                    }
                                }

                                const statusDesc = document.getElementById('statusDescText');
                                if (statusDesc) {
                                    statusDesc.textContent = 'Đã nhận thanh toán. Barista tại ${order.store.name} đang tiến hành định lượng và chiết xuất thức uống.';
                                }
                            }
                        </script>
                    </c:when>
                    <c:otherwise>
                        <div class="card-luxury p-4 bg-espresso border-gold-subtle text-center h-100 d-flex flex-column justify-content-center">
                            <div class="mb-3">
                                <i class="fa-solid ${order.status == 'CANCELLED' ? 'fa-ban text-danger' : 'fa-circle-check text-success'} display-4"></i>
                            </div>
                            <h5 class="font-serif fw-bold text-gold mb-2">
                                <c:choose>
                                    <c:when test="${order.status == 'CANCELLED'}">Đơn Hàng Đã Được Hủy</c:when>
                                    <c:when test="${order.orderType != 'DELIVERY'}">Đơn Hàng Nhận Tại Quầy Đang Được Xử Lý</c:when>
                                    <c:otherwise>Đơn Hàng Đang Được Xử Lý</c:otherwise>
                                </c:choose>
                            </h5>
                            <p class="text-secondary small mb-3">
                                Hình thức: <strong class="text-primary">${order.orderType == 'TAKE_AWAY' ? 'Lấy Tại Quán' : (order.orderType == 'DINE_IN' ? 'Dùng Tại Quán' : 'Giao Tận Nơi')}</strong> • Thanh toán: <strong class="text-primary">${order.paymentMethod}</strong>
                            </p>
                            <p class="text-primary small mx-auto" style="max-width: 420px;">
                                <c:choose>
                                    <c:when test="${order.status == 'CANCELLED'}">Đơn hàng này đã bị hủy. Nếu bạn đã thanh toán trước, vui lòng liên hệ hotline 1900 2026 để được hỗ trợ đối soát.</c:when>
                                    <c:when test="${order.orderType != 'DELIVERY'}">Quầy Barista tại <strong>${order.store.name}</strong> đang chuẩn bị thức uống. Quý khách vui lòng xuất trình mã <strong>#${order.orderCode}</strong> khi đến nhận món.</c:when>
                                    <c:otherwise>Nhân viên sẽ gọi điện xác nhận và giao hàng tận tay cho quý khách trong thời gian sớm nhất.</c:otherwise>
                                </c:choose>
                            </p>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <!-- Embedded CSS for Stepper -->
    <style>
        .order-stepper-wrap {
            position: relative;
            margin: 1rem 0;
        }
        .stepper-track-bg {
            position: absolute;
            top: 22px;
            left: 12.5%;
            right: 12.5%;
            height: 4px;
            background: rgba(212, 175, 55, 0.2);
            z-index: 1;
            border-radius: 4px;
        }
        .stepper-track-progress {
            position: absolute;
            top: 22px;
            left: 12.5%;
            height: 4px;
            background: var(--gold-gradient);
            z-index: 1;
            border-radius: 4px;
            transition: width 0.6s cubic-bezier(0.16, 1, 0.3, 1);
        }
        .step-circle {
            width: 44px;
            height: 44px;
            border-radius: 50%;
            background: var(--bg-card);
            border: 2px solid rgba(212, 175, 55, 0.3);
            display: flex;
            align-items: center;
            justify-content: center;
            font-size: 1.05rem;
            color: var(--text-secondary);
            transition: all 0.4s ease;
            position: relative;
        }
        .step-circle.active {
            border-color: var(--text-gold);
            background: var(--gold-gradient);
            color: #0b0908 !important;
            box-shadow: 0 0 20px rgba(212, 175, 55, 0.45);
            transform: scale(1.08);
        }
        .step-circle.completed {
            border-color: #28a745;
            background: #28a745;
            color: #ffffff;
        }
    </style>

    <!-- SockJS and STOMP WebSocket Live Connection -->
    <script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
    <script src="https://cdnjs.cloudflare.com/ajax/libs/stomp.js/2.3.3/stomp.min.js"></script>
    <script>
        document.addEventListener('DOMContentLoaded', function () {
            const orderCode = '${order.orderCode}';
            const initialStatus = '${order.status}';

            function updateStepperUI(status) {
                const stepPending = document.getElementById('step-PENDING');
                const stepPreparing = document.getElementById('step-PREPARING');
                const stepShipping = document.getElementById('step-SHIPPING');
                const stepCompleted = document.getElementById('step-COMPLETED');
                const progressBar = document.getElementById('stepperProgressBar');
                const statusBadge = document.getElementById('currentStatusText');
                const statusLabels = {
                    'PENDING': 'Chờ Xử Lý',
                    'CONFIRMED': 'Đã Xác Nhận',
                    'PREPARING': 'Đang Pha Chế',
                    'READY': 'Sẵn Sàng Tại Quầy',
                    'SHIPPING': 'Đang Giao Hàng',
                    'DELIVERING': 'Đang Giao Hàng',
                    'COMPLETED': 'Hoàn Tất',
                    'CANCELLED': 'Đã Hủy'
                };
                if (statusBadge) statusBadge.innerText = statusLabels[status] || status;
                if (status && status !== 'PENDING') {
                    const cancelBtn = document.getElementById('cancelOrderBtn');
                    if (cancelBtn) cancelBtn.classList.add('d-none');
                }

                function setStepState(stepEl, state) {
                    if (!stepEl) return;
                    const circle = stepEl.querySelector('.step-circle');
                    const label = stepEl.querySelector('.step-label');
                    if (!circle) return;

                    circle.classList.remove('active', 'completed');
                    if (label) {
                        label.classList.remove('text-gold', 'text-success');
                        label.classList.add('text-secondary');
                    }

                    if (state === 'active') {
                        circle.classList.add('active');
                        if (label) {
                            label.classList.remove('text-secondary');
                            label.classList.add('text-gold');
                        }
                    } else if (state === 'completed') {
                        circle.classList.add('completed');
                        if (label) {
                            label.classList.remove('text-secondary');
                            label.classList.add('text-success');
                        }
                    }
                }

                if (status === 'PENDING' || status === 'CONFIRMED') {
                    if (progressBar) progressBar.style.width = '25%';
                    setStepState(stepPending, 'active');
                    setStepState(stepPreparing, 'inactive');
                    setStepState(stepShipping, 'inactive');
                    setStepState(stepCompleted, 'inactive');
                } else if (status === 'PREPARING') {
                    if (progressBar) progressBar.style.width = '50%';
                    setStepState(stepPending, 'completed');
                    setStepState(stepPreparing, 'active');
                    setStepState(stepShipping, 'inactive');
                    setStepState(stepCompleted, 'inactive');
                } else if (status === 'DELIVERING' || status === 'SHIPPING' || status === 'READY') {
                    if (progressBar) progressBar.style.width = '75%';
                    setStepState(stepPending, 'completed');
                    setStepState(stepPreparing, 'completed');
                    setStepState(stepShipping, 'active');
                    setStepState(stepCompleted, 'inactive');
                } else if (status === 'COMPLETED') {
                    if (progressBar) progressBar.style.width = '100%';
                    setStepState(stepPending, 'completed');
                    setStepState(stepPreparing, 'completed');
                    setStepState(stepShipping, 'completed');
                    setStepState(stepCompleted, 'completed');
                } else if (status === 'CANCELLED') {
                    if (progressBar) progressBar.style.width = '0%';
                    [stepPending, stepPreparing, stepShipping, stepCompleted].forEach(s => setStepState(s, 'inactive'));
                    const cBtn = document.getElementById('cancelOrderBtn');
                    if (cBtn) cBtn.classList.add('d-none');
                }
            }

            window.cancelTrackingOrder = function (code) {
                const reason = window.prompt('Vui lòng nhập lý do hủy đơn (tùy chọn):', 'Thay đổi món / đặt nhầm');
                if (reason === null) return;
                const btn = document.getElementById('cancelOrderBtn');
                if (btn) {
                    btn.disabled = true;
                    btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> Đang hủy...';
                }
                const form = new URLSearchParams();
                form.append('reason', reason || 'Khách hàng yêu cầu hủy đơn');
                fetch('${pageContext.request.contextPath}/orders/cancel/' + encodeURIComponent(code), {
                    method: 'POST',
                    credentials: 'include',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded',
                        'X-CSRF-TOKEN': '${_csrf.token}'
                    },
                    body: form.toString()
                })
                .then(res => res.json().then(body => ({ status: res.status, ok: res.ok, body })))
                .then(({ status, ok, body }) => {
                    if (status === 401) {
                        window.location.href = '${pageContext.request.contextPath}/auth/login';
                        return;
                    }
                    if (!ok || !body || !body.success) {
                        throw new Error((body && body.message) ? body.message : 'Không thể hủy đơn hàng');
                    }
                    window.location.reload();
                })
                .catch(err => {
                    alert((err && err.message) ? err.message : 'Lỗi hủy đơn hàng');
                    if (btn) {
                        btn.disabled = false;
                        btn.innerHTML = '<i class="fa-solid fa-ban me-1"></i> Hủy Đơn Hàng';
                    }
                });
            };

            updateStepperUI(initialStatus);

            let stompClient = null;
            let reconnectTimer = null;

            function connectOrderTrackingSocket() {
                try {
                    const socket = new SockJS('${pageContext.request.contextPath}/ws-utecoffe');
                    stompClient = Stomp.over(socket);
                    stompClient.debug = null;

                    stompClient.connect({}, function () {
                        stompClient.subscribe('/topic/order/' + orderCode, function (msg) {
                            try {
                                const data = JSON.parse(msg.body);
                                if (data && data.status) {
                                    updateStepperUI(data.status);
                                }
                                if (data && data.message) {
                                    const desc = document.getElementById('statusDescText');
                                    if (desc) desc.textContent = data.message;
                                }
                            } catch (e) {
                                console.error('WebSocket parse error:', e);
                            }
                        });
                    }, function (err) {
                        console.warn('WebSocket reconnecting in 5s:', err);
                        reconnectTimer = setTimeout(connectOrderTrackingSocket, 5000);
                    });
                } catch (err) {
                    console.warn('Live WebSocket init deferred:', err);
                }
            }

            connectOrderTrackingSocket();

            window.addEventListener('beforeunload', function () {
                if (reconnectTimer) clearTimeout(reconnectTimer);
                if (stompClient && stompClient.connected) {
                    try { stompClient.disconnect(); } catch (e) {}
                }
            });
        });
    </script>
</body>

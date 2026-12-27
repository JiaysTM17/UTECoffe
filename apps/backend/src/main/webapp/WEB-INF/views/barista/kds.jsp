<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Màn Hình Pha Chế KDS - ${isAllStoresMode ? 'Tất Cả Chi Nhánh' : store.name}</title>
    <style>
        .filter-btn.btn-gold.active,
        .filter-btn.btn-gold:hover {
            color: #12100E !important;
            font-weight: 700 !important;
        }
        .kds-card {
            transition: all 0.3s ease;
            border-left: 4px solid var(--gold-300) !important;
        }
        .kds-card.type-DINE_IN {
            border-left-color: #DEB76A !important;
        }
        .kds-card.type-TAKE_AWAY {
            border-left-color: #ff9800 !important;
        }
        .kds-card.type-DELIVERY {
            border-left-color: #00bcd4 !important;
        }
        .kds-card.status-PREPARING {
            border-color: #DEB76A !important;
            box-shadow: 0 0 15px rgba(222, 183, 106, 0.25) !important;
        }
        .kds-timer.delayed {
            background-color: #dc3545 !important;
            color: #fff !important;
            animation: pulse-red 1.5s infinite;
        }
        @keyframes pulse-red {
            0%, 100% { opacity: 1; }
            50% { opacity: 0.6; }
        }
        .pulse-green {
            display: inline-block;
            width: 9px;
            height: 9px;
            background-color: #28a745;
            border-radius: 50%;
            box-shadow: 0 0 0 0 rgba(40, 167, 69, 0.7);
            animation: pulse-green-anim 2s infinite;
        }
        @keyframes pulse-green-anim {
            0% { box-shadow: 0 0 0 0 rgba(40, 167, 69, 0.7); }
            70% { box-shadow: 0 0 0 8px rgba(40, 167, 69, 0); }
            100% { box-shadow: 0 0 0 0 rgba(40, 167, 69, 0); }
        }
    </style>
</head>
<body class="bg-obsidian text-primary">
    <!-- Top Filter & Controls Strip -->
    <div class="p-3 bg-espresso border border-gold rounded-3 mb-3 shadow-lg">
        <div class="row align-items-center g-3">
            <!-- Store Title & Realtime indicator -->
            <div class="col-lg-4 col-md-6">
                <div class="d-flex align-items-center gap-2 mb-1">
                    <span class="pulse-green"></span>
                    <h5 class="font-serif fw-bold text-primary mb-0">
                        <i class="fa-solid fa-mug-saucer me-1"></i>
                        <c:choose>
                            <c:when test="${isAllStoresMode}">
                                KDS Barista: Toàn Hệ Thống (${allStores.size()} Chi Nhánh)
                            </c:when>
                            <c:otherwise>
                                KDS Barista: ${store.name}
                            </c:otherwise>
                        </c:choose>
                    </h5>
                </div>
                <div class="d-flex align-items-center gap-2 flex-wrap">
                    <small class="text-secondary">Chi nhánh:</small>
                    <div class="dropdown d-inline-block">
                        <button class="btn btn-dark-roast btn-sm border border-gold text-gold dropdown-toggle py-0 px-2 font-accent" type="button" data-bs-toggle="dropdown">
                            <c:choose>
                                <c:when test="${isAllStoresMode}">
                                    -- Tất Cả Chi Nhánh (Xem Toàn Chuỗi) --
                                </c:when>
                                <c:otherwise>
                                    ${store.name}
                                </c:otherwise>
                            </c:choose>
                        </button>
                        <ul class="dropdown-menu dropdown-menu-dark border-gold bg-espresso">
                            <li>
                                <a class="dropdown-item ${isAllStoresMode ? 'active text-gold' : 'text-primary'}"
                                   href="${pageContext.request.contextPath}/barista/kds">
                                    <i class="fa-solid fa-layer-group me-1 text-gold"></i> Tất Cả Chi Nhánh (Xem Toàn Chuỗi)
                                </a>
                            </li>
                            <li><hr class="dropdown-divider border-gold-subtle"></li>
                            <c:forEach var="st" items="${allStores}">
                                <li>
                                    <a class="dropdown-item ${!isAllStoresMode && store != null && st.id == store.id ? 'active text-gold' : 'text-primary'}" 
                                       href="${pageContext.request.contextPath}/barista/kds?storeId=${st.id}">
                                        <i class="fa-solid fa-location-dot me-1 text-gold"></i> ${st.name}
                                    </a>
                                </li>
                            </c:forEach>
                        </ul>
                    </div>
                </div>
            </div>

            <!-- Stats Metrics -->
            <div class="col-lg-5 col-md-6">
                <div class="d-flex flex-wrap gap-2 justify-content-md-center">
                    <span class="badge bg-dark-roast border border-gold text-gold px-2 py-2 font-accent">
                        <i class="fa-solid fa-clock-rotate-left me-1"></i> Chờ pha: <strong class="text-primary" id="statPending">${pendingCount}</strong>
                    </span>
                    <span class="badge bg-dark-roast border border-warning text-warning px-2 py-2 font-accent">
                        <i class="fa-solid fa-fire me-1"></i> Đang pha: <strong class="text-primary" id="statPreparing">${preparingCount}</strong>
                    </span>
                    <span class="badge bg-dark-roast border border-secondary text-primary px-2 py-2 font-accent">
                        🍽️ Tại bàn: <strong>${dineInCount}</strong>
                    </span>
                    <span class="badge bg-dark-roast border border-secondary text-primary px-2 py-2 font-accent">
                        🥤 Mang đi: <strong>${takeAwayCount}</strong>
                    </span>
                </div>
            </div>

            <!-- Action Controls: Audio chime, WFQ Priority Dispatch, Refresh -->
            <div class="col-lg-3 col-md-12 text-lg-end text-start">
                <div class="d-flex gap-2 justify-content-lg-end align-items-center">
                    <button type="button" id="wfqToggleBtn" class="btn btn-dark-roast border border-gold text-gold btn-sm rounded-2 px-3 font-accent" onclick="toggleWfqPriorityQueue()">
                        <i class="fa-solid fa-bolt me-1 text-gold"></i> <span id="wfqStatusText">WFQ Ưu Tiên</span>
                    </button>
                    <button type="button" id="chimeToggleBtn" class="btn btn-outline-gold btn-sm rounded-2 px-3" onclick="toggleSound()">
                        <i class="fa-solid fa-volume-high me-1"></i> <span id="chimeStatusText">Chuông</span>
                    </button>
                    <button type="button" class="btn btn-gold btn-sm rounded-2 px-3" onclick="location.reload()" title="Tải lại đơn hàng">
                        <i class="fa-solid fa-arrows-rotate"></i>
                    </button>
                </div>
            </div>
        </div>

        <c:if test="${isAllStoresMode}">
            <div class="alert alert-warning border border-warning mt-3 mb-0 py-2 px-3 small bg-dark-roast text-warning d-flex flex-wrap justify-content-between align-items-center gap-2">
                <span>
                    <i class="fa-solid fa-triangle-exclamation me-2"></i>
                    <strong>Đang xem tất cả chi nhánh:</strong> Toàn bộ đơn đang order từ mọi cơ sở đều hiển thị bên dưới. Hãy <strong>chọn đúng chi nhánh của quầy</strong> trước khi nhận pha để tránh làm nhầm món!
                </span>
                <span class="badge bg-warning text-dark font-accent fw-bold">CHỌN CHI NHÁNH ĐỂ THAO TÁC</span>
            </div>
        </c:if>

        <!-- WFQ Active Banner Alert -->
        <div id="wfqBanner" class="alert alert-dark border border-gold mt-3 mb-0 py-2 px-3 small d-none" style="background: rgba(222, 183, 106, 0.1);">
            <div class="d-flex justify-content-between align-items-center">
                <span><i class="fa-solid fa-brain text-gold me-2"></i><strong>Điều phối thông minh WFQ:</strong> Sắp xếp hàng đợi tối ưu theo VIP Tier (+35đ), Dine-in giữ crema (+15đ), và Anti-Starvation (+3.5đ/phút).</span>
                <span class="badge bg-gold text-dark font-accent fw-bold">ACTIVE</span>
            </div>
        </div>

        <!-- Order Type Filter Tabs -->
        <div class="border-top border-gold-subtle mt-3 pt-2 d-flex flex-wrap gap-2 align-items-center">
            <span class="small text-secondary me-2"><i class="fa-solid fa-filter me-1 text-gold"></i> Lọc đơn:</span>
            <button type="button" class="btn btn-sm btn-gold rounded-2 px-3 py-1 font-accent filter-btn active" data-filter="ALL" onclick="filterTickets('ALL', this)">
                Tất Cả (${not empty activeOrders ? activeOrders.size() : 0})
            </button>
            <button type="button" class="btn btn-sm btn-outline-gold rounded-2 px-3 py-1 font-accent filter-btn" data-filter="DINE_IN" onclick="filterTickets('DINE_IN', this)">
                🍽️ Tại Bàn (${dineInCount})
            </button>
            <button type="button" class="btn btn-sm btn-outline-gold rounded-2 px-3 py-1 font-accent filter-btn" data-filter="TAKE_AWAY" onclick="filterTickets('TAKE_AWAY', this)">
                🥤 Mang Đi (${takeAwayCount})
            </button>
            <button type="button" class="btn btn-sm btn-outline-gold rounded-2 px-3 py-1 font-accent filter-btn" data-filter="DELIVERY" onclick="filterTickets('DELIVERY', this)">
                🛵 Giao Hàng (${deliveryCount})
            </button>
        </div>
    </div>

    <!-- KDS Ticket Grid -->
    <div class="row g-3" id="kdsTicketGrid">
        <c:choose>
            <c:when test="${not empty activeOrders}">
                <c:forEach var="ord" items="${activeOrders}">
                    <div class="col-xxl-3 col-xl-4 col-md-6 ticket-col" id="ticket-${ord.id}" data-type="${ord.orderType}" data-status="${ord.status}">
                        <div class="card card-luxury h-100 border-gold shadow-lg kds-card type-${ord.orderType} ${ord.status == 'PREPARING' ? 'status-PREPARING' : ''}">
                            <!-- Ticket Header -->
                            <div class="card-header bg-dark-roast border-bottom border-gold d-flex flex-wrap justify-content-between align-items-center gap-1 py-2 px-3">
                                <div class="d-flex align-items-center flex-wrap gap-1">
                                    <span class="font-accent fw-bold text-gold fs-5">#${ord.orderCode}</span>
                                    <span class="badge ${ord.status == 'PREPARING' ? 'bg-warning text-dark' : (ord.status == 'PENDING' ? 'bg-info-subtle text-info border border-info-subtle' : 'bg-secondary text-primary')} small status-badge-${ord.id}">
                                        ${ord.status == 'PREPARING' ? 'Đang Pha' : (ord.status == 'PENDING' ? 'Đơn Mới' : 'Chờ Pha')}
                                    </span>
                                    <c:if test="${ord.store != null}">
                                        <span class="badge bg-espresso border border-gold-subtle text-gold small">
                                            <i class="fa-solid fa-store me-1"></i>${ord.store.name}
                                        </span>
                                    </c:if>
                                </div>
                                <div class="d-flex align-items-center gap-1">
                                    <c:choose>
                                        <c:when test="${ord.orderType == 'DINE_IN'}">
                                            <span class="badge bg-espresso border border-warning text-gold font-accent">🍽️ Tại Quán</span>
                                        </c:when>
                                        <c:when test="${ord.orderType == 'TAKE_AWAY'}">
                                            <span class="badge bg-espresso border border-warning text-warning font-accent">🥤 Mang Đi</span>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="badge bg-espresso border border-info text-info font-accent">🛵 Giao Hàng</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>

                            <!-- Ticket Body -->
                            <div class="card-body p-3 d-flex flex-column justify-content-between">
                                <div>
                                    <div class="d-flex justify-content-between align-items-center mb-2">
                                        <div class="small text-primary">
                                            <i class="fa-solid fa-user me-1 text-gold"></i><strong>${ord.recipientName}</strong> 
                                            <span class="text-secondary">(${ord.recipientPhone})</span>
                                        </div>
                                        <span class="badge bg-dark text-warning border border-secondary font-monospace kds-timer" data-timestamp="${ord.createdAt}">
                                            ⏱️ <span class="time-elapsed">00:00</span>
                                        </span>
                                    </div>

                                    <c:if test="${not empty ord.note}">
                                        <div class="alert alert-warning py-1 px-2 small mb-2 border-0 bg-warning-subtle text-dark rounded-2">
                                            <i class="fa-solid fa-note-sticky me-1 text-warning"></i> <strong>Lưu ý:</strong> ${ord.note}
                                        </div>
                                    </c:if>

                                    <div class="border-top border-secondary opacity-50 my-2"></div>
                                    
                                    <!-- Items List -->
                                    <ul class="list-unstyled mb-0">
                                        <c:forEach var="item" items="${ord.items}">
                                            <li class="py-2 border-bottom border-secondary border-opacity-25">
                                                <div class="d-flex justify-content-between align-items-start">
                                                    <span class="fw-bold text-primary">${item.quantity}x ${item.product.name}</span>
                                                    <span class="badge bg-espresso border border-gold-subtle text-gold small">
                                                        <c:choose>
                                                            <c:when test="${item.product != null && item.product.category != null && item.product.category.id == 3}">
                                                                ${item.productSize != null && item.productSize.name == '2' ? 'Hộp 2 Chiếc' : (item.productSize != null && item.productSize.name == '4' ? 'Hộp 4 Chiếc' : '1 Chiếc')}
                                                            </c:when>
                                                            <c:otherwise>
                                                                ${item.productSize != null ? item.productSize.name : 'Tiêu chuẩn'}
                                                            </c:otherwise>
                                                        </c:choose>
                                                    </span>
                                                </div>
                                                <div class="text-secondary small mt-1 d-flex flex-wrap gap-1">
                                                    <c:if test="${item.product == null || item.product.category == null || item.product.category.id != 3}">
                                                        <span class="badge bg-dark text-gold-subtle border border-dark-subtle font-monospace">${item.sugarLevel != null ? item.sugarLevel : 100}% Đường</span>
                                                        <span class="badge bg-dark text-info-subtle border border-dark-subtle font-monospace">${item.iceLevel != null ? item.iceLevel : 100}% Đá</span>
                                                    </c:if>
                                                    <c:forEach var="oit" items="${item.toppings}">
                                                        <span class="badge bg-gold-subtle border border-gold text-gold font-accent">
                                                            + ${oit.topping != null ? oit.topping.name : 'Topping'}
                                                        </span>
                                                    </c:forEach>
                                                </div>
                                                <c:if test="${not empty item.note}">
                                                    <small class="text-warning d-block mt-1"><i class="fa-regular fa-note-sticky me-1"></i>${item.note}</small>
                                                </c:if>
                                            </li>
                                        </c:forEach>
                                    </ul>
                                </div>

                                <!-- Action Buttons -->
                                <div class="mt-3 pt-2 border-top border-gold-subtle d-flex gap-2">
                                    <c:choose>
                                        <c:when test="${isAllStoresMode}">
                                            <a href="${pageContext.request.contextPath}/barista/kds?storeId=${ord.store.id}"
                                               class="btn btn-outline-gold btn-sm w-100 font-accent fw-bold">
                                                <i class="fa-solid fa-store me-1"></i> Chọn ${ord.store != null ? ord.store.name : 'chi nhánh'} để pha
                                            </a>
                                        </c:when>
                                        <c:otherwise>
                                            <button type="button" class="btn btn-outline-warning btn-sm flex-grow-1 font-accent fw-bold btn-prepare-${ord.id} ${ord.status == 'PREPARING' ? 'd-none' : ''}" 
                                                    onclick="markPreparing(${ord.id})">
                                                <i class="fa-solid fa-fire me-1"></i> Nhận Pha
                                            </button>
                                            <button type="button" class="btn btn-gold btn-sm flex-grow-1 font-accent fw-bold btn-complete-${ord.id}" 
                                                    onclick="markCompleted(${ord.id})" ${ord.status != 'PREPARING' ? 'disabled' : ''}>
                                                <i class="fa-solid fa-check-double me-1"></i> Pha Xong
                                            </button>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                        </div>
                    </div>
                </c:forEach>
            </c:when>
            <c:otherwise>
                <div class="col-12 text-center py-5" id="emptyQueueMsg">
                    <div class="p-5 card-luxury border-gold rounded-4 d-inline-block shadow-lg" style="max-width: 520px;">
                        <i class="fa-solid fa-mug-hot text-gold fs-1 mb-3 d-block opacity-75"></i>
                        <h4 class="font-serif text-primary fw-bold mb-2">Hàng Đợi Pha Chế Đang Trống</h4>
                        <p class="text-secondary small mb-0">
                            <c:choose>
                                <c:when test="${isAllStoresMode}">
                                    Hiện chưa có đơn hàng nào đang chờ pha chế trên toàn hệ thống.
                                </c:when>
                                <c:otherwise>
                                    Tất cả đơn hàng tại chi nhánh <strong>${store.name}</strong> đã được phục vụ trọn vẹn.
                                </c:otherwise>
                            </c:choose>
                        </p>
                    </div>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <!-- Web Audio API Synthesizer & Client Logic -->
    <script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/@stomp/stompjs@7.0.0/bundles/stomp.umd.min.js"></script>
    <script>
        function escKdsHtml(val) {
            return String(val == null ? '' : val)
                .replace(/&/g, '&amp;')
                .replace(/</g, '&lt;')
                .replace(/>/g, '&gt;')
                .replace(/"/g, '&quot;');
        }
        let soundEnabled = true;

        // Pleasant dual-tone Barista audio chime (Web Audio API, no external mp3 needed)
        function playChime(success = false) {
            if (!soundEnabled) return;
            try {
                const AudioContext = window.AudioContext || window.webkitAudioContext;
                if (!AudioContext) return;
                const ctx = new AudioContext();
                
                const now = ctx.currentTime;
                const osc1 = ctx.createOscillator();
                const gain1 = ctx.createGain();
                
                osc1.type = 'sine';
                osc1.frequency.setValueAtTime(success ? 587.33 : 440.0, now); // D5 or A4
                osc1.frequency.exponentialRampToValueAtTime(success ? 880.0 : 659.25, now + 0.15); // A5 or E5
                
                gain1.gain.setValueAtTime(0.2, now);
                gain1.gain.exponentialRampToValueAtTime(0.001, now + 0.4);
                
                osc1.connect(gain1);
                gain1.connect(ctx.destination);
                
                osc1.start(now);
                osc1.stop(now + 0.4);
            } catch (e) {
                // Browser autoplay policy defers Web Audio until first user interaction
            }
        }

        function toggleSound() {
            soundEnabled = !soundEnabled;
            const btn = document.getElementById('chimeToggleBtn');
            const txt = document.getElementById('chimeStatusText');
            if (soundEnabled) {
                btn.classList.replace('btn-outline-secondary', 'btn-outline-gold');
                txt.textContent = 'Chuông: BẬT';
                playChime(true);
            } else {
                btn.classList.replace('btn-outline-gold', 'btn-outline-secondary');
                txt.textContent = 'Chuông: TẮT';
            }
        }

        // Filter tickets by order type
        function filterTickets(type, btn) {
            document.querySelectorAll('.filter-btn').forEach(b => {
                b.classList.remove('btn-gold', 'active');
                b.classList.add('btn-outline-gold');
            });
            btn.classList.remove('btn-outline-gold');
            btn.classList.add('btn-gold', 'active');

            const tickets = document.querySelectorAll('.ticket-col');
            tickets.forEach(t => {
                if (type === 'ALL' || t.getAttribute('data-type') === type) {
                    t.style.display = 'block';
                } else {
                    t.style.display = 'none';
                }
            });
        }

        const currentKdsStoreId = '${store != null ? store.id : ""}';

        // Mark as preparing
        function markPreparing(orderId) {
            if (!currentKdsStoreId) {
                showKdsToast('Vui lòng chọn đúng chi nhánh của quầy ở danh sách Chi nhánh phía trên trước khi nhận pha chế.', 'warning');
                return;
            }
            fetch('${pageContext.request.contextPath}/barista/orders/' + orderId + '/status?status=PREPARING&storeId=' + encodeURIComponent(currentKdsStoreId), {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể chuyển sang Đang Pha');
                }
                const ticket = document.getElementById('ticket-' + orderId);
                if (ticket) {
                    const card = ticket.querySelector('.kds-card');
                    card.classList.add('status-PREPARING');
                    const badge = ticket.querySelector('.status-badge-' + orderId);
                    if (badge) {
                        badge.className = 'badge bg-warning text-dark small status-badge-' + orderId;
                        badge.textContent = 'Đang Pha';
                    }
                    const btn = ticket.querySelector('.btn-prepare-' + orderId);
                    if (btn) btn.classList.add('d-none');
                    const doneBtn = ticket.querySelector('.btn-complete-' + orderId);
                    if (doneBtn) doneBtn.disabled = false;
                }
                playChime(false);
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Lỗi cập nhật trạng thái đơn hàng');
            });
        }

        function showKdsToast(message, type) {
            const existing = document.getElementById('kdsToastNotice');
            if (existing) existing.remove();
            const toast = document.createElement('div');
            toast.id = 'kdsToastNotice';
            toast.className = 'position-fixed top-0 start-50 translate-middle-x mt-3 p-3 rounded-3 shadow-lg border bg-espresso '
                + (type === 'warning' ? 'border-warning text-warning' : 'border-gold text-gold');
            toast.style.zIndex = '9999';
            toast.style.maxWidth = 'min(420px, calc(100vw - 24px))';
            toast.innerHTML = '<div class="d-flex align-items-center gap-2 small fw-semibold"><i class="fa-solid fa-circle-info"></i><span></span></div>';
            toast.querySelector('span').textContent = message;
            document.body.appendChild(toast);
            setTimeout(() => { toast.remove(); }, 3800);
        }

        // Mark as completed
        function markCompleted(orderId) {
            if (!currentKdsStoreId) {
                showKdsToast('Vui lòng chọn đúng chi nhánh của quầy ở danh sách Chi nhánh phía trên trước khi hoàn tất đơn.', 'warning');
                return;
            }
            fetch('${pageContext.request.contextPath}/barista/orders/' + orderId + '/status?status=COMPLETED&storeId=' + encodeURIComponent(currentKdsStoreId), {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể hoàn tất đơn hàng');
                }
                playChime(true);
                const ticket = document.getElementById('ticket-' + orderId);
                if (ticket) {
                    ticket.style.transform = 'scale(0.95)';
                    ticket.style.opacity = '0';
                    ticket.style.transition = 'all 0.3s ease';
                    setTimeout(() => {
                        ticket.remove();
                        const remaining = document.querySelectorAll('.ticket-col').length;
                        if (remaining === 0) {
                            location.reload();
                        }
                    }, 300);
                }
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Lỗi hoàn tất đơn hàng');
            });
        }

        // WFQ Priority Dispatching Algorithm Hook
        let isWfqActive = false;
        function toggleWfqPriorityQueue() {
            if (!currentKdsStoreId) {
                showKdsToast('Hãy chọn một chi nhánh cụ thể ở mục Chi nhánh phía trên để bật sắp xếp ưu tiên WFQ cho quầy của bạn.', 'warning');
                const storeBtn = document.querySelector('.dropdown > button[data-bs-toggle="dropdown"]');
                if (storeBtn) {
                    storeBtn.focus();
                    storeBtn.classList.add('shadow-gold');
                    setTimeout(() => storeBtn.classList.remove('shadow-gold'), 2200);
                }
                return;
            }
            const btn = document.getElementById('wfqToggleBtn');
            const banner = document.getElementById('wfqBanner');
            const container = document.getElementById('kdsTicketGrid');
            if (!container) return;

            if (isWfqActive) {
                isWfqActive = false;
                btn.className = 'btn btn-dark-roast border border-gold text-gold btn-sm rounded-2 px-3 font-accent';
                if (banner) banner.classList.add('d-none');
                location.reload();
                return;
            }

            btn.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> Đang tối ưu...';
            fetch('${pageContext.request.contextPath}/barista/kds/queue-optimization/' + encodeURIComponent(currentKdsStoreId), { credentials: 'include' })
                .then(res => {
                    if (!res.ok) throw new Error('HTTP ' + res.status);
                    return res.json();
                })
                .then(res => {
                    btn.innerHTML = '<i class="fa-solid fa-check me-1 text-success"></i> WFQ BẬT';
                    btn.className = 'btn btn-gold btn-sm rounded-2 px-3 font-accent fw-bold';
                    isWfqActive = true;
                    if (banner) banner.classList.remove('d-none');

                    if (res.success && res.data && res.data.length > 0) {
                        res.data.forEach(item => {
                            const ticket = document.getElementById('ticket-' + item.orderId);
                            if (ticket) {
                                container.appendChild(ticket); // Re-append in sorted order

                                // Inject or update Priority Tag badge (avoiding EL inside JSP template literals)
                                let badgeWrap = ticket.querySelector('.wfq-priority-pill');
                                if (!badgeWrap) {
                                    badgeWrap = document.createElement('div');
                                    badgeWrap.className = 'wfq-priority-pill d-flex justify-content-between align-items-center bg-dark-roast border border-gold rounded px-2 py-1 mb-2 font-accent';
                                    const cardBody = ticket.querySelector('.card-body');
                                    if (cardBody) cardBody.insertBefore(badgeWrap, cardBody.firstChild);
                                }
                                badgeWrap.innerHTML =
                                    '<span class="small text-gold fw-bold"><i class="fa-solid fa-fire me-1"></i>Điểm: ' + escKdsHtml(item.priorityScore) + ' (' + escKdsHtml(item.customerTier) + ')</span>' +
                                    '<span class="badge bg-gold-subtle text-gold small">ETA: ~' + escKdsHtml(item.estimatedWaitEtaMinutes) + ' phút</span>';
                            }
                        });
                    }
                })
                .catch(err => {
                    console.error('Lỗi gọi thuật toán WFQ:', err);
                    btn.innerHTML = '<i class="fa-solid fa-bolt me-1 text-gold"></i> WFQ Ưu Tiên';
                });
        }

        // Realtime Elapsed Timer computed accurately from order createdAt (+07:00 VN time)
        function syncKdsElapsedTimers() {
            const nowMs = Date.now();
            document.querySelectorAll('.kds-timer').forEach(el => {
                const rawTs = (el.getAttribute('data-timestamp') || '').trim();
                const txt = el.querySelector('.time-elapsed');
                if (!txt) return;
                let diffSec = 0;
                if (rawTs) {
                    const normalizedTs = rawTs.includes('Z') || rawTs.includes('+') ? rawTs : (rawTs + '+07:00');
                    const parsedMs = Date.parse(normalizedTs);
                    if (!Number.isNaN(parsedMs)) {
                        diffSec = Math.max(0, Math.floor((nowMs - parsedMs) / 1000));
                    }
                }
                const mins = Math.floor(diffSec / 60);
                const secs = diffSec % 60;
                txt.textContent = (mins < 10 ? '0' : '') + mins + ':' + (secs < 10 ? '0' : '') + secs;
                if (mins >= 10) {
                    el.classList.add('delayed');
                }
            });
        }
        syncKdsElapsedTimers();
        const kdsElapsedTimer = setInterval(syncKdsElapsedTimers, 1000);
        window.addEventListener('beforeunload', () => clearInterval(kdsElapsedTimer));

        // Live KDS STOMP WebSocket subscription for incoming tickets & status sync
        (function initKdsWebSocket() {
            const statusEl = document.getElementById('stompStatus');
            const allStoreIds = [<c:forEach var="st" items="${allStores}" varStatus="stLoop">${st.id}${!stLoop.last ? ',' : ''}</c:forEach>];
            const subscribedStoreIds = currentKdsStoreId ? [currentKdsStoreId] : allStoreIds;
            if (!window.StompJs || !window.SockJS || subscribedStoreIds.length === 0) return;

            const client = new window.StompJs.Client({
                webSocketFactory: function () {
                    return new window.SockJS('${pageContext.request.contextPath}/ws-utecoffe');
                },
                reconnectDelay: 5000,
                onConnect: function () {
                    if (statusEl) {
                        statusEl.className = 'badge bg-success-subtle border border-success text-success px-3 py-2';
                        statusEl.innerHTML = '<i class="fa-solid fa-satellite-dish me-1"></i> STOMP Realtime: Đã Kết Nối';
                    }
                    subscribedStoreIds.forEach(function (sid) {
                        client.subscribe('/topic/kds/' + sid, function (message) {
                            try {
                                const payload = JSON.parse(message.body || '{}');
                                if (payload && payload.type === 'NEW_ORDER') {
                                    playChime(true);
                                    setTimeout(() => location.reload(), 650);
                                } else if (payload && payload.orderCode) {
                                    setTimeout(() => location.reload(), 500);
                                }
                            } catch (e) {
                                console.warn('KDS STOMP parse note:', e);
                            }
                        });
                    });
                },
                onStompError: function () {
                    if (statusEl) {
                        statusEl.className = 'badge bg-warning-subtle border border-warning text-warning px-3 py-2';
                        statusEl.innerHTML = '<i class="fa-solid fa-rotate me-1 fa-spin"></i> STOMP: Đang Kết Nối Lại';
                    }
                },
                onWebSocketClose: function () {
                    if (statusEl) {
                        statusEl.className = 'badge bg-warning-subtle border border-warning text-warning px-3 py-2';
                        statusEl.innerHTML = '<i class="fa-solid fa-rotate me-1 fa-spin"></i> STOMP: Đang Kết Nối Lại';
                    }
                }
            });

            client.activate();
            window.addEventListener('beforeunload', function () {
                try { client.deactivate(); } catch (e) {}
            });
        })();
    </script>
</body>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Quản Lý Khuyến Mãi & Voucher - UTECoffe Admin</title>
</head>
<body>
    <div class="d-flex justify-content-between align-items-center mb-3">
        <div>
            <h5 class="fw-semibold text-primary mb-0" style="font-family: var(--font-sans); font-size: 1.05rem;">Chương trình khuyến mãi &amp; mã ưu đãi</h5>
            <small class="text-secondary" style="font-size: 0.75rem;">Thiết lập chính sách voucher, ưu đãi hội viên UTEClub và chiến dịch kích cầu</small>
        </div>
        <div class="d-flex gap-2">
            <button class="btn btn-gold btn-sm rounded-2 px-2.5 py-1 font-sans" style="font-size: 0.78rem;" data-bs-toggle="modal" data-bs-target="#createCouponModal">
                <i class="fa-solid fa-plus me-1"></i> Tạo Mã Mới
            </button>
        </div>
    </div>

    <!-- Quick Stats Strip -->
    <div class="row g-2.5 mb-3">
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="text-secondary fw-semibold small" style="font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.03em;">Tổng mã phát hành</span>
                    <div class="fw-bold text-primary mb-0" style="font-family: var(--font-sans); font-size: 1.35rem; font-variant-numeric: tabular-nums;">${coupons.size()} mã</div>
                </div>
                <div class="d-flex align-items-center justify-content-center rounded-2" style="width: 32px; height: 32px; background: rgba(222, 183, 106, 0.12); color: var(--gold-primary);">
                    <i class="fa-solid fa-tags" style="font-size: 0.88rem;"></i>
                </div>
            </div>
        </div>
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="text-secondary fw-semibold small" style="font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.03em;">Đang áp dụng</span>
                    <div class="fw-bold text-success mb-0" style="font-family: var(--font-sans); font-size: 1.35rem; font-variant-numeric: tabular-nums;">${activeCouponCount != null ? activeCouponCount : coupons.size()} / ${coupons.size()} Đang Chạy</div>
                </div>
                <div class="d-flex align-items-center justify-content-center rounded-2" style="width: 32px; height: 32px; background: rgba(25, 135, 84, 0.12); color: #198754;">
                    <i class="fa-solid fa-circle-check" style="font-size: 0.88rem;"></i>
                </div>
            </div>
        </div>
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="text-secondary fw-semibold small" style="font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.03em;">Phân hạng áp dụng</span>
                    <div class="fw-bold text-gold mb-0" style="font-family: var(--font-sans); font-size: 1.35rem;">Đồng, Bạc, Vàng, KC</div>
                </div>
                <div class="d-flex align-items-center justify-content-center rounded-2" style="width: 32px; height: 32px; background: rgba(222, 183, 106, 0.12); color: var(--gold-primary);">
                    <i class="fa-solid fa-crown" style="font-size: 0.88rem;"></i>
                </div>
            </div>
        </div>
    </div>

    <!-- Coupons Table -->
    <div class="card-luxury p-4 border-gold shadow-lg mb-4">
        <div class="table-responsive">
            <table class="table table-luxury align-middle">
                <thead>
                    <tr>
                        <th>Mã Voucher</th>
                        <th>Chương Trình</th>
                        <th>Loại Giảm</th>
                        <th>Mức Giảm</th>
                        <th>Đơn Tối Thiểu</th>
                        <th>Lượt Đã Dùng</th>
                        <th>Trạng Thái</th>
                        <th class="text-end">Thao Tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="c" items="${coupons}">
                        <tr id="coupon-row-${c.id}">
                            <td>
                                <span class="badge bg-espresso border border-gold text-gold fs-6 font-monospace px-2 py-1">
                                    ${c.code}
                                </span>
                            </td>
                            <td>
                                <div class="fw-bold text-primary">${c.title}</div>
                                <small class="text-secondary">${not empty c.description ? c.description : 'Ưu đãi dành cho thành viên'}</small>
                            </td>
                            <td>
                                <span class="badge bg-dark-roast border border-secondary text-secondary small">
                                    ${c.discountType == 'PERCENTAGE' ? 'Phần Trăm (%)' : 'Cố Định (VNĐ)'}
                                </span>
                            </td>
                            <td>
                                <span class="text-gold fw-bold">
                                    <c:choose>
                                        <c:when test="${c.discountType == 'PERCENTAGE'}">
                                            Giảm ${c.discountValue}%
                                        </c:when>
                                        <c:otherwise>
                                            Giảm <fmt:formatNumber value="${c.discountValue}" pattern="#,##0"/> VNĐ
                                        </c:otherwise>
                                    </c:choose>
                                </span>
                            </td>
                            <td class="text-primary small">
                                <fmt:formatNumber value="${c.minOrderValue}" pattern="#,##0"/> VNĐ
                            </td>
                            <td>
                                <div class="small text-secondary mb-1">${c.usedCount != null ? c.usedCount : 0} / ${c.usageLimit != null ? c.usageLimit : '∞'} lượt</div>
                                <c:set var="couponPct" value="${(c.usageLimit != null && c.usageLimit > 0 && c.usedCount != null) ? ((c.usedCount * 100.0) / c.usageLimit) : 0}"/>
                                <fmt:formatNumber var="couponPctNum" value="${couponPct > 100 ? 100 : couponPct}" maxFractionDigits="1"/>
                                <div class="progress" style="height: 6px; width: 92px; background: rgba(179, 140, 64, 0.22); border-radius: 999px;">
                                    <div class="progress-bar bg-warning" role="progressbar" style="width: ${couponPctNum}%; border-radius: 999px;"></div>
                                </div>
                            </td>
                            <td>
                                <span class="badge ${c.isActive ? 'bg-success-subtle text-success border border-success' : 'bg-secondary text-primary'} px-2 py-1">
                                    ${c.isActive ? 'Đang Chạy' : 'Tạm Dừng'}
                                </span>
                            </td>
                            <td class="text-end">
                                <button type="button" class="btn btn-outline-gold btn-sm rounded-pill px-3" onclick="toggleCoupon(${c.id})">
                                    <i class="fa-solid fa-power-off me-1"></i> ${c.isActive ? 'Tạm Dừng' : 'Bật Lại'}
                                </button>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </div>

    <!-- Modal Create Coupon -->
    <div class="modal fade" id="createCouponModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content card-luxury border-gold bg-espresso text-primary shadow-lg">
                <div class="modal-header border-gold pb-3">
                    <h5 class="modal-title font-serif text-primary fw-bold">
                        <i class="fa-solid fa-tags me-2"></i>Tạo Mã Khuyến Mãi Mới
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <form id="createCouponForm" onsubmit="handleCreateCoupon(event)">
                    <div class="modal-body p-4">
                        <div class="mb-3">
                            <label class="form-label text-gold small fw-bold">Mã Khuyến Mãi (Code):</label>
                            <input type="text" name="code" class="form-control form-control-luxury text-uppercase font-monospace" placeholder="VD: SUMMER2026" required>
                        </div>
                        <div class="mb-3">
                            <label class="form-label text-gold small fw-bold">Tiêu Đề Ưu Đãi:</label>
                            <input type="text" name="title" class="form-control form-control-luxury" placeholder="VD: Giảm 20k Đơn Đầu Tiên" required>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label text-gold small fw-bold">Loại Giảm:</label>
                                <select name="discountType" class="form-select form-select-luxury">
                                    <option value="PERCENTAGE">Phần Trăm (%)</option>
                                    <option value="FIXED_AMOUNT">Tiền Mặt (VNĐ)</option>
                                </select>
                            </div>
                            <div class="col-6">
                                <label class="form-label text-gold small fw-bold">Giá Trị Giảm:</label>
                                <input type="number" name="discountValue" class="form-control form-control-luxury" placeholder="VD: 15 hoặc 20000" required>
                            </div>
                        </div>
                        <div class="row g-2 mb-3">
                            <div class="col-6">
                                <label class="form-label text-gold small fw-bold">Đơn Tối Thiểu (VNĐ):</label>
                                <input type="number" name="minOrderValue" class="form-control form-control-luxury" placeholder="VD: 50000" value="0">
                            </div>
                            <div class="col-6">
                                <label class="form-label text-gold small fw-bold">Giới Hạn Lượt Dùng:</label>
                                <input type="number" name="usageLimit" class="form-control form-control-luxury" placeholder="VD: 1000" value="1000">
                            </div>
                        </div>
                    </div>
                    <div class="modal-footer border-gold pt-3">
                        <button type="button" class="btn btn-outline-secondary btn-sm rounded-pill px-3" data-bs-dismiss="modal">Hủy</button>
                        <button type="submit" class="btn btn-gold btn-sm rounded-pill px-4 font-accent fw-bold">Lưu &amp; Kích Hoạt</button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <script>
        function toggleCoupon(id) {
            fetch('${pageContext.request.contextPath}/admin/coupons/' + id + '/toggle', {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể đổi trạng thái mã ưu đãi');
                }
                location.reload();
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Có lỗi xảy ra khi cập nhật mã ưu đãi');
            });
        }

        function handleCreateCoupon(e) {
            e.preventDefault();
            const form = e.target;
            const formData = new FormData(form);
            const params = new URLSearchParams(formData);

            fetch('${pageContext.request.contextPath}/admin/coupons/create', {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' },
                body: params
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể tạo mã khuyến mãi');
                }
                alert('Đã tạo mã khuyến mãi thành công: ' + body.code);
                location.reload();
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Lỗi khi tạo mã khuyến mãi');
            });
        }
    </script>
</body>

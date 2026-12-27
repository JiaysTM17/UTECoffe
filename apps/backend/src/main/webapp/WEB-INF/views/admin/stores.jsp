<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Quản Lý Chi Nhánh & Đặt Bàn - UTECoffe Admin</title>
</head>
<body>
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
            <h5 class="fw-semibold text-primary mb-0" style="font-family: var(--font-sans); font-size: 1.05rem;">Hệ thống ${stores.size()} chi nhánh &amp; sơ đồ bàn</h5>
            <small class="text-secondary" style="font-size: 0.75rem;">Quản trị vận hành thực tế cơ sở, thêm chi nhánh mới, đồng bộ bàn phục vụ và tiếp nhận đặt chỗ trực tuyến</small>
        </div>
        <div class="d-flex align-items-center gap-2 flex-wrap">
            <span class="badge bg-dark-roast border border-gold-subtle text-gold px-2.5 py-2 font-sans rounded-2" style="font-size: 0.75rem;">
                <i class="fa-solid fa-store me-1"></i> ${activeStoreCount != null ? activeStoreCount : stores.size()} Cơ sở đang hoạt động
            </span>
            <button type="button" class="btn btn-gold btn-sm font-sans fw-semibold rounded-2 px-3 py-1.5" data-bs-toggle="modal" data-bs-target="#addStoreModal" style="font-size: 0.8rem;">
                <i class="fa-solid fa-plus me-1"></i> Thêm Chi Nhánh Mới
            </button>
        </div>
    </div>

    <c:if test="${param.success == 'create'}">
        <div class="alert alert-success border-0 bg-success-subtle text-success small py-2 px-3 rounded-3 mb-3">
            <i class="fa-solid fa-circle-check me-1"></i> Đã thêm chi nhánh mới kèm sơ đồ bàn &amp; kho nguyên liệu mặc định, đồng bộ lên toàn bộ hệ thống!
        </div>
    </c:if>
    <c:if test="${param.success == 'update'}">
        <div class="alert alert-success border-0 bg-success-subtle text-success small py-2 px-3 rounded-3 mb-3">
            <i class="fa-solid fa-circle-check me-1"></i> Đã cập nhật thông tin chi nhánh và đồng bộ toàn hệ thống!
        </div>
    </c:if>

    <!-- Dynamic Store Cards -->
    <div class="row g-3 mb-4">
        <c:forEach var="store" items="${stores}">
            <div class="col-lg-4 col-md-6">
                <div class="card-luxury p-3 p-md-3.5 h-100 border-gold shadow-sm d-flex flex-column justify-content-between">
                    <div>
                        <div class="d-flex justify-content-between align-items-start mb-2">
                            <h6 class="fw-semibold text-primary mb-0 text-truncate" style="font-family: var(--font-sans); font-size: 0.92rem;" title="${store.name}">
                                ${store.name}
                            </h6>
                            <span class="badge ${store.isActive ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-secondary text-primary'} small font-sans flex-shrink-0 ms-2" style="font-size: 0.68rem; padding: 2px 6px;">
                                ${store.isActive ? 'Hoạt Động' : 'Tạm Đóng'}
                            </span>
                        </div>
                        <p class="small text-secondary mb-1.5 text-truncate" style="font-size: 0.75rem;" title="${store.address}">
                            <i class="fa-solid fa-location-dot me-1.5 text-gold"></i>${store.address}
                        </p>
                        <p class="small text-secondary mb-1.5" style="font-size: 0.75rem;">
                            <i class="fa-solid fa-phone me-1.5 text-gold"></i>${store.phoneNumber}
                        </p>
                        <p class="small text-secondary mb-2" style="font-size: 0.75rem;">
                            <i class="fa-regular fa-clock me-1.5 text-gold"></i>${store.openingTime} - ${store.closingTime}
                        </p>
                    </div>
                    <div class="pt-2.5 border-top border-gold-subtle mt-auto d-flex flex-wrap gap-2">
                        <a href="${pageContext.request.contextPath}/barista/kds?storeId=${store.id}" target="_blank" class="btn btn-sm btn-outline-warning flex-grow-1 font-sans rounded-2 py-1" style="font-size: 0.76rem;">
                            <i class="fa-solid fa-mug-saucer me-1"></i> Mở KDS
                        </a>
                        <button type="button" class="btn btn-sm btn-outline-gold font-sans rounded-2 py-1 px-2"
                                style="font-size: 0.76rem;"
                                data-id="${store.id}"
                                data-name="${store.name}"
                                data-address="${store.address}"
                                data-phone="${store.phoneNumber}"
                                data-open="${store.openingTime}"
                                data-close="${store.closingTime}"
                                data-lat="${store.latitude}"
                                data-lng="${store.longitude}"
                                onclick="openEditStoreModal(this)">
                            <i class="fa-solid fa-pen"></i>
                        </button>
                        <button type="button" class="btn btn-sm ${store.isActive ? 'btn-outline-danger' : 'btn-outline-success'} font-sans rounded-2 py-1 px-2"
                                style="font-size: 0.76rem;"
                                title="${store.isActive ? 'Tạm đóng chi nhánh' : 'Mở lại chi nhánh'}"
                                onclick="toggleStoreStatus(${store.id})">
                            <i class="fa-solid ${store.isActive ? 'fa-power-off' : 'fa-play'}"></i>
                        </button>
                    </div>
                </div>
            </div>
        </c:forEach>
    </div>

    <!-- Table Management & Online Reservations Section -->
    <div class="card-luxury p-4 border-gold shadow-lg mb-4">
        <div class="d-flex flex-wrap justify-content-between align-items-center mb-4 pb-2 border-bottom border-gold">
            <div>
                <h5 class="font-serif fw-bold text-primary mb-0">
                    <i class="fa-solid fa-chair me-2"></i>Tiếp Nhận Đặt Bàn Trực Tuyến &amp; Điều Phối Chỗ Ngồi
                </h5>
                <small class="text-secondary">Khách hàng đặt bàn từ website theo từng khung giờ và khu vực ưa thích</small>
            </div>
            <div class="d-flex gap-2 mt-2 mt-md-0">
                <span class="badge bg-dark-roast border border-secondary text-primary px-3 py-2 font-accent">
                    Tổng: <strong>${reservations.size()}</strong> lượt đặt
                </span>
            </div>
        </div>

        <c:choose>
            <c:when test="${not empty reservations}">
                <div class="table-responsive">
                    <table class="table table-luxury align-middle">
                        <thead>
                            <tr>
                                <th>Mã Đặt</th>
                                <th>Khách Hàng</th>
                                <th>Chi Nhánh</th>
                                <th>Số Khách</th>
                                <th>Thời Gian Hẹn</th>
                                <th>Ghi Chú / Khu Vực</th>
                                <th>Trạng Thái</th>
                                <th class="text-end">Xử Lý</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="res" items="${reservations}">
                                <tr id="res-row-${res.id}">
                                    <td class="font-monospace fw-bold text-gold">#${res.reservationCode}</td>
                                    <td>
                                        <div class="fw-bold text-primary">${res.user != null ? res.user.fullName : 'Khách vãng lai'}</div>
                                        <small class="text-secondary">${res.user != null ? res.user.phoneNumber : ''}</small>
                                    </td>
                                    <td><span class="badge bg-dark-roast border border-secondary text-primary">${res.store.name}</span></td>
                                    <td><span class="fw-bold text-gold">${res.guestCount} Khách</span></td>
                                    <td>
                                        <div class="small text-primary font-monospace">${not empty res.formattedReservationTime ? res.formattedReservationTime : res.reservationTime}</div>
                                    </td>
                                    <td>
                                        <span class="badge bg-espresso border border-gold-subtle text-gold small">${res.assignedZoneName}</span>
                                        <c:if test="${not empty res.note}">
                                            <small class="text-secondary d-block mt-1">${res.note}</small>
                                        </c:if>
                                    </td>
                                    <td>
                                        <span class="badge ${res.status == 'CONFIRMED' ? 'bg-success' : (res.status == 'COMPLETED' ? 'bg-primary' : (res.status == 'CANCELLED' ? 'bg-danger' : 'bg-warning text-dark'))} px-2 py-1" id="res-status-badge-${res.id}">
                                            <c:choose>
                                                <c:when test="${res.status == 'CONFIRMED'}">Đã Xác Nhận</c:when>
                                                <c:when test="${res.status == 'COMPLETED'}">Đã Phục Vụ</c:when>
                                                <c:when test="${res.status == 'CANCELLED'}">Đã Hủy</c:when>
                                                <c:otherwise>Chờ Duyệt</c:otherwise>
                                            </c:choose>
                                        </span>
                                    </td>
                                    <td class="text-end">
                                        <div class="btn-group btn-group-sm">
                                            <c:if test="${res.status != 'CONFIRMED' && res.status != 'COMPLETED' && res.status != 'CANCELLED'}">
                                                <button type="button" class="btn btn-outline-success btn-sm" title="Xác nhận giữ chỗ" onclick="updateResStatus(${res.id}, 'CONFIRMED')">
                                                    <i class="fa-solid fa-check"></i> Duyệt
                                                </button>
                                            </c:if>
                                            <c:if test="${res.status == 'CONFIRMED'}">
                                                <button type="button" class="btn btn-outline-primary btn-sm" title="Hoàn tất phục vụ" onclick="updateResStatus(${res.id}, 'COMPLETED')">
                                                    <i class="fa-solid fa-check-double"></i> Xong
                                                </button>
                                            </c:if>
                                            <c:if test="${res.status != 'CANCELLED' && res.status != 'COMPLETED'}">
                                                <button type="button" class="btn btn-outline-danger btn-sm" title="Hủy bàn" onclick="updateResStatus(${res.id}, 'CANCELLED')">
                                                    <i class="fa-solid fa-xmark"></i>
                                                </button>
                                            </c:if>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:when>
            <c:otherwise>
                <div class="text-center py-4">
                    <i class="fa-solid fa-calendar-check text-gold fs-2 mb-2 d-block opacity-50"></i>
                    <p class="text-secondary small mb-0">Chưa có lịch đặt bàn trực tuyến nào đang chờ xử lý.</p>
                </div>
            </c:otherwise>
        </c:choose>
    </div>

    <!-- Add Store Modal -->
    <div class="modal fade" id="addStoreModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content card-luxury bg-espresso border border-gold shadow-lg" style="background-color: var(--bg-secondary) !important;">
                <div class="modal-header border-bottom border-gold-subtle">
                    <h5 class="modal-title font-serif fw-bold text-gold">
                        <i class="fa-solid fa-store me-2"></i>Thêm Chi Nhánh Mới
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <form action="${pageContext.request.contextPath}/admin/stores/create" method="post">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <div class="modal-body d-flex flex-column gap-3">
                        <div>
                            <label class="form-label small text-gold fw-bold">Tên Chi Nhánh *</label>
                            <input type="text" name="name" class="form-control form-control-luxury" placeholder="VD: UTECoffe Phú Nhuận Flagship" required>
                        </div>
                        <div>
                            <label class="form-label small text-gold fw-bold">Địa Chỉ Chi Nhánh *</label>
                            <input type="text" name="address" class="form-control form-control-luxury" placeholder="VD: 120 Phan Xích Long, Q. Phú Nhuận, TP.HCM" required>
                        </div>
                        <div class="row g-2">
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Hotline / SĐT</label>
                                <input type="text" name="phoneNumber" class="form-control form-control-luxury" value="1900 2026">
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Giờ Mở Cửa</label>
                                <input type="time" name="openingTime" class="form-control form-control-luxury" value="07:00" required>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Giờ Đóng Cửa</label>
                                <input type="time" name="closingTime" class="form-control form-control-luxury" value="22:30" required>
                            </div>
                        </div>
                        <div class="row g-2">
                            <div class="col-md-6">
                                <label class="form-label small text-secondary fw-semibold">Vĩ độ (Latitude)</label>
                                <input type="number" step="0.0001" name="latitude" class="form-control form-control-luxury" value="10.7995">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label small text-secondary fw-semibold">Kinh độ (Longitude)</label>
                                <input type="number" step="0.0001" name="longitude" class="form-control form-control-luxury" value="106.6805">
                            </div>
                        </div>
                    </div>
                    <div class="modal-footer border-top border-gold-subtle">
                        <button type="button" class="btn btn-outline-secondary btn-sm" data-bs-dismiss="modal">Hủy</button>
                        <button type="submit" class="btn btn-gold btn-sm px-4 fw-bold">
                            <i class="fa-solid fa-check me-1"></i> Tạo Chi Nhánh &amp; Đồng Bộ
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <!-- Edit Store Modal -->
    <div class="modal fade" id="editStoreModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content card-luxury bg-espresso border border-gold shadow-lg" style="background-color: var(--bg-secondary) !important;">
                <div class="modal-header border-bottom border-gold-subtle">
                    <h5 class="modal-title font-serif fw-bold text-gold">
                        <i class="fa-solid fa-pen-to-square me-2"></i>Cập Nhật Chi Nhánh
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <form id="editStoreForm" method="post">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <div class="modal-body d-flex flex-column gap-3">
                        <div>
                            <label class="form-label small text-gold fw-bold">Tên Chi Nhánh *</label>
                            <input type="text" id="editStoreName" name="name" class="form-control form-control-luxury" required>
                        </div>
                        <div>
                            <label class="form-label small text-gold fw-bold">Địa Chỉ Chi Nhánh *</label>
                            <input type="text" id="editStoreAddress" name="address" class="form-control form-control-luxury" required>
                        </div>
                        <div class="row g-2">
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Hotline / SĐT</label>
                                <input type="text" id="editStorePhone" name="phoneNumber" class="form-control form-control-luxury">
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Giờ Mở Cửa</label>
                                <input type="time" id="editStoreOpen" name="openingTime" class="form-control form-control-luxury" required>
                            </div>
                            <div class="col-md-4">
                                <label class="form-label small text-gold fw-bold">Giờ Đóng Cửa</label>
                                <input type="time" id="editStoreClose" name="closingTime" class="form-control form-control-luxury" required>
                            </div>
                        </div>
                        <div class="row g-2">
                            <div class="col-md-6">
                                <label class="form-label small text-secondary fw-semibold">Vĩ độ (Latitude)</label>
                                <input type="number" step="0.0001" id="editStoreLat" name="latitude" class="form-control form-control-luxury">
                            </div>
                            <div class="col-md-6">
                                <label class="form-label small text-secondary fw-semibold">Kinh độ (Longitude)</label>
                                <input type="number" step="0.0001" id="editStoreLng" name="longitude" class="form-control form-control-luxury">
                            </div>
                        </div>
                    </div>
                    <div class="modal-footer border-top border-gold-subtle">
                        <button type="button" class="btn btn-outline-secondary btn-sm" data-bs-dismiss="modal">Hủy</button>
                        <button type="submit" class="btn btn-gold btn-sm px-4 fw-bold">Lưu Thay Đổi</button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <!-- Script for Store CRUD & Reservation Status -->
    <script>
        function openEditStoreModal(btn) {
            const id = btn.getAttribute('data-id');
            document.getElementById('editStoreForm').action = '${pageContext.request.contextPath}/admin/stores/' + id + '/update';
            document.getElementById('editStoreName').value = btn.getAttribute('data-name') || '';
            document.getElementById('editStoreAddress').value = btn.getAttribute('data-address') || '';
            document.getElementById('editStorePhone').value = btn.getAttribute('data-phone') || '';
            document.getElementById('editStoreOpen').value = btn.getAttribute('data-open') || '07:00';
            document.getElementById('editStoreClose').value = btn.getAttribute('data-close') || '22:30';
            document.getElementById('editStoreLat').value = btn.getAttribute('data-lat') || '10.7769';
            document.getElementById('editStoreLng').value = btn.getAttribute('data-lng') || '106.7009';
            bootstrap.Modal.getOrCreateInstance(document.getElementById('editStoreModal')).show();
        }

        function toggleStoreStatus(id) {
            fetch('${pageContext.request.contextPath}/admin/stores/' + id + '/toggle', {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
            }).then(res => res.json()).then(body => {
                if (!body || !body.success) throw new Error((body && body.message) ? body.message : 'Lỗi đổi trạng thái');
                location.reload();
            }).catch(err => alert(err.message || 'Không thể đổi trạng thái chi nhánh'));
        }

        function updateResStatus(id, status) {
            fetch('${pageContext.request.contextPath}/admin/reservations/' + id + '/status?status=' + encodeURIComponent(status), {
                method: 'POST',
                credentials: 'include',
                headers: { 'X-CSRF-TOKEN': '${_csrf.token}' }
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể cập nhật trạng thái đặt bàn');
                }
                location.reload();
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Có lỗi khi cập nhật trạng thái đặt bàn');
            });
        }
    </script>
</body>

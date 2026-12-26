<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<head>
    <title>Quản Lý Đánh Giá & CSKH - UTECoffe Admin</title>
</head>
<body>
    <div class="d-flex justify-content-between align-items-center mb-3">
        <div>
            <h5 class="fw-semibold text-primary mb-0" style="font-family: var(--font-sans); font-size: 1.05rem;">Đánh giá &amp; trải nghiệm khách hàng (CX)</h5>
            <small class="text-secondary" style="font-size: 0.75rem;">Lắng nghe ý kiến thực tế của khách hàng về hương vị, thái độ phục vụ và chất lượng không gian</small>
        </div>
        <div class="d-flex gap-2">
            <span class="badge bg-dark-roast border border-gold-subtle text-gold px-2.5 py-1.5 font-sans rounded-2" style="font-size: 0.75rem;">
                Tổng: <strong>${reviews.size()}</strong> nhận xét
            </span>
        </div>
    </div>

    <!-- Quick Stats Cards -->
    <div class="row g-2.5 mb-3">
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="text-secondary fw-semibold small" style="font-size: 0.75rem; text-transform: uppercase; letter-spacing: 0.03em;">Điểm đánh giá trung bình</span>
                    <div class="fw-bold text-gold mb-0" style="font-family: var(--font-sans); font-size: 1.35rem; font-variant-numeric: tabular-nums;">${not empty avgRatingDisplay ? avgRatingDisplay : '0.0'} / 5.0</div>
                </div>
                <div class="d-flex align-items-center justify-content-center rounded-2" style="width: 32px; height: 32px; background: rgba(222, 183, 106, 0.12); color: var(--gold-primary);">
                    <i class="fa-solid fa-star" style="font-size: 0.88rem;"></i>
                </div>
            </div>
        </div>
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="small text-secondary font-accent text-uppercase">Tỷ Lệ Hài Lòng</span>
                    <h4 class="font-serif fw-bold text-success mb-0">${not empty positiveRateDisplay ? positiveRateDisplay : '100.0'}% Tích Cực</h4>
                </div>
                <div class="p-2 rounded-circle bg-dark-roast border border-success text-success"><i class="fa-solid fa-heart"></i></div>
            </div>
        </div>
        <div class="col-md-4">
            <div class="card-luxury p-3 border-gold shadow-sm d-flex align-items-center justify-content-between">
                <div>
                    <span class="small text-secondary font-accent text-uppercase">Phản Hồi CSKH</span>
                    <h4 class="font-serif fw-bold text-primary mb-0">${repliedCount != null ? repliedCount : 0} / ${reviews.size()} Đã Phản Hồi</h4>
                </div>
                <div class="p-2 rounded-circle bg-dark-roast border border-secondary text-secondary"><i class="fa-solid fa-comment-dots"></i></div>
            </div>
        </div>
    </div>

    <!-- Reviews Table -->
    <div class="card-luxury p-4 border-gold shadow-lg mb-4">
        <div class="table-responsive">
            <table class="table table-luxury align-middle">
                <thead>
                    <tr>
                        <th>Khách Hàng</th>
                        <th>Món Thưởng Thức</th>
                        <th>Đánh Giá</th>
                        <th>Nội Dung Nhận Xét</th>
                        <th class="text-end">Thao Tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="r" items="${reviews}">
                        <tr id="review-row-${r.id}">
                            <td>
                                <div class="fw-bold text-primary">${r.user != null ? r.user.fullName : 'Hội viên ẩn danh'}</div>
                                <small class="text-secondary">${r.user != null ? r.user.email : ''}</small>
                            </td>
                            <td>
                                <span class="badge bg-dark-roast border border-gold text-gold small">${r.product.name}</span>
                            </td>
                            <td>
                                <div class="text-warning small text-nowrap">
                                    <c:forEach begin="1" end="${r.rating}">
                                        <i class="fa-solid fa-star"></i>
                                    </c:forEach>
                                    <span class="ms-1 fw-bold text-gold">${r.rating}.0</span>
                                </div>
                            </td>
                            <td>
                                <div class="text-primary small" style="max-width: 480px;">"${r.comment}"</div>
                                <c:if test="${not empty r.adminReply}">
                                    <div class="mt-2 p-2 rounded-2 bg-dark-roast border-start border-2 border-gold small">
                                        <span class="text-gold fw-bold"><i class="fa-solid fa-reply me-1"></i> CSKH:</span>
                                        <span class="text-secondary">${r.adminReply}</span>
                                    </div>
                                </c:if>
                            </td>
                            <td class="text-end">
                                <button type="button"
                                        class="btn btn-outline-gold btn-sm rounded-pill px-3 font-accent"
                                        data-id="${r.id}"
                                        data-name="<c:out value='${r.user != null ? r.user.fullName : "Quý khách"}'/>"
                                        data-existing="<c:out value='${r.adminReply}'/>"
                                        onclick="openReplyReviewModal(this)">
                                    <i class="fa-solid fa-reply me-1"></i> ${not empty r.adminReply ? 'Sửa Phản Hồi' : 'Trả Lời'}
                                </button>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </div>

    <!-- Reply Review Modal -->
    <div class="modal fade" id="replyReviewModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content card-luxury border-gold bg-espresso text-primary shadow-lg">
                <div class="modal-header border-bottom border-gold">
                    <h5 class="modal-title font-serif fw-bold text-gold">
                        <i class="fa-solid fa-comment-dots me-2"></i>Phản Hồi Đánh Giá CSKH
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <form onsubmit="submitReviewReply(event)">
                    <input type="hidden" id="replyReviewId">
                    <div class="modal-body p-4">
                        <div class="small text-secondary mb-2">Khách hàng: <strong class="text-gold" id="replyCustomerName"></strong></div>
                        <label class="form-label text-gold small fw-bold">Nội dung phản hồi chính thức:</label>
                        <textarea id="replyReviewText" class="form-control form-control-luxury" rows="4" required maxlength="1000" placeholder="Cảm ơn bạn đã yêu thích trải nghiệm tại UTECoffe! Rất mong được đón tiếp bạn lần sau."></textarea>
                    </div>
                    <div class="modal-footer border-top border-gold-subtle">
                        <button type="button" class="btn btn-outline-secondary btn-sm rounded-pill px-3" data-bs-dismiss="modal">Hủy</button>
                        <button type="submit" class="btn btn-gold btn-sm rounded-pill px-4 fw-bold" id="replySubmitBtn">
                            <i class="fa-solid fa-paper-plane me-1"></i> Lưu &amp; Gửi Phản Hồi
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <script>
        function openReplyReviewModal(btn) {
            if (!btn) return;
            document.getElementById('replyReviewId').value = btn.getAttribute('data-id');
            document.getElementById('replyCustomerName').textContent = btn.getAttribute('data-name') || 'Quý khách';
            const existing = btn.getAttribute('data-existing');
            document.getElementById('replyReviewText').value = (existing && existing.trim())
                ? existing
                : 'Cảm ơn bạn đã yêu thích trải nghiệm tại UTECoffe! Rất mong được đón tiếp bạn lần sau.';
            bootstrap.Modal.getOrCreateInstance(document.getElementById('replyReviewModal')).show();
        }

        function submitReviewReply(e) {
            e.preventDefault();
            const id = document.getElementById('replyReviewId').value;
            const reply = document.getElementById('replyReviewText').value.trim();
            if (!id || !reply) return;
            const btn = document.getElementById('replySubmitBtn');
            if (btn) btn.disabled = true;

            fetch('${pageContext.request.contextPath}/admin/reviews/' + encodeURIComponent(id) + '/reply', {
                method: 'POST',
                credentials: 'include',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'X-CSRF-TOKEN': '${_csrf.token}'
                },
                body: 'reply=' + encodeURIComponent(reply)
            }).then(res => res.json().then(body => ({ ok: res.ok, body }))).then(({ ok, body }) => {
                if (!ok || !body || !body.success) {
                    throw new Error((body && body.message) ? body.message : 'Không thể gửi phản hồi');
                }
                location.reload();
            }).catch(err => {
                console.error(err);
                alert((err && err.message) ? err.message : 'Có lỗi khi gửi phản hồi đánh giá');
                if (btn) btn.disabled = false;
            });
        }
    </script>
</body>

<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<head>
    <title>Chính Sách Đổi Trả & Bồi Hoàn Điểm - UTECoffe</title>
</head>
<body class="bg-obsidian text-primary">
    <div class="container py-5 my-3" style="max-width: 900px;">
        <nav aria-label="breadcrumb" class="mb-4">
            <ol class="breadcrumb small font-accent">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/" class="text-secondary text-decoration-none hover-gold" data-i18n="nav.home">Trang Chủ</a></li>
                <li class="breadcrumb-item active text-gold fw-bold" aria-current="page" data-i18n="policy.refund_bc">Chính Sách Đổi Trả &amp; Bồi Hoàn</li>
            </ol>
        </nav>

        <div class="card-luxury p-4 p-md-5 border-gold shadow-lg bg-espresso">
            <div class="d-flex align-items-center gap-3 mb-4 pb-3 border-bottom border-gold-subtle">
                <div class="bg-dark-roast rounded-circle border border-gold text-gold fs-4 d-inline-flex align-items-center justify-content-center flex-shrink-0" style="width: 56px; height: 56px;">
                    <i class="fa-solid fa-hand-holding-dollar"></i>
                </div>
                <div class="min-w-0">
                    <h1 class="h2 font-serif fw-bold text-primary mb-1" data-i18n="policy.refund_title">Chính Sách Bồi Hoàn &amp; Đổi Trả</h1>
                    <small class="text-secondary d-block" data-i18n="policy.refund_sub">Cam Kết Chất Lượng Đỉnh Cao Từ UTECoffe Artisanal Roasters</small>
                </div>
            </div>

            <div class="d-flex flex-column gap-3 text-secondary fs-6" style="line-height: 1.8;">
                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.refund_s1_t">1. Cam Kết Trải Nghiệm Hoàn Mỹ</h2>
                    <p class="mb-0" data-i18n="policy.refund_s1_p">
                        Tại UTECoffe, sự hài lòng trọn vẹn của bạn là tôn chỉ cao nhất. Nếu món nước hay bánh thủ công không đạt chuẩn chất lượng cam kết (độ chua, ngọt, nhiệt độ hoặc sai lệch so với đơn đặt), chúng tôi sẵn sàng pha chế lại ngay lập tức tại quầy hoặc bồi hoàn 100% giá trị đơn hàng.
                    </p>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.refund_s2_t">2. Các Trường Hợp Được Bồi Hoàn / Đổi Món</h2>
                    <ul class="list-unstyled ps-2 mb-0 d-flex flex-column gap-2">
                        <li class="d-flex align-items-start gap-2"><i class="fa-solid fa-circle-check text-gold mt-1 flex-shrink-0"></i><span data-i18n="policy.refund_s2_1"><strong>Sự cố vận chuyển giao hàng:</strong> Thức uống bị nghiêng đổ, rách seal bảo quản hoặc nguội/tan đá do giao chậm quá 30 phút.</span></li>
                        <li class="d-flex align-items-start gap-2"><i class="fa-solid fa-circle-check text-gold mt-1 flex-shrink-0"></i><span data-i18n="policy.refund_s2_2"><strong>Sai sót đơn hàng:</strong> Quầy bar chuẩn bị sai kích cỡ (Size), sai loại sữa hạt/sữa tươi hoặc thiếu topping đã thanh toán.</span></li>
                        <li class="d-flex align-items-start gap-2"><i class="fa-solid fa-circle-check text-gold mt-1 flex-shrink-0"></i><span data-i18n="policy.refund_s2_3"><strong>Chất lượng hạt đặc sản:</strong> Hương vị chiết xuất không đạt điểm Cupping 85+ SCA như cam kết.</span></li>
                    </ul>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.refund_s3_t">3. Hình Thức &amp; Thời Gian Hoàn Tiền</h2>
                    <p class="mb-0" data-i18n="policy.refund_s3_p">
                        • Hoàn điểm UTEClub tức thì: Điểm thưởng tích lũy tương đương 100% giá trị đơn được hoàn trực tiếp vào tài khoản hội viên trong vòng 15 phút. Chuyển khoản VietQR / MoMo: Hoàn trả về tài khoản thanh toán ban đầu trong vòng 24 - 48 giờ làm việc.
                    </p>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.refund_s4_t">4. Kênh Tiếp Nhận Khiếu Nại</h2>
                    <p class="mb-0" data-i18n="policy.refund_s4_p">
                        Quý khách chỉ cần thông báo cho Barista tại quầy hoặc chụp ảnh gửi về Hotline CSKH: 1900 2026 hoặc Email: cskh@utecoffe.vn. Đội ngũ quản lý sẽ xử lý thỏa đáng ngay lập tức.
                    </p>
                </div>
            </div>

            <div class="text-center mt-5 pt-3 border-top border-gold-subtle">
                <a href="${pageContext.request.contextPath}/menu" class="btn btn-gold btn-sm px-4 py-2 rounded-pill font-accent">
                    <i class="fa-solid fa-mug-saucer me-1"></i> <span data-i18n="policy.refund_cta">Quay Lại Đặt Món</span>
                </a>
            </div>
        </div>
    </div>
</body>
</html>

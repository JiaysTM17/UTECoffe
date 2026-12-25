<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<html>
<head>
    <title>Điều Khoản Dịch Vụ & Bảo Mật Khách Hàng - UTECoffe</title>
</head>
<body class="bg-obsidian text-primary">
    <div class="container py-5 my-3" style="max-width: 900px;">
        <nav aria-label="breadcrumb" class="mb-4">
            <ol class="breadcrumb small font-accent">
                <li class="breadcrumb-item"><a href="${pageContext.request.contextPath}/" class="text-secondary text-decoration-none hover-gold" data-i18n="nav.home">Trang Chủ</a></li>
                <li class="breadcrumb-item active text-gold fw-bold" aria-current="page" data-i18n="policy.terms_bc">Điều Khoản Dịch Vụ &amp; Bảo Mật</li>
            </ol>
        </nav>

        <div class="card-luxury p-4 p-md-5 border-gold shadow-lg bg-espresso">
            <div class="d-flex align-items-center gap-3 mb-4 pb-3 border-bottom border-gold-subtle">
                <div class="bg-dark-roast rounded-circle border border-gold text-gold fs-4 d-inline-flex align-items-center justify-content-center flex-shrink-0" style="width: 56px; height: 56px;">
                    <i class="fa-solid fa-shield-halved"></i>
                </div>
                <div class="min-w-0">
                    <h1 class="h2 font-serif fw-bold text-primary mb-1" data-i18n="policy.terms_title">Điều Khoản Dịch Vụ &amp; Bảo Mật</h1>
                    <small class="text-secondary d-block" data-i18n="policy.terms_sub">Quy Định Sử Dụng Hệ Thống UTECoffe Platform</small>
                </div>
            </div>

            <div class="d-flex flex-column gap-3 text-secondary fs-6" style="line-height: 1.8;">
                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.terms_s1_t">1. Điều Khoản Đặt Hàng &amp; Giữ Chỗ</h2>
                    <p class="mb-0" data-i18n="policy.terms_s1_p">
                        Hệ thống đặt bàn trực tuyến và đặt món mang về của UTECoffe phục vụ tất cả khách hàng yêu thích cà phê đặc sản tại hệ thống ${activeStoreCount != null ? activeStoreCount : 3} chi nhánh Flagship UTECoffe. Thời gian giữ chỗ đặt trước tối đa 15 phút so với giờ hẹn để đảm bảo phục vụ các khách hàng tiếp theo.
                    </p>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.terms_s2_t">2. Chính Sách Tích Lũy Điểm UTEClub</h2>
                    <p class="mb-0" data-i18n="policy.terms_s2_p">
                        Mỗi 1.000 VNĐ chi tiêu tương ứng với 1 điểm thưởng UTEClub. Điểm tích lũy có giá trị xét hạng thành viên (Đồng, Bạc, Vàng, Kim Cương) và không có giá trị quy đổi thành tiền mặt trực tiếp mà được sử dụng để đổi voucher, quà tặng sinh nhật và các đặc quyền hội viên.
                    </p>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.terms_s3_t">3. Cam Kết Bảo Mật Thông Tin Khách Hàng</h2>
                    <p class="mb-0" data-i18n="policy.terms_s3_p">
                        Toàn bộ dữ liệu cá nhân bao gồm họ tên, số điện thoại, địa chỉ nhận hàng và lịch sử giao dịch được mã hóa theo tiêu chuẩn an toàn bảo mật, tuyệt đối không chia sẻ cho bên thứ ba ngoại trừ đối tác vận chuyển phục vụ đơn hàng của bạn.
                    </p>
                </div>

                <div>
                    <h2 class="h5 text-gold font-accent fw-bold mb-2" data-i18n="policy.terms_s4_t">4. Bản Quyền Hình Ảnh &amp; Thương Hiệu</h2>
                    <p class="mb-0" data-i18n="policy.terms_s4_p">
                        Thương hiệu UTECoffe, biểu tượng giọt cà phê hoàng kim và các tài liệu công thức SOP thuộc bản quyền sở hữu của chuỗi cà phê đặc sản UTECoffe. Mọi hành vi sao chép không xin phép đều bị nghiêm cấm.
                    </p>
                </div>
            </div>

            <div class="text-center mt-5 pt-3 border-top border-gold-subtle">
                <a href="${pageContext.request.contextPath}/menu" class="btn btn-gold btn-sm px-4 py-2 rounded-pill font-accent">
                    <i class="fa-solid fa-mug-saucer me-1"></i> <span data-i18n="policy.terms_cta">Khám Phá Thực Đơn</span>
                </a>
            </div>
        </div>
    </div>
</body>
</html>

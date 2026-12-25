<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<head>
    <title>500 - Sự Cố Hệ Thống - UTECoffe</title>
</head>
<body class="bg-obsidian">
    <div class="container py-5 my-4">
        <div class="card-luxury p-4 p-md-5 mx-auto text-center border-gold shadow-lg" style="max-width: 560px;">
            <div class="rounded-circle border border-gold d-inline-flex align-items-center justify-content-center mb-3 bg-gold-subtle" style="width: 72px; height: 72px;">
                <i class="fa-solid fa-screwdriver-wrench text-gold fs-2"></i>
            </div>
            <h1 class="display-2 font-serif fw-bold text-gold mb-2">500</h1>
            <h2 class="h4 font-serif fw-bold text-primary mb-3" data-i18n="err500.heading">Hệ Thống Đang Bảo Trì Nâng Cấp</h2>
            <p class="text-secondary small mx-auto mb-3" style="max-width: 460px; line-height: 1.7;" data-i18n="err500.desc">
                ${errorMessage != null ? errorMessage : 'Hệ thống đang được cân chỉnh để phục vụ trải nghiệm tốt nhất. Vui lòng thử lại sau.'}
            </p>
            <p class="small text-secondary mb-4">Hotline: <strong class="text-gold">1900 2026</strong> (06:30 - 23:00)</p>
            <a href="${pageContext.request.contextPath}/" class="btn btn-gold px-4">
                <i class="fa-solid fa-arrow-rotate-right me-2"></i> <span data-i18n="err.home_btn">Về Trang Chủ</span>
            </a>
        </div>
    </div>
</body>

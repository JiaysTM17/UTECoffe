<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<head>
    <title>404 - Không Tìm Thấy Trang - UTECoffe</title>
</head>
<body class="bg-obsidian">
    <div class="container py-5 my-4">
        <div class="card-luxury p-4 p-md-5 mx-auto text-center border-gold shadow-lg" style="max-width: 560px;">
            <div class="rounded-circle border border-gold d-inline-flex align-items-center justify-content-center mb-3 bg-gold-subtle" style="width: 72px; height: 72px;">
                <i class="fa-solid fa-compass text-gold fs-2"></i>
            </div>
            <h1 class="display-2 font-serif fw-bold text-gold mb-2">404</h1>
            <h2 class="h4 font-serif fw-bold text-primary mb-3" data-i18n="err404.heading">Rất Tiếc, Trang Này Không Tồn Tại</h2>
            <p class="text-secondary small mx-auto mb-4" style="max-width: 440px; line-height: 1.7;" data-i18n="err404.desc">
                ${errorMessage != null ? errorMessage : 'Trang bạn đang tìm kiếm có thể đã bị xóa hoặc đường dẫn không chính xác.'}
            </p>
            <div class="d-flex justify-content-center flex-wrap gap-3">
                <a href="${pageContext.request.contextPath}/" class="btn btn-gold px-4">
                    <i class="fa-solid fa-house me-2"></i> <span data-i18n="err.home_btn">Về Trang Chủ</span>
                </a>
                <a href="${pageContext.request.contextPath}/menu" class="btn btn-outline-gold px-4">
                    <i class="fa-solid fa-mug-hot me-2"></i> <span data-i18n="err.menu_btn">Khám Phá Thực Đơn</span>
                </a>
            </div>
        </div>
    </div>
</body>

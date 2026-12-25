<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<head>
    <title>Đăng Nhập Thành Viên - UTECoffe</title>
</head>
<body class="bg-obsidian">
    <div class="container py-5 min-vh-75 d-flex align-items-center justify-content-center">
        <div class="card card-luxury border-gold p-4 p-md-5 shadow-lg w-100" style="max-width: 480px;">
            <div class="text-center mb-4">
                <img src="${pageContext.request.contextPath}/assets/images/logo_dark.svg" alt="UTECOFFE" height="44" class="brand-logo-img mb-3">
                <h1 class="h3 font-serif fw-bold text-primary mb-1" data-i18n="login.title">Chào Mừng Trở Lại</h1>
                <p class="text-secondary small mb-0" data-i18n="login.subtitle">Đăng nhập để nhận ưu đãi tích điểm UTEClub</p>
            </div>

            <c:if test="${param.error != null}">
                <div class="alert alert-danger small py-2 px-3 rounded-3 mb-3 border-0 bg-danger-subtle text-danger" data-i18n="login.error">
                    <i class="fa-solid fa-circle-exclamation me-1"></i> Email hoặc mật khẩu không chính xác!
                </div>
            </c:if>

            <c:if test="${param.registered != null}">
                <div class="alert alert-success small py-2 px-3 rounded-3 mb-3 border-0 bg-success-subtle text-success">
                    <i class="fa-solid fa-circle-check me-1"></i> Đăng ký thành viên UTEClub thành công! Vui lòng đăng nhập.
                </div>
            </c:if>

            <c:if test="${param.logout != null}">
                <div class="alert alert-success small py-2 px-3 rounded-3 mb-3 border-0 bg-success-subtle text-success" data-i18n="login.logout_msg">
                    <i class="fa-solid fa-circle-check me-1"></i> Bạn đã đăng xuất an toàn.
                </div>
            </c:if>

            <form id="loginForm" action="${pageContext.request.contextPath}/auth/login-process" method="post">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                
                <div class="mb-3">
                    <label for="usernameInput" class="form-label text-gold small fw-bold" data-i18n="login.email_label">Email hoặc Số Điện Thoại:</label>
                    <input type="text" id="usernameInput" name="username" class="form-control form-control-luxury" placeholder="Email hoặc số điện thoại" data-i18n-placeholder="login.placeholder_email" autocomplete="username" required autofocus>
                </div>

                <div class="mb-4">
                    <div class="d-flex justify-content-between">
                        <label for="passwordInput" class="form-label text-gold small fw-bold" data-i18n="login.password_label">Mật Khẩu:</label>
                        <a href="javascript:void(0)" onclick="showUnderDevelopment('Khôi Phục Mật Khẩu', 'Tính năng đặt lại mật khẩu trực tuyến qua Email OTP đang được nâng cấp. Để được hỗ trợ cấp lại mật khẩu ngay lập tức, quý khách vui lòng liên hệ hotline tổng đài 1900 2026 hoặc quản trị viên chi nhánh.')" class="small text-muted text-decoration-none hover-gold" data-i18n="login.forgot_password">Quên mật khẩu?</a>
                    </div>
                    <div class="input-group">
                        <input type="password" id="passwordInput" autocomplete="current-password" name="password" class="form-control form-control-luxury" placeholder="••••••••" required>
                        <button type="button" class="btn btn-outline-gold px-3" onclick="const i=document.getElementById('passwordInput');const ic=this.querySelector('i');if(i.type==='password'){i.type='text';ic.className='fa-regular fa-eye-slash';}else{i.type='password';ic.className='fa-regular fa-eye';}" aria-label="Toggle password visibility">
                            <i class="fa-regular fa-eye"></i>
                        </button>
                    </div>
                </div>

                <button type="submit" class="btn btn-gold w-100 py-3 fw-bold mb-3 shadow-gold-sm">
                    <i class="fa-solid fa-arrow-right-to-bracket me-1"></i> <span data-i18n="login.btn_login">Đăng Nhập</span>
                </button>
            </form>

            <c:if test="${quickLoginEnabled == null || quickLoginEnabled}">
                <!-- Quick Trial Role Switcher -->
                <div class="pt-3 border-top border-gold-subtle mt-2">
                    <div class="d-flex align-items-center justify-content-between gap-2 mb-2 pb-1">
                        <span class="text-gold font-accent small fw-bold text-uppercase d-flex align-items-center gap-1 text-nowrap">
                            <i class="fa-solid fa-bolt text-gold"></i> <span data-i18n="login.quick_demo">Tài Khoản Thử Nghiệm Nhanh</span>
                        </span>
                        <span class="badge quick-trial-badge text-nowrap" data-i18n="login.quick_one_click">
                            1-Click Trải Nghiệm
                        </span>
                    </div>

                    <form id="quickLoginForm" action="${pageContext.request.contextPath}/auth/quick-login" method="post" class="d-flex flex-column gap-2 mb-3">
                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>

                        <!-- Customer 1: Bronze -->
                        <button type="submit" name="account" value="bronze"
                                class="btn quick-trial-btn quick-trial-bronze text-start p-2 rounded-3 d-flex align-items-center justify-content-between">
                            <div class="d-flex align-items-center gap-2 overflow-hidden">
                                <span class="badge quick-tier-pill quick-tier-bronze px-2 py-1 small fw-bold text-nowrap" data-i18n="login.tier_bronze">ĐỒNG</span>
                                <div class="text-truncate">
                                    <div class="text-primary small fw-bold text-truncate mb-0">Nguyễn Thị Mai Phương</div>
                                    <div class="text-secondary text-truncate" style="font-size: 0.72rem;" data-i18n="login.quick_bronze_desc">120 điểm • Thành Viên Mới</div>
                                </div>
                            </div>
                            <i class="fa-solid fa-arrow-right text-secondary small ms-2 flex-shrink-0 quick-trial-arrow"></i>
                        </button>

                        <!-- Customer 2: Silver -->
                        <button type="submit" name="account" value="silver"
                                class="btn quick-trial-btn quick-trial-silver text-start p-2 rounded-3 d-flex align-items-center justify-content-between">
                            <div class="d-flex align-items-center gap-2 overflow-hidden">
                                <span class="badge quick-tier-pill quick-tier-silver px-2 py-1 small fw-bold text-nowrap" data-i18n="login.tier_silver">BẠC</span>
                                <div class="text-truncate">
                                    <div class="text-primary small fw-bold text-truncate mb-0">Trần Quốc Bảo</div>
                                    <div class="text-secondary text-truncate" style="font-size: 0.72rem;" data-i18n="login.quick_silver_desc">850 điểm • Thân Thiết (Free Up-size T5)</div>
                                </div>
                            </div>
                            <i class="fa-solid fa-arrow-right text-secondary small ms-2 flex-shrink-0 quick-trial-arrow"></i>
                        </button>

                        <!-- Customer 3: Diamond -->
                        <button type="submit" name="account" value="diamond"
                                class="btn quick-trial-btn quick-trial-diamond text-start p-2 rounded-3 d-flex align-items-center justify-content-between">
                            <div class="d-flex align-items-center gap-2 overflow-hidden">
                                <span class="badge quick-tier-pill quick-tier-diamond px-2 py-1 small fw-bold text-nowrap">
                                    <i class="fa-solid fa-crown me-1 text-warning"></i><span data-i18n="login.tier_diamond">KIM CƯƠNG</span>
                                </span>
                                <div class="text-truncate">
                                    <div class="text-gold small fw-bold text-truncate mb-0">Lê Hoàng Yến Vy</div>
                                    <div class="text-secondary text-truncate" style="font-size: 0.72rem;" data-i18n="login.quick_diamond_desc">3.650 điểm • VIP (Giảm trực tiếp 15%)</div>
                                </div>
                            </div>
                            <i class="fa-solid fa-arrow-right text-gold small ms-2 flex-shrink-0 quick-trial-arrow"></i>
                        </button>

                        <!-- Staff Roles: Barista & Admin -->
                        <div class="row g-2 pt-1">
                            <div class="col-6">
                                <button type="submit" name="account" value="barista"
                                        class="btn quick-staff-btn quick-staff-barista btn-sm w-100 rounded-pill py-2 text-nowrap d-flex align-items-center justify-content-center gap-1 shadow-sm">
                                    <i class="fa-solid fa-mug-hot"></i> <span data-i18n="login.quick_barista">Barista KDS</span>
                                </button>
                            </div>
                            <div class="col-6">
                                <button type="submit" name="account" value="admin"
                                        class="btn quick-staff-btn quick-staff-admin btn-sm w-100 rounded-pill py-2 text-nowrap d-flex align-items-center justify-content-center gap-1 shadow-sm">
                                    <i class="fa-solid fa-shield-halved"></i> <span data-i18n="login.quick_admin">Quản Trị Admin</span>
                                </button>
                            </div>
                        </div>
                    </form>
                </div>
            </c:if>

            <div class="text-center small text-secondary">
                <span data-i18n="login.no_account">Chưa có tài khoản thành viên?</span> 
                <a href="${pageContext.request.contextPath}/auth/register" class="text-gold fw-bold text-decoration-none" data-i18n="login.register_now">Đăng ký ngay</a>
            </div>
        </div>
    </div>

</body>

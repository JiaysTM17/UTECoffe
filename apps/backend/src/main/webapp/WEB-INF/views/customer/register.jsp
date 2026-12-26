<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<head>
    <title>Đăng Ký Thành Viên UTEClub - UTECoffe</title>
</head>
<body class="bg-obsidian">
    <div class="container py-5 min-vh-75 d-flex align-items-center justify-content-center">
        <div class="card card-luxury border-gold p-4 p-md-5 shadow-lg w-100" style="max-width: 480px;">
            <div class="text-center mb-4">
                <img src="${pageContext.request.contextPath}/assets/images/logo_dark.svg" alt="UTECOFFE" height="44" class="brand-logo-img mb-3">
                <h1 class="h3 font-serif fw-bold text-primary mb-1" data-i18n="reg.title">Đăng Ký UTEClub</h1>
                <p class="text-secondary small mb-0" data-i18n="reg.subtitle">Gia nhập cộng đồng người yêu trà &amp; cà phê đặc sản</p>
            </div>

            <c:if test="${not empty errorMessage}">
                <div class="alert alert-danger small py-2 px-3 rounded-3 mb-3 border-0 bg-danger-subtle text-danger">
                    <i class="fa-solid fa-circle-exclamation me-1"></i> <c:out value="${errorMessage}"/>
                </div>
            </c:if>

            <form action="${pageContext.request.contextPath}/auth/register" method="post">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                
                <div class="mb-3">
                    <label class="form-label text-gold small fw-bold" data-i18n="reg.name_label">Họ và Tên:</label>
                    <input type="text" name="fullName" value="<c:out value='${registerForm.fullName}'/>" class="form-control form-control-luxury" placeholder="Nguyễn Văn A" data-i18n-placeholder="res.placeholder_name" required>
                </div>

                <div class="mb-3">
                    <label class="form-label text-gold small fw-bold" data-i18n="reg.email_label">Địa Chỉ Email:</label>
                    <input type="email" name="email" value="<c:out value='${registerForm.email}'/>" class="form-control form-control-luxury" placeholder="email@gmail.com" data-i18n-placeholder="reg.placeholder_email" required>
                </div>

                <div class="mb-3">
                    <label class="form-label text-gold small fw-bold" data-i18n="reg.phone_label">Số Điện Thoại:</label>
                    <input type="tel" name="phoneNumber" value="<c:out value='${registerForm.phoneNumber}'/>" class="form-control form-control-luxury" placeholder="0901234567" data-i18n-placeholder="res.placeholder_phone" pattern="[0-9+\-\s()]{8,15}" minlength="8" maxlength="15" title="Số điện thoại hợp lệ từ 8 đến 15 chữ số" required>
                </div>

                <div class="mb-4">
                    <label for="regPasswordInput" class="form-label text-gold small fw-bold" data-i18n="reg.password_label">Mật Khẩu:</label>
                    <div class="input-group">
                        <input type="password" id="regPasswordInput" name="password" class="form-control form-control-luxury" placeholder="Ít nhất 6 ký tự" data-i18n-placeholder="reg.placeholder_password" minlength="6" required>
                        <button type="button" class="btn btn-outline-gold px-3" onclick="const i=document.getElementById('regPasswordInput');const ic=this.querySelector('i');if(i.type==='password'){i.type='text';ic.className='fa-regular fa-eye-slash';}else{i.type='password';ic.className='fa-regular fa-eye';}" aria-label="Toggle password visibility">
                            <i class="fa-regular fa-eye"></i>
                        </button>
                    </div>
                </div>

                <button type="submit" class="btn btn-gold w-100 py-3 fw-bold mb-3 shadow-gold-sm">
                    <i class="fa-solid fa-user-plus me-1"></i> <span data-i18n="reg.btn_submit">Tạo Tài Khoản Thành Viên</span>
                </button>
            </form>

            <div class="text-center small text-secondary">
                <span data-i18n="reg.has_account">Đã có tài khoản?</span> 
                <a href="${pageContext.request.contextPath}/auth/login" class="text-gold fw-bold text-decoration-none" data-i18n="reg.login_now">Đăng nhập</a>
            </div>
        </div>
    </div>
</body>

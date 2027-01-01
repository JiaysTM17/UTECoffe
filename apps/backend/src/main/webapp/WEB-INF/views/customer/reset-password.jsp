
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Đặt lại mật khẩu | UTECoffe</title>

    <style>
        body {
            background: #12100F;
            color: #F5F0E8;
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            font-family: Arial, sans-serif;
            padding: 20px;
            margin: 0;
        }

        .reset-card {
            width: 100%;
            max-width: 440px;
            background: #1A1715;
            border: 1px solid #5A4822;
            border-radius: 14px;
            padding: 35px;
            box-shadow: 0 10px 35px rgba(0, 0, 0, 0.35);
            box-sizing: border-box;
        }

        .brand {
            text-align: center;
            font-size: 27px;
            font-weight: bold;
            margin-bottom: 30px;
        }

        .brand span {
            color: #D4AF37;
        }

        h2 {
            text-align: center;
            font-size: 22px;
        }

        .subtitle {
            color: #A89F91;
            font-size: 14px;
            line-height: 1.6;
            text-align: center;
            margin-bottom: 25px;
        }

        .form-group {
            margin-bottom: 18px;
        }

        .form-label {
            display: block;
            margin-bottom: 9px;
            font-size: 14px;
        }

        .password-wrapper {
            position: relative;
        }

        .password-input {
            width: 100%;
            box-sizing: border-box;
            padding: 13px 45px 13px 13px;
            background: #292522;
            color: #F5F0E8;
            border: 1px solid #51483B;
            border-radius: 7px;
            outline: none;
        }

        .password-input:focus {
            border-color: #D4AF37;
        }

        .toggle-password {
            position: absolute;
            right: 12px;
            top: 50%;
            transform: translateY(-50%);
            color: #D4AF37;
            background: none;
            border: none;
            cursor: pointer;
            font-size: 12px;
        }

        .btn-gold {
            width: 100%;
            padding: 13px;
            margin-top: 8px;
            background: #D4AF37;
            color: #1A1715;
            border: none;
            border-radius: 7px;
            font-weight: bold;
            cursor: pointer;
        }

        .btn-gold:hover {
            background: #E5C45A;
        }

        .message {
            padding: 12px;
            border-radius: 7px;
            font-size: 13px;
            margin-bottom: 18px;
        }

        .error-message {
            background: #482323;
            color: #FFBABA;
            border: 1px solid #814040;
        }

        .back-link {
            display: block;
            text-align: center;
            margin-top: 22px;
            color: #D4AF37;
            text-decoration: none;
            font-size: 14px;
        }

        .back-link:hover {
            text-decoration: underline;
        }
    </style>
</head>

<body>

<div class="reset-card">

    <div class="brand">
        UTE<span>COFFE</span>
    </div>

    <h2>Đặt lại mật khẩu</h2>

    <p class="subtitle">
        OTP đã được xác thực thành công.
        Vui lòng nhập mật khẩu mới cho tài khoản của bạn.
    </p>

    <c:if test="${not empty errorMessage}">
        <div class="message error-message">
            <c:out value="${errorMessage}"/>
        </div>
    </c:if>

    <form action="${pageContext.request.contextPath}/auth/reset-password"
          method="POST"
          id="resetPasswordForm">

        <input type="hidden"
               name="${_csrf.parameterName}"
               value="${_csrf.token}">

        <div class="form-group">
            <label class="form-label" for="newPassword">
                Mật khẩu mới
            </label>

            <div class="password-wrapper">
                <input type="password"
                       id="newPassword"
                       name="newPassword"
                       class="password-input"
                       placeholder="Nhập mật khẩu mới"
                       minlength="6"
                       required>

                <button type="button"
                        class="toggle-password"
                        onclick="togglePassword('newPassword', this)">
                    Hiện
                </button>
            </div>
        </div>

        <div class="form-group">
            <label class="form-label" for="confirmPassword">
                Xác nhận mật khẩu mới
            </label>

            <div class="password-wrapper">
                <input type="password"
                       id="confirmPassword"
                       name="confirmPassword"
                       class="password-input"
                       placeholder="Nhập lại mật khẩu mới"
                       minlength="6"
                       required>

                <button type="button"
                        class="toggle-password"
                        onclick="togglePassword('confirmPassword', this)">
                    Hiện
                </button>
            </div>
        </div>

        <button type="submit" class="btn-gold">
            Xác nhận đổi mật khẩu
        </button>

    </form>

    <a href="${pageContext.request.contextPath}/auth/login"
       class="back-link">
        ← Quay lại đăng nhập
    </a>

</div>

<script>
    function togglePassword(inputId, button) {
        const input = document.getElementById(inputId);

        if (input.type === "password") {
            input.type = "text";
            button.textContent = "Ẩn";
        } else {
            input.type = "password";
            button.textContent = "Hiện";
        }
    }

    document.getElementById("resetPasswordForm")
        .addEventListener("submit", function(event) {

            const newPassword =
                document.getElementById("newPassword").value;

            const confirmPassword =
                document.getElementById("confirmPassword").value;

            if (newPassword !== confirmPassword) {
                event.preventDefault();
                alert("Mật khẩu xác nhận không khớp!");
            }
        });
</script>

</body>
</html>

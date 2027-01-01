
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Quên mật khẩu | UTECoffe</title>

    <link rel="stylesheet"
          href="${pageContext.request.contextPath}/css/style.css">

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
        }

        .reset-card {
            width: 100%;
            max-width: 440px;
            background: #1A1715;
            border: 1px solid #5A4822;
            border-radius: 14px;
            padding: 35px;
            box-shadow: 0 10px 35px rgba(0, 0, 0, 0.35);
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

        .subtitle {
            color: #A89F91;
            font-size: 14px;
            line-height: 1.6;
            text-align: center;
            margin-bottom: 25px;
        }

        .form-label {
            display: block;
            margin-bottom: 9px;
            font-size: 14px;
        }

        .form-control-luxury {
            width: 100%;
            padding: 13px;
            background: #292522;
            color: #F5F0E8;
            border: 1px solid #51483B;
            border-radius: 7px;
            outline: none;
            box-sizing: border-box;
        }

        .form-control-luxury:focus {
            border-color: #D4AF37;
        }

        .btn-gold {
            width: 100%;
            padding: 13px;
            margin-top: 20px;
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

        .success-message {
            background: #203A2B;
            color: #B8E8C8;
            border: 1px solid #386B4B;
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

    <h2 style="text-align:center; font-size:22px;">
        Quên mật khẩu?
    </h2>

    <p class="subtitle">
        Vui lòng nhập địa chỉ email đã đăng ký.
        Chúng tôi sẽ gửi mã OTP để xác thực và giúp bạn
        đặt lại mật khẩu.
    </p>

    <c:if test="${not empty errorMessage}">
        <div class="message error-message">
            <c:out value="${errorMessage}"/>
        </div>
    </c:if>

    <c:if test="${not empty successMessage}">
        <div class="message success-message">
            <c:out value="${successMessage}"/>
        </div>
    </c:if>

    <form action="${pageContext.request.contextPath}/auth/send-otp"
          method="POST">

        <input type="hidden"
               name="${_csrf.parameterName}"
               value="${_csrf.token}">

        <label class="form-label" for="email">
            Địa chỉ Email
        </label>

        <input type="email"
               id="email"
               name="email"
               class="form-control-luxury"
               placeholder="example@email.com"
               maxlength="254"
               autocomplete="email"
               required>

        <button type="submit" class="btn-gold">
            Gửi mã xác thực
        </button>

    </form>

    <a href="${pageContext.request.contextPath}/auth/login"
       class="back-link">
        ← Quay lại đăng nhập
    </a>

</div>

</body>
</html>

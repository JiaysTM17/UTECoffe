
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Xác thực OTP | UTECoffe</title>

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

        .otp-input {
            width: 100%;
            box-sizing: border-box;
            padding: 16px 10px;
            background: #292522;
            color: #D4AF37;
            border: 1px solid #51483B;
            border-radius: 7px;
            outline: none;
            text-align: center;
            font-size: 26px;
            font-weight: bold;
            letter-spacing: 10px;
        }

        .otp-input:focus {
            border-color: #D4AF37;
        }

        .btn-gold {
            width: 100%;
            padding: 13px;
            margin-top: 22px;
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

    <h2>Xác thực mã OTP</h2>

    <p class="subtitle">
        Vui lòng kiểm tra email và nhập mã OTP gồm 6 chữ số
        mà UTECoffe đã gửi cho bạn.
        Mã xác thực có hiệu lực trong 5 phút.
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

    <form action="${pageContext.request.contextPath}/auth/verify-otp"
          method="POST">

        <input type="hidden"
               name="${_csrf.parameterName}"
               value="${_csrf.token}">

        <label for="otp" style="display:block; margin-bottom:12px;">
            Mã xác thực OTP
        </label>

        <input type="text"
               id="otp"
               name="otp"
               class="otp-input"
               placeholder="000000"
               maxlength="6"
               minlength="6"
               pattern="[0-9]{6}"
               inputmode="numeric"
               autocomplete="one-time-code"
               required
               autofocus>

        <button type="submit" class="btn-gold">
            Xác nhận OTP
        </button>

    </form>

    <a href="${pageContext.request.contextPath}/auth/forgot-password"
       class="back-link">
        ← Quay lại nhập email
    </a>

</div>

</body>
</html>

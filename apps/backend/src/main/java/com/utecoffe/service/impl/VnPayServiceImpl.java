package com.utecoffe.service.impl;

import com.utecoffe.entity.Order;
import com.utecoffe.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class VnPayServiceImpl implements VnPayService {

    @Value("${vnpay.tmn-code:UTECOF01}")
    private String tmnCode;

    @Value("${vnpay.hash-secret:SECRET_HASH_KEY_VNPAY_2026_SANDBOX_KEY}")
    private String hashSecret;

    @Value("${vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String payUrl;

    @Value("${vnpay.return-url:http://localhost:8080/api/payments/vnpay/callback}")
    private String returnUrl;

    @Override
    public String createPaymentUrl(Order order, HttpServletRequest request) {
        if (order == null || order.getOrderCode() == null) {
            throw new IllegalArgumentException("Thông tin đơn hàng thanh toán VNPAY không hợp lệ");
        }
        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);

        java.math.BigDecimal finalAmt = order.getFinalAmount() != null
                ? order.getFinalAmount().max(java.math.BigDecimal.ZERO)
                : java.math.BigDecimal.ZERO;
        long amount = finalAmt.multiply(java.math.BigDecimal.valueOf(100))
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValue();
        vnpParams.put("vnp_Amount", String.valueOf(amount));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", order.getOrderCode());
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang UTECoffe: " + order.getOrderCode());
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);

        String rawXff = request != null ? request.getHeader("X-Forwarded-For") : null;
        String ip = null;
        if (rawXff != null && !rawXff.isBlank() && !"unknown".equalsIgnoreCase(rawXff)) {
            String first = rawXff.split(",")[0].trim();
            if (!first.isEmpty() && first.length() <= 45 && first.matches("[0-9a-fA-F:.]+")) {
                ip = first;
            }
        }
        if (ip == null && request != null) {
            String remote = request.getRemoteAddr();
            if (remote != null && !remote.isBlank()) {
                ip = remote.length() > 45 ? remote.substring(0, 45) : remote;
            }
        }
        vnpParams.put("vnp_IpAddr", (ip != null && !ip.isBlank()) ? ip : "127.0.0.1");

        // Asia/Ho_Chi_Minh = UTC+07:00 (Note: POSIX Etc/GMT+7 is UTC-07:00 and would expire links immediately!)
        TimeZone vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        Calendar cld = Calendar.getInstance(vnTz);
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        formatter.setTimeZone(vnTz);
        vnpParams.put("vnp_CreateDate", formatter.format(cld.getTime()));

        cld.add(Calendar.MINUTE, 15);
        vnpParams.put("vnp_ExpireDate", formatter.format(cld.getTime()));

        // Sort non-empty params deterministically without trailing '&'
        List<String> fieldNames = new ArrayList<>(vnpParams.keySet());
        Collections.sort(fieldNames);

        List<String> hashPairs = new ArrayList<>();
        List<String> queryPairs = new ArrayList<>();
        for (String fieldName : fieldNames) {
            String fieldValue = vnpParams.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                String encValue = URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII);
                String encName = URLEncoder.encode(fieldName, StandardCharsets.US_ASCII);
                hashPairs.add(fieldName + '=' + encValue);
                queryPairs.add(encName + '=' + encValue);
            }
        }

        String hashData = String.join("&", hashPairs);
        String query = String.join("&", queryPairs);
        String secureHash = hmacSHA512(hashSecret, hashData);
        return payUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    @Override
    public boolean verifyCallback(Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) return false;
        String vnpSecureHash = queryParams.get("vnp_SecureHash");
        if (vnpSecureHash == null || vnpSecureHash.isBlank()) return false;

        Map<String, String> fields = new HashMap<>(queryParams);
        fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");

        List<String> fieldNames = new ArrayList<>(fields.keySet());
        Collections.sort(fieldNames);

        List<String> hashPairs = new ArrayList<>();
        for (String fieldName : fieldNames) {
            String fieldValue = fields.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                hashPairs.add(fieldName + '=' + URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
            }
        }

        String calculatedHash = hmacSHA512(hashSecret, String.join("&", hashPairs));
        if (calculatedHash.isEmpty()) return false;
        return java.security.MessageDigest.isEqual(
                calculatedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII),
                vnpSecureHash.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII)
        );
    }

    private String hmacSHA512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac.init(secretKey);
            byte[] hash = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            return "";
        }
    }
}

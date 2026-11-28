package com.utecoffe.service.impl;

import com.utecoffe.entity.Order;
import com.utecoffe.service.VietQrService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class VietQrServiceImpl implements VietQrService {

    @Value("${vietqr.bank-id:ICB}")
    private String bankId; // VietinBank (970415 / ICB), VCB, MB, etc.

    @Value("${vietqr.bank-bin:970415}")
    private String bankBin;

    @Value("${vietqr.account-no:108868686868}")
    private String accountNo;

    @Value("${vietqr.account-name:UTECOFFE SPECIALTY}")
    private String accountName;

    @Value("${vietqr.template:compact2}")
    private String template;

    @Override
    public String generateVietQrUrl(Order order) {
        java.math.BigDecimal finalAmt = (order != null && order.getFinalAmount() != null)
                ? order.getFinalAmount().max(java.math.BigDecimal.ZERO)
                : java.math.BigDecimal.ZERO;
        String amountStr = finalAmt.setScale(0, java.math.RoundingMode.HALF_UP).toBigInteger().toString();
        String code = (order != null && order.getOrderCode() != null) ? order.getOrderCode() : "UTECOFFE";
        String description = "THANH TOAN DON " + code;
        String encodedDesc = URLEncoder.encode(description, StandardCharsets.UTF_8);
        String encodedAccountName = URLEncoder.encode(accountName != null ? accountName : "UTECOFFE SPECIALTY", StandardCharsets.UTF_8);

        return String.format(
                "https://img.vietqr.io/image/%s-%s-%s.png?amount=%s&addInfo=%s&accountName=%s",
                bankId,
                accountNo,
                template,
                amountStr,
                encodedDesc,
                encodedAccountName
        );
    }

    /**
     * Generates standard EMVCo Merchant-Presented Mode (MPM) QR payload.
     * Includes Tag 00..62 (enforcing strict EMVCo ASCII & max field lengths) and computes Tag 63 CRC-16 (CCITT-FALSE 0x1021).
     */
    @Override
    public String generateEmvCoPayload(Order order) {
        StringBuilder sb = new StringBuilder();

        // Tag 00: Payload Format Indicator (01)
        appendTlv(sb, "00", "01");

        // Tag 01: Point of Initiation Method (12 = Dynamic QR)
        appendTlv(sb, "01", "12");

        // Tag 38: Merchant Account Information (NAPAS247)
        StringBuilder napas = new StringBuilder();
        appendTlv(napas, "00", "A000000727"); // NAPAS AID
        StringBuilder bankInfo = new StringBuilder();
        appendTlv(bankInfo, "00", bankBin != null && !bankBin.isBlank() ? bankBin.trim() : "970415");
        appendTlv(bankInfo, "01", accountNo != null && !accountNo.isBlank() ? accountNo.trim() : "108868686868");
        appendTlv(napas, "01", bankInfo.toString());
        appendTlv(napas, "02", "QRIBFTTA"); // Service Code: Transfer to Account
        appendTlv(sb, "38", napas.toString());

        // Tag 53: Transaction Currency (704 = VND)
        appendTlv(sb, "53", "704");

        // Tag 54: Transaction Amount
        java.math.BigDecimal finalAmt = (order != null && order.getFinalAmount() != null)
                ? order.getFinalAmount().max(java.math.BigDecimal.ZERO)
                : java.math.BigDecimal.ZERO;
        if (finalAmt.signum() > 0) {
            String amountStr = finalAmt.setScale(0, java.math.RoundingMode.HALF_UP).toBigInteger().toString();
            appendTlv(sb, "54", sanitizeEmvAscii(amountStr, 13));
        }

        // Tag 58: Country Code (VN)
        appendTlv(sb, "58", "VN");

        // Tag 59: Merchant Name (EMVCo max 25 ASCII chars)
        String safeMerchant = sanitizeEmvAscii(accountName != null && !accountName.isBlank() ? accountName : "UTECOFFE", 25);
        appendTlv(sb, "59", safeMerchant.isEmpty() ? "UTECOFFE" : safeMerchant);

        // Tag 60: Merchant City (EMVCo max 15 ASCII chars)
        appendTlv(sb, "60", "HO CHI MINH");

        // Tag 62: Additional Data Field (Subtag 08 Purpose max 25 ASCII chars)
        String code = (order != null && order.getOrderCode() != null) ? order.getOrderCode() : "UTECOFFE";
        StringBuilder addData = new StringBuilder();
        appendTlv(addData, "08", sanitizeEmvAscii("TT " + code, 25));
        appendTlv(sb, "62", addData.toString());

        // Tag 63: CRC-16 (Tag + Length + 4-char CRC)
        sb.append("6304");
        String crc = calculateCrc16(sb.toString());
        sb.append(crc);

        return sb.toString();
    }

    private static String sanitizeEmvAscii(String raw, int maxLen) {
        if (raw == null) return "";
        String decomposed = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replaceAll("[^A-Za-z0-9 \\-_.]", "")
                .trim();
        return decomposed.length() > maxLen ? decomposed.substring(0, maxLen).trim() : decomposed;
    }

    private void appendTlv(StringBuilder sb, String tag, String value) {
        if (value == null) return;
        sb.append(tag);
        sb.append(String.format("%02d", value.length()));
        sb.append(value);
    }

    /**
     * Calculates CRC-16/CCITT-FALSE checksum (polynomial 0x1021, initial value 0xFFFF).
     */
    public static String calculateCrc16(String str) {
        int crc = 0xFFFF;
        int polynomial = 0x1021;
        byte[] bytes = str.getBytes(StandardCharsets.US_ASCII);
        for (byte b : bytes) {
            for (int i = 0; i < 8; i++) {
                boolean bit = ((b >> (7 - i) & 1) == 1);
                boolean c15 = ((crc >> 15 & 1) == 1);
                crc <<= 1;
                if (c15 ^ bit) {
                    crc ^= polynomial;
                }
            }
        }
        crc &= 0xFFFF;
        return String.format("%04X", crc);
    }
}

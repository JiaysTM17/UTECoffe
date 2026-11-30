package com.utecoffe.service.impl;

import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.TableReservation;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.service.EmailService;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Value("${spring.mail.username:contact@utecoffe.vn}")
    private String fromEmail;

    @Override
    @Async
    public void sendOrderReceipt(Order order) {
        if (mailSender == null || order == null) {
            return;
        }

        try {
            String recipientEmail = (order.getUser() != null) ? order.getUser().getEmail() : null;
            if (recipientEmail == null || recipientEmail.isBlank()) {
                return;
            }
            String safeRecipientName = escapeHtml(order.getRecipientName() != null ? order.getRecipientName() : "Quý Khách");
            String safeStoreName = escapeHtml(order.getStore() != null ? order.getStore().getName() : "UTECoffe Flagship");
            String safeOrderCode = escapeHtml(order.getOrderCode() != null ? order.getOrderCode() : "");
            BigDecimal finalAmount = order.getFinalAmount() != null ? order.getFinalAmount() : BigDecimal.ZERO;

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, "UTECOFFE Specialty Roastery");
            helper.setTo(recipientEmail);
            helper.setSubject("[UTECOFFE] Xác nhận đơn hàng #" + sanitizeSubjectToken(order.getOrderCode()));

            List<OrderItem> items = order.getId() != null ? orderItemRepository.findByOrderId(order.getId()) : List.of();
            StringBuilder itemsHtml = new StringBuilder();
            if (items != null) {
                for (OrderItem item : items) {
                    if (item == null) continue;
                    String pName = escapeHtml(item.getProduct() != null ? item.getProduct().getName() : "Thức uống đặc sản");
                    int qty = item.getQuantity() != null ? item.getQuantity() : 1;
                    BigDecimal sub = item.getSubtotal() != null ? item.getSubtotal() : BigDecimal.ZERO;
                    itemsHtml.append("<tr>")
                            .append("<td style='padding: 8px; border-bottom: 1px solid #EEE;'>").append(pName).append("</td>")
                            .append("<td style='padding: 8px; border-bottom: 1px solid #EEE; text-align: center;'>").append(qty).append("</td>")
                            .append("<td style='padding: 8px; border-bottom: 1px solid #EEE; text-align: right;'>").append(sub.toBigInteger()).append(" đ</td>")
                            .append("</tr>");
                }
            }

            String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border: 1px solid #D4AF37; border-radius: 8px;'>"
                    + "<div style='text-align: center; margin-bottom: 20px;'>"
                    + "<h2 style='color: #1A1715; margin: 0;'>UTE<span style='color: #D4AF37;'>COFFE</span></h2>"
                    + "<p style='color: #7A7268; margin: 5px 0 0; font-size: 13px;'>SPECIALTY TEA & COFFEE ROASTERY</p>"
                    + "</div>"
                    + "<h3 style='color: #2E7D32;'>Cảm ơn bạn đã đặt hàng tại UTECoffe!</h3>"
                    + "<p>Xin chào <strong>" + safeRecipientName + "</strong>,</p>"
                    + "<p>Đơn hàng của bạn đã được tiếp nhận và chuyển đến quầy pha chế chi nhánh <strong>" + safeStoreName + "</strong>.</p>"
                    + "<table style='width: 100%; border-collapse: collapse; margin: 20px 0;'>"
                    + "<tr style='background: #F8F5EE;'>"
                    + "<th style='padding: 8px; text-align: left;'>Món</th>"
                    + "<th style='padding: 8px; text-align: center;'>Số Lượng</th>"
                    + "<th style='padding: 8px; text-align: right;'>Thành Tiền</th>"
                    + "</tr>"
                    + itemsHtml
                    + "</table>"
                    + "<p style='text-align: right; font-size: 16px; margin-top: 15px;'>"
                    + "<strong>Tổng thanh toán: <span style='color: #D32F2F;'>" + finalAmount.toBigInteger() + " đ</span></strong>"
                    + "</p>"
                    + "<hr style='border: none; border-top: 1px solid #DDD; margin: 20px 0;'>"
                    + "<p style='font-size: 12px; color: #888; text-align: center;'>Hotline: 1900 2026 • 01 Võ Văn Ngân, TP. Thủ Đức, TP.HCM</p>"
                    + "</div>";

            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("Notice: Could not dispatch order receipt email: {}", ex.getMessage());
        }
    }

    @Override
    @Async
    public void sendReservationConfirmation(TableReservation reservation) {
        if (mailSender == null || reservation == null) {
            return;
        }

        try {
            String recipientEmail = (reservation.getUser() != null) ? reservation.getUser().getEmail() : null;
            if (recipientEmail == null || recipientEmail.isBlank()) {
                return;
            }
            String safeUserName = escapeHtml(reservation.getUser().getFullName() != null ? reservation.getUser().getFullName() : "Quý Khách");
            String safeStoreName = escapeHtml(reservation.getStore() != null ? reservation.getStore().getName() : "UTECoffe Flagship");

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail, "UTECOFFE Specialty Roastery");
            helper.setTo(recipientEmail);
            helper.setSubject("[UTECOFFE] Xác nhận yêu cầu đặt bàn tại " + sanitizeSubjectToken(
                    reservation.getStore() != null ? reservation.getStore().getName() : "UTECoffe Flagship"));

            String htmlContent = "<div style='font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border: 1px solid #D4AF37; border-radius: 8px;'>"
                    + "<h2 style='color: #1A1715;'>UTE<span style='color: #D4AF37;'>COFFE</span> Đặt Bàn</h2>"
                    + "<p>Xin chào <strong>" + safeUserName + "</strong>,</p>"
                    + "<p>Yêu cầu đặt bàn của bạn vào lúc <strong>" + escapeHtml(String.valueOf(reservation.getReservationTime())) + "</strong> tại chi nhánh <strong>" + safeStoreName + "</strong> cho <strong>" + reservation.getGuestCount() + " khách</strong> đã được ghi nhận.</p>"
                    + "<p>Nhân viên chi nhánh sẽ liên hệ lại với bạn trong ít phút để xác nhận vị trí bàn tốt nhất.</p>"
                    + "</div>";

            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("Notice: Could not dispatch reservation confirmation email: {}", ex.getMessage());
        }
    }

    public static String sanitizeSubjectToken(String input) {
        if (input == null) return "";
        String cleaned = input.replaceAll("[\\r\\n\\t]+", " ").trim();
        return cleaned.length() > 100 ? cleaned.substring(0, 100) : cleaned;
    }

    public static String escapeHtml(String input) {
        if (input == null) return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}

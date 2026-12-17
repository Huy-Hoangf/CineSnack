package com.cinesnack.payment.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class GmailMessageBuilder {

    private final String senderEmail;
    private final String publicBaseUrl;
    private final ObjectMapper mapper;

    public GmailMessageBuilder(
            @Value("${mail.gmail.sender-email:}") String senderEmail,
            @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl,
            ObjectMapper mapper) {
        this.senderEmail = senderEmail;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
        this.mapper = mapper;
    }

    String taoJsonThu(PaymentConfirmed payment, PaymentEmailDetails details, byte[] pdf) {
        String recipient = diaChiThuHopLe(payment.recipient());
        String sender = diaChiThuHopLe(senderEmail);
        String subject = "Xác nhận thanh toán đơn " + payment.orderCode();
        var content = new StringBuilder(
                "CineSnack xác nhận đơn " +
                        payment.orderCode() +
                        " đã thanh toán thành công. Tổng tiền: " +
                        payment.total().toPlainString() +
                        " VND.\nHóa đơn đã thanh toán được đính kèm dưới dạng PDF.\n");
        for (var ticket : details.tickets()) {
            content.append("\nMã in vé ghế ").append(ticket.nhanGhe()).append(" — ").append(ticket.ma());
        }
        for (var invoice : details.invoices()) {
            if ("BONG_NUOC".equals(invoice.loai())) {
                content.append("\nMã nhận bắp nước — ").append(invoice.ma());
            }
        }
        String orderUrl = publicBaseUrl + "/html/orders.html?code=" + encode(payment.orderCode());
        if (payment.guestAccessToken() != null) {
            content.append("\n\nXem lại vé và hóa đơn: " + orderUrl +
                    "&guest=1#access=" +
                    payment.guestAccessToken() +
                    "\nKhông chia sẻ liên kết này; liên kết có hiệu lực 90 ngày.");
        } else if (details.accountOrder()) {
            content.append("\n\nXem lại vé và hóa đơn: ").append(orderUrl)
                    .append("\nNếu được yêu cầu, hãy đăng nhập bằng tài khoản đã đặt đơn.");
        }
        String boundary = "CineSnack-" + UUID.randomUUID();
        String filename = "CineSnack-HoaDon-" + payment.orderCode().replaceAll("[^A-Za-z0-9_-]", "") + ".pdf";
        var base64 = Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII));
        String mime = "From: CineSnack <" +
                sender +
                ">\r\n" +
                "To: " +
                recipient +
                "\r\n" +
                "Subject: =?UTF-8?B?" +
                Base64.getEncoder().encodeToString(
                        subject.getBytes(StandardCharsets.UTF_8))
                +
                "?=\r\n" +
                "MIME-Version: 1.0\r\n" +
                "Content-Type: multipart/mixed; boundary=\"" + boundary + "\"\r\n\r\n" +
                "--" + boundary + "\r\n" +
                "Content-Type: text/plain; charset=UTF-8\r\n" +
                "Content-Transfer-Encoding: base64\r\n\r\n" +
                base64.encodeToString(content.toString().getBytes(StandardCharsets.UTF_8)) + "\r\n" +
                "--" + boundary + "\r\n" +
                "Content-Type: application/pdf; name=\"" + filename + "\"\r\n" +
                "Content-Disposition: attachment; filename=\"" + filename + "\"\r\n" +
                "Content-Transfer-Encoding: base64\r\n\r\n" +
                base64.encodeToString(pdf) + "\r\n" +
                "--" + boundary + "--\r\n";
        String raw = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(mime.getBytes(StandardCharsets.UTF_8));
        return mapper.writeValueAsString(Map.of("raw", raw));
    }

    private static String diaChiThuHopLe(String value) {
        if (value == null ||
                !value.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ");
        }
        return value;
    }

    String taoJsonThuDonGian(String nguoiNhan, String tieuDe, String noiDung) {
        String mime = "From: CineSnack <" + diaChiThuHopLe(senderEmail) + ">\r\nTo: " + diaChiThuHopLe(nguoiNhan) +
                "\r\nSubject: =?UTF-8?B?" + Base64.getEncoder().encodeToString(tieuDe.getBytes(StandardCharsets.UTF_8))
                +
                "?=\r\nMIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n"
                +
                Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(noiDung.getBytes(StandardCharsets.UTF_8));
        return mapper.writeValueAsString(Map.of("raw",
                Base64.getUrlEncoder().withoutPadding().encodeToString(mime.getBytes(StandardCharsets.UTF_8))));
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}

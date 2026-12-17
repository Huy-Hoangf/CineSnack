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
public class BoTaoThuGmail {

    private final String senderEmail;
    private final String publicBaseUrl;
    private final ObjectMapper mapper;

    public BoTaoThuGmail(
        @Value("${mail.gmail.sender-email:}") String senderEmail,
        @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl,
        ObjectMapper mapper
    ) {
        this.senderEmail = senderEmail;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
        this.mapper = mapper;
    }

    String taoJsonThu(ThanhToanDaXacNhan thanhToan, ChiTietThuThanhToan chiTiet, byte[] pdf) {
        String nguoiNhan = diaChiThuHopLe(thanhToan.nguoiNhan());
        String nguoiGui = diaChiThuHopLe(senderEmail);
        String tieuDe = "Xác nhận thanh toán đơn " + thanhToan.maDonHang();
        var noiDung = new StringBuilder(
            "CineSnack xác nhận đơn " +
                thanhToan.maDonHang() +
                " đã thanh toán thành công. Tổng tiền: " +
                thanhToan.tongTien().toPlainString() +
                " VND.\nHóa đơn đã thanh toán được đính kèm dưới dạng PDF.\n"
        );
        for (var ve : chiTiet.cacVe()) {
            noiDung.append("\nMã in vé ghế ").append(ve.nhanGhe()).append(" — ").append(ve.ma());
        }
        for (var invoice : chiTiet.cacHoaDon()) {
            if ("BONG_NUOC".equals(invoice.loai())) {
                noiDung.append("\nMã nhận bắp nước — ").append(invoice.ma());
            }
        }
        String orderUrl = publicBaseUrl + "/html/orders.html?code=" + encode(thanhToan.maDonHang());
        if (thanhToan.tokenTruyCapDonKhach() != null) {
            noiDung.append(
                "\n\nXem lại vé và hóa đơn: " +
                    orderUrl +
                    "&guest=1#access=" +
                    thanhToan.tokenTruyCapDonKhach() +
                    "\nKhông chia sẻ liên kết này; liên kết có hiệu lực 90 ngày."
            );
        } else if (chiTiet.donCoTaiKhoan()) {
            noiDung
                .append("\n\nXem lại vé và hóa đơn: ")
                .append(orderUrl)
                .append("\nNếu được yêu cầu, hãy đăng nhập bằng tài khoản đã đặt đơn.");
        }
        String boundary = "CineSnack-" + UUID.randomUUID();
        String filename =
            "CineSnack-HoaDon-" + thanhToan.maDonHang().replaceAll("[^A-Za-z0-9_-]", "") + ".pdf";
        var base64 = Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII));
        String mime =
            "From: CineSnack <" +
            nguoiGui +
            ">\r\n" +
            "To: " +
            nguoiNhan +
            "\r\n" +
            "Subject: =?UTF-8?B?" +
            Base64.getEncoder().encodeToString(tieuDe.getBytes(StandardCharsets.UTF_8)) +
            "?=\r\n" +
            "MIME-Version: 1.0\r\n" +
            "Content-Type: multipart/mixed; boundary=\"" +
            boundary +
            "\"\r\n\r\n" +
            "--" +
            boundary +
            "\r\n" +
            "Content-Type: text/plain; charset=UTF-8\r\n" +
            "Content-Transfer-Encoding: base64\r\n\r\n" +
            base64.encodeToString(noiDung.toString().getBytes(StandardCharsets.UTF_8)) +
            "\r\n" +
            "--" +
            boundary +
            "\r\n" +
            "Content-Type: application/pdf; name=\"" +
            filename +
            "\"\r\n" +
            "Content-Disposition: attachment; filename=\"" +
            filename +
            "\"\r\n" +
            "Content-Transfer-Encoding: base64\r\n\r\n" +
            base64.encodeToString(pdf) +
            "\r\n" +
            "--" +
            boundary +
            "--\r\n";
        String raw = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(mime.getBytes(StandardCharsets.UTF_8));
        return mapper.writeValueAsString(Map.of("raw", raw));
    }

    private static String diaChiThuHopLe(String giaTri) {
        if (giaTri == null || !giaTri.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ");
        }
        return giaTri;
    }

    String taoJsonThuDonGian(String nguoiNhan, String tieuDe, String noiDung) {
        String mime =
            "From: CineSnack <" +
            diaChiThuHopLe(senderEmail) +
            ">\r\nTo: " +
            diaChiThuHopLe(nguoiNhan) +
            "\r\nSubject: =?UTF-8?B?" +
            Base64.getEncoder().encodeToString(tieuDe.getBytes(StandardCharsets.UTF_8)) +
            "?=\r\nMIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n\r\n" +
            Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(
                noiDung.getBytes(StandardCharsets.UTF_8)
            );
        return mapper.writeValueAsString(
            Map.of(
                "raw",
                Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(mime.getBytes(StandardCharsets.UTF_8))
            )
        );
    }

    private static String encode(String giaTri) {
        return URLEncoder.encode(giaTri, StandardCharsets.UTF_8);
    }
}

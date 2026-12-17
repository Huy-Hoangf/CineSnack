package com.cinesnack.payment.service;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuThanhToanQr {

    public record ThanhToanQr(
        @JsonProperty("amount") BigDecimal soTien,
        @JsonProperty("content") String noiDung,
        @JsonProperty("imageUrl") String diaChiAnh,
        @JsonProperty("bankName") String tenNganHang,
        @JsonProperty("accountNo") String soTaiKhoan,
        @JsonProperty("accountName") String tenChuTaiKhoan,
        @JsonProperty("expiresAt") OffsetDateTime hetHanLuc,
        @JsonProperty("serverTime") OffsetDateTime gioServer,
        @JsonProperty("autoConfirm") boolean tuDongXacNhan
    ) {}

    private final DichVuDonHang donHang;
    private final String maNganHang;
    private final String soTaiKhoan;
    private final String tenChuTaiKhoan;
    private final String tenNganHang;
    private final boolean tuDongXacNhan;
    private final Clock dongHo;

    @Autowired
    public DichVuThanhToanQr(
        DichVuDonHang donHang,
        @Value("${payment.qr.bank-id:}") String maNganHang,
        @Value("${payment.qr.account-no:}") String soTaiKhoan,
        @Value("${payment.qr.account-name:}") String tenChuTaiKhoan,
        @Value("${payment.qr.bank-name:Techcombank}") String tenNganHang,
        @Value("${payment.sepay.webhook-secret:}") String khoaWebhook,
        Clock dongHo
    ) {
        this.donHang = donHang;
        this.maNganHang = maNganHang;
        this.soTaiKhoan = soTaiKhoan;
        this.tenChuTaiKhoan = tenChuTaiKhoan;
        this.tenNganHang = tenNganHang;
        this.tuDongXacNhan = !khoaWebhook.isBlank();
        this.dongHo = dongHo;
    }

    public DichVuThanhToanQr(
        DichVuDonHang donHang,
        String maNganHang,
        String soTaiKhoan,
        String tenChuTaiKhoan,
        Clock dongHo
    ) {
        this(donHang, maNganHang, soTaiKhoan, tenChuTaiKhoan, "Techcombank", "", dongHo);
    }

    public ThanhToanQr layQr(String ma, String thuDienTu) {
        return taoQr(donHang.layDonDuocPhepTruyCap(ma, thuDienTu));
    }

    public ThanhToanQr layQrKhach(String ma, Set<String> maDonTrongPhien) {
        return taoQr(donHang.layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien));
    }

    private ThanhToanQr taoQr(DonHang don) {
        LocalDateTime hienTai = LocalDateTime.now(dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
        if (
            !"CHO_THANH_TOAN".equals(don.trangThai()) ||
            (don.hetHanLuc() != null && !don.hetHanLuc().isAfter(hienTai))
        ) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn không còn chờ thanh toán");
        }
        if (!maNganHang.matches("[A-Za-z0-9]{2,20}") || !soTaiKhoan.matches("[A-Za-z0-9]{4,19}")) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Chưa cấu hình tài khoản nhận chuyển khoản"
            );
        }
        long tien;
        try {
            tien = don.tongTien().longValueExact();
        } catch (ArithmeticException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số tiền QR phải là VND nguyên");
        }
        if (tien <= 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Số tiền QR phải lớn hơn 0"
        );
        String noiDung = don.ma();
        String duongDan =
            "https://img.vietqr.io/image/" +
            maNganHang +
            "-" +
            soTaiKhoan +
            "-qr_only.svg?amount=" +
            tien +
            "&addInfo=" +
            maHoa(noiDung) +
            "&accountName=" +
            maHoa(tenChuTaiKhoan);
        return new ThanhToanQr(
            don.tongTien(),
            noiDung,
            duongDan,
            tenNganHang,
            soTaiKhoan,
            tenChuTaiKhoan,
            don.hetHanLuc() == null ? null : don.hetHanLuc().atOffset(ZoneOffset.ofHours(7)),
            hienTai.atOffset(ZoneOffset.ofHours(7)),
            tuDongXacNhan && noiDung.matches("(?i)DH[0-9a-f]{28}")
        );
    }

    private String maHoa(String giaTri) {
        return URLEncoder.encode(giaTri, StandardCharsets.UTF_8);
    }
}

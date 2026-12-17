package com.cinesnack.payment.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class DichVuWebhookSePay {

    private static final Logger LOG = LoggerFactory.getLogger(DichVuWebhookSePay.class);
    private static final Pattern MA_DON = Pattern.compile(
        "DH[0-9a-f]{28}",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MA_TRONG_NOI_DUNG = Pattern.compile(
        "(?<![a-z0-9])" + MA_DON.pattern() + "(?![a-z0-9])",
        Pattern.CASE_INSENSITIVE
    );
    private final DichVuThanhToan thanhToan;
    private final DichVuTiepNhanSePay tiepNhan;
    private final ObjectMapper mapper;
    private final Clock dongHo;
    private final String khoa;
    private final String soTaiKhoan;

    public DichVuWebhookSePay(
        DichVuThanhToan thanhToan,
        ObjectMapper mapper,
        Clock dongHo,
        @Value("${payment.sepay.webhook-secret:}") String khoa,
        @Value("${payment.qr.account-no:}") String soTaiKhoan
    ) {
        this(thanhToan, mapper, dongHo, khoa, soTaiKhoan, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DichVuWebhookSePay(
        DichVuThanhToan thanhToan,
        ObjectMapper mapper,
        Clock dongHo,
        @Value("${payment.sepay.webhook-secret:}") String khoa,
        @Value("${payment.qr.account-no:}") String soTaiKhoan,
        DichVuTiepNhanSePay tiepNhan
    ) {
        this.tiepNhan = tiepNhan;
        this.thanhToan = thanhToan;
        this.mapper = mapper;
        this.dongHo = dongHo;
        this.khoa = khoa;
        this.soTaiKhoan = soTaiKhoan;
    }

    public void nhan(String mocThoiGian, String signature, byte[] noiDung) {
        if (khoa.isBlank() || soTaiKhoan.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        if (noiDung == null || noiDung.length > 65536) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Webhook vượt giới hạn dữ liệu."
        );
        xacThuc(mocThoiGian, signature, noiDung);

        JsonNode giaoDich;
        try {
            giaoDich = mapper.readTree(noiDung);
        } catch (JacksonException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        JsonNode maSo = giaoDich.path("id");
        // SePay's signed "Gửi thử" payload uses id=0 and must never confirm an order.
        if (maSo.isIntegralNumber() && maSo.canConvertToLong() && maSo.asLong() == 0) {
            return;
        }
        JsonNode tien = giaoDich.path("transferAmount");
        if (
            !maSo.isIntegralNumber() ||
            !maSo.canConvertToLong() ||
            maSo.asLong() <= 0 ||
            !tien.isIntegralNumber() ||
            !tien.canConvertToLong() ||
            tien.asLong() <= 0
        ) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        if (!"in".equals(giaoDich.path("transferType").asString(""))) return;
        boolean dungTaiKhoan = soTaiKhoan.equals(giaoDich.path("accountNumber").asString(""));

        String ma = giaoDich.path("code").asString("");
        if (!MA_DON.matcher(ma).matches()) {
            var maTrongNoiDung = MA_TRONG_NOI_DUNG.matcher(giaoDich.path("content").asString(""));
            if (!maTrongNoiDung.find()) {
                xuLy(
                    "KHONG_XAC_DINH",
                    giaoDich,
                    noiDung,
                    dungTaiKhoan ? "SAI_NOI_DUNG" : "SAI_TAI_KHOAN"
                );
                return;
            }
            ma = maTrongNoiDung.group();
            if (maTrongNoiDung.find()) {
                xuLy(
                    "KHONG_XAC_DINH",
                    giaoDich,
                    noiDung,
                    dungTaiKhoan ? "SAI_NOI_DUNG" : "SAI_TAI_KHOAN"
                );
                return;
            }
        }
        // Codes.taoMa tạo tiền tố viết hoa và hậu tố UUID viết thường.
        String maDon = "DH" + ma.substring(2).toLowerCase(Locale.ROOT);
        if (!dungTaiKhoan) {
            xuLy(maDon, giaoDich, noiDung, "SAI_TAI_KHOAN");
            return;
        }
        if (!xuLy(maDon, giaoDich, noiDung, null)) {
            LOG.info("Giao dịch SePay {} của đơn {} cần đối soát", maSo.asLong(), maDon);
        }
    }

    private boolean xuLy(String maDon, JsonNode duLieu, byte[] noiDungGoc, String lyDo) {
        long ma = duLieu.path("id").asLong();
        var soTien = duLieu.path("transferAmount").decimalValue();
        if (tiepNhan == null) {
            if (lyDo == null) return thanhToan.xacNhanSePay(maDon, ma, soTien);
            thanhToan.ghiNhanSePayBatThuong(maDon, ma, soTien, lyDo);
            return false;
        }
        String thamChieu = duLieu.path("referenceCode").asString("");
        if (
            thamChieu.length() > 100 || duLieu.path("accountNumber").asString("").length() > 100
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Thông tin ngân hàng vượt giới hạn."
        );
        java.time.LocalDateTime giaoDichLuc = null;
        try {
            giaoDichLuc = java.time.LocalDateTime.parse(
                duLieu.path("transactionDate").asString(""),
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            );
        } catch (java.time.format.DateTimeParseException loi) {
            /* Giữ NULL khi ngân hàng không cung cấp thời điểm hợp lệ. */
        }
        String bam;
        try {
            bam = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(noiDungGoc));
        } catch (GeneralSecurityException loi) {
            throw new IllegalStateException("Thiếu SHA-256", loi);
        }
        return tiepNhan.nhan(
            new com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay(
                ma,
                maDon,
                thamChieu.isBlank() ? null : thamChieu,
                duLieu.path("accountNumber").asString(""),
                soTien,
                giaoDichLuc,
                new String(noiDungGoc, StandardCharsets.UTF_8),
                bam,
                null
            ),
            lyDo
        );
    }

    private void xacThuc(String mocThoiGian, String signature, byte[] noiDung) {
        if (
            mocThoiGian == null ||
            !mocThoiGian.matches("[0-9]{1,12}") ||
            signature == null ||
            !signature.matches("sha256=[0-9a-fA-F]{64}")
        ) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        long gioKy = Long.parseLong(mocThoiGian);
        long hienTai = dongHo.instant().getEpochSecond();
        if (gioKy < hienTai - 300 || gioKy > hienTai + 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(khoa.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            hmac.update((mocThoiGian + ".").getBytes(StandardCharsets.US_ASCII));
            byte[] chuKy = HexFormat.of().parseHex(signature.substring(7));
            if (!MessageDigest.isEqual(hmac.doFinal(noiDung), chuKy)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không thể kiểm tra chữ ký SePay", e);
        }
    }
}

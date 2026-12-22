package com.cinesnack.booking.security;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DichVuTokenDonKhach {

    private static final Duration THOI_HAN = Duration.ofDays(90);
    private final byte[] khoaBiMat;
    private final Clock dongHo;
    private final KhoDonHang khoDonHang;

    @Autowired
    public DichVuTokenDonKhach(
        @Value("${security.guest-link-secret:}") String khoaBiMatMaHoa,
        Clock dongHo,
        KhoDonHang khoDonHang
    ) {
        this.khoaBiMat = khoaBiMatMaHoa.isBlank()
            ? new byte[0]
            : Base64.getDecoder().decode(khoaBiMatMaHoa);
        if (khoaBiMat.length != 0 && khoaBiMat.length < 32) {
            throw new IllegalArgumentException("Khóa liên kết đơn guest phải có ít nhất 32 byte");
        }
        this.dongHo = dongHo;
        this.khoDonHang = khoDonHang;
    }

    public DichVuTokenDonKhach(String khoaBiMatMaHoa, Clock dongHo) {
        this(khoaBiMatMaHoa, dongHo, null);
    }

    public boolean hopLe(String ma, String token) {
        return khoDonHang != null && hopLe(khoDonHang.timTheoMa(ma), token);
    }

    public String tao(DonHang donHang) {
        if (
            khoaBiMat.length == 0 || donHang.maNguoiDung() != null || donHang.thuDienTu() == null
        ) return null;
        long hetHan = Instant.now(dongHo).plus(THOI_HAN).getEpochSecond();
        return (
            hetHan +
            "." +
            Base64.getUrlEncoder().withoutPadding().encodeToString(kyToken(donHang, hetHan))
        );
    }

    public boolean hopLe(DonHang donHang, String token) {
        if (
            khoaBiMat.length == 0 ||
            donHang == null ||
            donHang.maNguoiDung() != null ||
            !"DA_THANH_TOAN".equals(donHang.trangThai()) ||
            donHang.thuDienTu() == null ||
            token == null ||
            !token.matches("[0-9]{1,12}\\.[A-Za-z0-9_-]{43}")
        ) return false;
        int dot = token.indexOf('.');
        try {
            long hetHan = Long.parseLong(token.substring(0, dot));
            if (
                hetHan <= Instant.now(dongHo).getEpochSecond() ||
                hetHan > Instant.now(dongHo).plus(THOI_HAN).getEpochSecond()
            ) return false;
            byte[] giaTriThuc = Base64.getUrlDecoder().decode(token.substring(dot + 1));
            return MessageDigest.isEqual(kyToken(donHang, hetHan), giaTriThuc);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] kyToken(DonHang donHang, long hetHan) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(khoaBiMat, "HmacSHA256"));
            String duLieu = donHang.ma() + "\n" + donHang.thuDienTu() + "\n" + hetHan;
            return mac.doFinal(duLieu.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Không thể ký liên kết đơn guest", e);
        }
    }
}

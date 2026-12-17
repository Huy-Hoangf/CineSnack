package com.cinesnack.account.service;

import com.cinesnack.account.repository.KhoKhoiPhuc;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuKhoiPhuc {
    public record DonDaKhoiPhuc(DonHang donHang,String maYeuCau) {}

    private final KhoKhoiPhuc kho;
    private final KhoDonHang donHang;
    private final PasswordEncoder maHoa;
    private final Clock dongHo;
    private static final SecureRandom NGAU_NHIEN = new SecureRandom();

    public DichVuKhoiPhuc(
        KhoKhoiPhuc kho,
        KhoDonHang donHang,
        PasswordEncoder maHoa,
        Clock dongHo
    ) {
        this.kho = kho;
        this.donHang = donHang;
        this.maHoa = maHoa;
        this.dongHo = dongHo;
    }

    public static String bam(String noiDung) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(
                    noiDung.getBytes(StandardCharsets.UTF_8)
                )
            );
        } catch (java.security.NoSuchAlgorithmException loi) {
            throw new IllegalStateException(loi);
        }
    }

    public static String taoToken() {
        byte[] duLieu = new byte[32];
        NGAU_NHIEN.nextBytes(duLieu);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(duLieu);
    }

    @Transactional
    public void yeuCau(String loai, String thuDienTu, String maDon, String ip) {
        String chuan = thuDienTu.trim().toLowerCase(java.util.Locale.ROOT);
        kho.them(
            loai,
            chuan,
            bam(chuan),
            bam(ip),
            maDon == null ? null : maDon.trim().toUpperCase(java.util.Locale.ROOT),
            LocalDateTime.now(dongHo).withNano(0)
        );
    }

    private ResponseStatusException khongHopLe() {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Liên kết không hợp lệ, đã sử dụng hoặc đã hết hạn. Vui lòng yêu cầu liên kết mới."
        );
    }

    private KhoKhoiPhuc.YeuCau tim(String token, String loai, boolean khoa) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw khongHopLe();
        var yeuCau = kho.timToken(bam(token), khoa);
        if (
            yeuCau == null ||
            !loai.equals(yeuCau.loai()) ||
            yeuCau.daDung() != null ||
            yeuCau.hetHan() == null ||
            !yeuCau.hetHan().isAfter(LocalDateTime.now(dongHo))
        ) throw khongHopLe();
        return yeuCau;
    }

    @Transactional
    public void datLaiMatKhau(String token, String matKhau) {
        if (
            matKhau == null ||
            matKhau.length() < 8 ||
            matKhau.isBlank() ||
            matKhau.getBytes(StandardCharsets.UTF_8).length > 72
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8."
        );
        var yeuCau = tim(token, "MAT_KHAU", false);
        if (yeuCau.nguoiDung() == null) throw khongHopLe();
        kho.khoaNguoiDung(yeuCau.nguoiDung());
        yeuCau = tim(token, "MAT_KHAU", true);
        if (
            !kho.doiMatKhau(yeuCau.nguoiDung(), yeuCau.thuDienTu(), maHoa.encode(matKhau))
        ) throw khongHopLe();
        kho.danhDauDaDung(yeuCau, LocalDateTime.now(dongHo).withNano(0));
    }

    @Transactional
    public DonDaKhoiPhuc khoiPhucVaLayYeuCau(String token) {
        var don=khoiPhucDon(token);
        return new DonDaKhoiPhuc(don,kho.layMaYeuCauDon(don.maSo()));
    }

    @Transactional
    public DonHang khoiPhucDon(String token) {
        var yeuCau = tim(token, "DON_KHACH", false);
        if (yeuCau.donHang() == null) throw khongHopLe();
        // Không cập nhật thời hạn giữ ghế; chỉ cấp lại quyền đọc đơn đã xác minh.
        var don = donHang.timVaKhoa(kho.layMaDon(yeuCau.donHang()));
        yeuCau = tim(token, "DON_KHACH", true);
        if (
            don == null ||
            don.maNguoiDung() != null ||
            !java.util.Set.of("CHO_THANH_TOAN", "DA_THANH_TOAN", "HUY", "HET_HAN").contains(don.trangThai()) ||
            !laDonKhachOnline(don.maSo()) ||
            !yeuCau.thuDienTu().equalsIgnoreCase(don.thuDienTu())
        ) throw khongHopLe();
        kho.danhDauDaDung(yeuCau, LocalDateTime.now(dongHo).withNano(0));
        return don;
    }
    private boolean laDonKhachOnline(long maDon) {
        var nguon = donHang.layNguonTaoDon(maDon);
        return nguon != null && "ONLINE".equals(nguon.kenhBan());
    }
}

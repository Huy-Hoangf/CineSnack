package com.cinesnack.security;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;

class DichVuTokenDonKhachKiemThu {

    private final Clock dongHo = Clock.fixed(Instant.parse("2026-11-03T03:00:00Z"), ZoneOffset.UTC);
    private final DichVuTokenDonKhach tokens = new DichVuTokenDonKhach(
        "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        dongHo
    );

    @Test
    void khachDaTraTienDocDuocBangTokenHopLeNhungKhongBangDonKhacHayTokenHetHan() {
        DonHang daThanhToan = donHang("DH01", null, "DA_THANH_TOAN");
        String token = tokens.tao(daThanhToan);
        assertTrue(tokens.hopLe(daThanhToan, token));
        assertFalse(tokens.hopLe(donHang("DH02", null, "DA_THANH_TOAN"), token));
        DonHang otherEmail = new DonHang(
            1,
            null,
            "DH01",
            "other@example.com",
            BigDecimal.TEN,
            "DA_THANH_TOAN",
            LocalDateTime.now(dongHo),
            LocalDateTime.now(dongHo)
        );
        assertFalse(tokens.hopLe(otherEmail, token));
        assertFalse(tokens.hopLe(donHang("DH01", null, "CHO_THANH_TOAN"), token));
        assertFalse(tokens.hopLe(donHang("DH01", 9L, "DA_THANH_TOAN"), token));
        assertFalse(tokens.hopLe(daThanhToan, token + "x"));
        assertFalse(
            new DichVuTokenDonKhach(
                "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                Clock.offset(dongHo, Duration.ofDays(91))
            ).hopLe(daThanhToan, token)
        );
    }

    private DonHang donHang(String ma, Long maNguoiDung, String trangThai) {
        return new DonHang(
            1,
            maNguoiDung,
            ma,
            "guest@example.com",
            BigDecimal.TEN,
            trangThai,
            LocalDateTime.now(dongHo),
            LocalDateTime.now(dongHo)
        );
    }
}

package com.cinesnack.security;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.security.QuyenTruyCapDonKhach;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

class QuyenTruyCapDonKhachKiemThu {

    @Test
    void chiGiuMotTramDonKhachGanNhatTrongPhien() {
        var access = new QuyenTruyCapDonKhach();
        var session = new MockHttpSession();

        for (int i = 0; i < 101; i++) {
            access.ghiNhanDonDaTao(session, donHang("GUEST" + i));
        }

        var codes = access.layMaDon(session);
        assertEquals(100, codes.size());
        assertFalse(codes.contains("GUEST0"));
        assertTrue(codes.contains("GUEST100"));
    }

    private DonHang donHang(String ma) {
        var hienTai = LocalDateTime.parse("2026-10-20T10:00:00");
        return new DonHang(
            1,
            null,
            ma,
            "guest@example.com",
            BigDecimal.TEN,
            "CHO_THANH_TOAN",
            hienTai,
            hienTai
        );
    }
}

package com.cinesnack.discount;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class QuyTacUuDaiKiemThu {

    @Test
    void kiemTraHieuLucNguongToiThieuVaMotDongPhaiTra() {
        var batDau = LocalDateTime.of(2026, 1, 1, 0, 0);
        var ketThuc = batDau.plusDays(1);
        var fixed = new KhoUuDai.MucUuDai(
            "TEST",
            "SO_TIEN",
            BigDecimal.TEN,
            BigDecimal.TEN,
            null,
            batDau,
            ketThuc,
            1,
            true,
            0
        );
        var subtotal = new BigDecimal("11");
        assertEquals(BigDecimal.TEN, fixed.tinhSoTienGiam(subtotal, batDau));
        assertThrows(ResponseStatusException.class, () ->
            fixed.tinhSoTienGiam(subtotal, batDau.minusSeconds(1))
        );
        assertThrows(ResponseStatusException.class, () -> fixed.tinhSoTienGiam(subtotal, ketThuc));
        assertThrows(ResponseStatusException.class, () ->
            fixed.tinhSoTienGiam(BigDecimal.ONE, batDau)
        );
        assertThrows(ResponseStatusException.class, () ->
            fixed.tinhSoTienGiam(BigDecimal.TEN, batDau)
        );
    }
}

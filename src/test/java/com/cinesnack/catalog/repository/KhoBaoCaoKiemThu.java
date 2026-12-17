package com.cinesnack.catalog.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class KhoBaoCaoKiemThu {

    @Test
    void boSungNgayThieuVaGiuTuongThichBaoCaoNgay() {
        JdbcTemplate truyVan = mock(JdbcTemplate.class);
        LocalDate day = LocalDate.of(2026, 11, 19);
        var daThanhToan = new KhoBaoCao.BaoCaoNgay(
            day,
            1,
            2,
            3,
            new BigDecimal("160000"),
            new BigDecimal("90000"),
            new BigDecimal("50000"),
            new BigDecimal("200000")
        );
        when(truyVan.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(
            List.of(daThanhToan)
        );
        var khoDuLieu = new KhoBaoCao(truyVan);
        var khoangNgay = khoDuLieu.khoangNgay(day.minusDays(1), day.plusDays(1));
        assertEquals(3, khoangNgay.size());
        assertEquals(day.minusDays(1), khoangNgay.get(0).ngay());
        assertEquals(BigDecimal.ZERO, khoangNgay.get(0).tongTienDaThu());
        assertEquals(BigDecimal.ZERO, khoangNgay.get(0).tongTienGiam());
        assertEquals(daThanhToan, khoangNgay.get(1));
        assertEquals(0, khoangNgay.get(2).soDonHang());
        assertEquals(daThanhToan, khoDuLieu.baoCaoNgay(day));
    }
}

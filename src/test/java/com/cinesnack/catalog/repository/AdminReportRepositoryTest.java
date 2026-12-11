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

class AdminReportRepositoryTest {
    @Test
    void boSungNgayThieuVaGiuTuongThichBaoCaoNgay() {
        JdbcTemplate truyVan = mock(JdbcTemplate.class);
        LocalDate day = LocalDate.of(2026, 11, 19);
        var paid = new AdminReportRepository.Daily(day, 1, 2, 3,
            new BigDecimal("160000"), new BigDecimal("90000"), new BigDecimal("50000"), new BigDecimal("200000"));
        when(truyVan.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(List.of(paid));
        var khoDuLieu = new AdminReportRepository(truyVan);
        var khoangNgay = khoDuLieu.khoangNgay(day.minusDays(1), day.plusDays(1));
        assertEquals(3, khoangNgay.size());
        assertEquals(day.minusDays(1), khoangNgay.get(0).date());
        assertEquals(BigDecimal.ZERO, khoangNgay.get(0).totalRevenue());
        assertEquals(BigDecimal.ZERO, khoangNgay.get(0).discountTotal());
        assertEquals(paid, khoangNgay.get(1));
        assertEquals(0, khoangNgay.get(2).orders());
        assertEquals(paid, khoDuLieu.baoCaoNgay(day));
    }
}

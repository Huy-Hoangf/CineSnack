package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class ThuTuKhoaDanhMucDatVeKiemThu {

    @Test
    void khoaPhimTruocSuatChieuKhiDatGhe() {
        JdbcTemplate truyVan = mock(JdbcTemplate.class);
        doReturn(
            List.of(9L),
            List.of(9L),
            List.of(2L),
            List.of(2L),
            List.of(
                new KhoDanhMucDatVe.SuatChieu(
                    4,
                    2,
                    new BigDecimal("75000"),
                    LocalDateTime.parse("2026-10-21T10:00:00"),
                    "SAP_CHIEU"
                )
            )
        )
            .when(truyVan)
            .query(
                anyString(),
                org.mockito.ArgumentMatchers.<RowMapper<Object>>any(),
                any(Object[].class)
            );

        assertNotNull(new KhoDanhMucDatVe(truyVan).timVaKhoaSuatChieu(4));

        ArgumentCaptor<String> cauLenh = ArgumentCaptor.forClass(String.class);
        verify(truyVan, times(5)).query(
            cauLenh.capture(),
            org.mockito.ArgumentMatchers.<RowMapper<Object>>any(),
            any(Object[].class)
        );
        assertTrue(cauLenh.getAllValues().get(0).contains("SELECT phim_id FROM SUAT_CHIEU"));
        assertTrue(cauLenh.getAllValues().get(1).contains("FROM PHIM "));
        assertTrue(cauLenh.getAllValues().get(1).strip().endsWith("FOR SHARE"));
        assertTrue(cauLenh.getAllValues().get(4).contains("FROM SUAT_CHIEU "));
        assertTrue(cauLenh.getAllValues().get(4).strip().endsWith("FOR UPDATE"));
        assertTrue(cauLenh.getAllValues().get(3).contains("FROM PHONG_CHIEU "));
        assertTrue(cauLenh.getAllValues().get(3).strip().endsWith("FOR SHARE"));
    }
}

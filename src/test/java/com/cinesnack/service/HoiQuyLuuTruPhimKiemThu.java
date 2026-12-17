package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.repository.KhoQuanLyPhim;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import com.cinesnack.catalog.service.DichVuChinhSachRap;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;

class HoiQuyLuuTruPhimKiemThu {

    @Test
    void khongLuuTruPhimConVeDaThanhToanChuaPhucVu() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource("jdbc:h2:mem:movieArchive;DB_CLOSE_DELAY=-1", "sa", "")
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT, phim_id BIGINT, bat_dau TIMESTAMP, ket_thuc TIMESTAMP, trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE VE(ve_id BIGINT, suat_chieu_id BIGINT, trang_thai VARCHAR(20))"
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(10,1,'2026-10-15 10:00:00','2026-10-15 12:00:00','SAP_CHIEU')"
        );
        truyVan.update("INSERT INTO VE VALUES(20,10,'DA_THANH_TOAN')");
        var khoPhim = spy(new KhoQuanLyPhim(truyVan));
        doReturn(
            new DanhMuc.Phim(
                1,
                "Phim",
                "Hành động",
                null,
                null,
                120,
                "T13",
                null,
                "DANG_CHIEU",
                null,
                null,
                "2D"
            )
        )
            .when(khoPhim)
            .khoaPhim(1);
        // Avoid touching PHIM: a regression would otherwise attempt the archive write.
        doNothing().when(khoPhim).luuTruPhim(1);
        var nguoiDung = mock(DichVuNguoiDung.class);
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        var dichVu = new DichVuQuanLyDanhMuc(
            khoPhim,
            mock(KhoQuanLySuatChieu.class),
            nguoiDung,
            Clock.fixed(Instant.parse("2026-10-14T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh")),
            mock(DichVuChinhSachRap.class)
        );

        var loi = assertThrows(ResponseStatusException.class, () -> dichVu.xoaPhim(1, "admin"));
        assertEquals(409, loi.getStatusCode().value());
        assertTrue(loi.getReason().contains("1 suất"));
        assertTrue(loi.getReason().contains("1 vé"));
        verify(khoPhim, never()).luuTruPhim(1);
        truyVan.update("UPDATE SUAT_CHIEU SET ket_thuc='2026-10-13 12:00:00'");
        assertDoesNotThrow(() -> dichVu.xoaPhim(1, "admin"));
        verify(khoPhim).luuTruPhim(1);
    }
}

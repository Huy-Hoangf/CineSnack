package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.catalog.repository.AdminMovieRepository;
import com.cinesnack.catalog.repository.AdminShowtimeRepository;
import com.cinesnack.catalog.service.AdminCatalogService;
import com.cinesnack.catalog.service.TheaterPolicyService;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;

class MovieArchiveRegressionTest {
    @Test
    void khongLuuTruPhimConVeDaThanhToanChuaPhucVu() {
        var jdbc = new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:movieArchive;DB_CLOSE_DELAY=-1", "sa", ""));
        jdbc.execute("CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT, phim_id BIGINT, bat_dau TIMESTAMP, ket_thuc TIMESTAMP, trang_thai VARCHAR(20))");
        jdbc.execute("CREATE TABLE VE(ve_id BIGINT, suat_chieu_id BIGINT, trang_thai VARCHAR(20))");
        jdbc.update("INSERT INTO SUAT_CHIEU VALUES(10,1,'2026-10-15 10:00:00','2026-10-15 12:00:00','SAP_CHIEU')");
        jdbc.update("INSERT INTO VE VALUES(20,10,'DA_THANH_TOAN')");
        var khoPhim = spy(new AdminMovieRepository(jdbc));
        doReturn(new Catalog.Movie(1,"Phim","Hành động",null,null,120,"T13",null,"DANG_CHIEU",null,null,"2D"))
            .when(khoPhim).khoaPhim(1);
        // Avoid touching PHIM: a regression would otherwise attempt the archive write.
        doNothing().when(khoPhim).luuTruPhim(1);
        var nguoiDung = mock(UserService.class);
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(new User(1,"admin","hash","QUAN_TRI","HOAT_DONG"));
        var dichVu = new AdminCatalogService(khoPhim, mock(AdminShowtimeRepository.class), nguoiDung,
            Clock.fixed(Instant.parse("2026-10-14T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh")), mock(TheaterPolicyService.class));

        var loi = assertThrows(ResponseStatusException.class, () -> dichVu.xoaPhim(1,"admin"));
        assertEquals(409, loi.getStatusCode().value());
        assertTrue(loi.getReason().contains("1 suất"));
        assertTrue(loi.getReason().contains("1 vé"));
        verify(khoPhim, never()).luuTruPhim(1);
        jdbc.update("UPDATE SUAT_CHIEU SET ket_thuc='2026-10-13 12:00:00'");
        assertDoesNotThrow(() -> dichVu.xoaPhim(1,"admin"));
        verify(khoPhim).luuTruPhim(1);
    }
}

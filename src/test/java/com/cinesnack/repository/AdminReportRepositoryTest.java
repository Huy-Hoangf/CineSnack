package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.controller.AdminReportController;
import com.cinesnack.catalog.repository.AdminReportRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class AdminReportRepositoryTest {

    @Test
    void demDonDaThanhToanMotLanVaDungGiaMatHangDaBan() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" +
                    UUID.randomUUID() +
                    ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE DON_HANG(don_hang_id BIGINT,trang_thai VARCHAR(20),tong_tien DECIMAL(12,2),tien_giam DECIMAL(12,2))"
        );
        truyVan.execute(
            "CREATE TABLE THANH_TOAN(don_hang_id BIGINT,trang_thai VARCHAR(20),thanh_toan_luc TIMESTAMP)"
        );
        truyVan.execute(
            "CREATE TABLE VE(don_hang_id BIGINT,trang_thai VARCHAR(20),don_gia DECIMAL(12,2),suat_chieu_id BIGINT)"
        );
        truyVan.execute(
            "CREATE TABLE CHI_TIET_HOA_DON_BONG_NUOC(don_hang_id BIGINT,trang_thai_phuc_vu VARCHAR(20),so_luong INT,don_gia DECIMAL(12,2))"
        );
        truyVan.update(
            "INSERT INTO DON_HANG VALUES(1,'DA_THANH_TOAN',120000,20000),(2,'CHO_THANH_TOAN',90000,0)"
        );
        truyVan.update(
            "INSERT INTO THANH_TOAN VALUES(1,'THANH_CONG','2026-11-04 10:00:00'),(1,'THANH_CONG','2026-11-05 10:01:00'),(2,'THAT_BAI','2026-11-04 10:00:00')"
        );
        truyVan.execute("CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT,bat_dau TIMESTAMP,trang_thai VARCHAR(20))");
        truyVan.update("INSERT INTO SUAT_CHIEU VALUES(10,'2026-11-08 20:00:00','SAP_CHIEU')");
        truyVan.update("INSERT INTO VE VALUES(1,'DA_SOAT',80000,10),(2,'CHO_THANH_TOAN',90000,10)");
        truyVan.update(
            "INSERT INTO CHI_TIET_HOA_DON_BONG_NUOC VALUES(1,'DA_NHAN',2,30000)"
        );
        truyVan.execute("CREATE TABLE YEU_CAU_HOAN_TIEN(don_hang_id BIGINT,trang_thai VARCHAR(20),so_tien_da_hoan DECIMAL(18,2),xu_ly_luc TIMESTAMP)");
        var report = new AdminReportRepository(truyVan).baoCaoNgay(
            LocalDate.of(2026, 11, 4)
        );
        var dichVuNguoiDung = mock(UserService.class);
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new User(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        var vietnamTime = Clock.fixed(Instant.parse("2026-11-03T17:01:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        var byShow = new AdminReportController(new AdminReportRepository(truyVan), dichVuNguoiDung, vietnamTime)
            .baoCaoSapToi(() -> "admin");
        assertEquals(7, byShow.size());
        assertEquals(LocalDate.of(2026, 11, 5), byShow.get(0).date());
        assertEquals(LocalDate.of(2026, 11, 11), byShow.get(6).date());
        assertEquals(1, byShow.get(3).orders());
        assertEquals(0, byShow.get(3).totalRevenue().compareTo(new BigDecimal("120000")));
        assertEquals(0, byShow.get(0).orders());
        assertEquals(1, report.orders());
        assertEquals(1, report.tickets());
        assertEquals(2, report.snacks());
        assertEquals(0, report.ticketRevenue().compareTo(new BigDecimal("80000")));
        assertEquals(0, report.snackRevenue().compareTo(new BigDecimal("60000")));
        assertEquals(0, report.discountTotal().compareTo(new BigDecimal("20000")));
        assertEquals(
            0,
            report.totalRevenue().compareTo(new BigDecimal("120000"))
        );
        assertEquals(
            0,
            new AdminReportRepository(truyVan)
                .baoCaoNgay(LocalDate.of(2026, 11, 5))
                .orders()
        );
        // Canceling service does not refund money: keep the original paid snapshots.
        truyVan.update("UPDATE VE SET trang_thai='HUY' WHERE don_hang_id=1");
        truyVan.update("UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET trang_thai_phuc_vu='HUY' WHERE don_hang_id=1");
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='HUY' WHERE suat_chieu_id=10");
        assertEquals(report, new AdminReportRepository(truyVan).baoCaoNgay(LocalDate.of(2026,11,4)));
        var huyTheoSuat = new AdminReportRepository(truyVan).khoangNgay(LocalDate.of(2026,11,8),LocalDate.of(2026,11,8),true).get(0);
        assertEquals(1, huyTheoSuat.orders());
        assertEquals(0, huyTheoSuat.totalRevenue().compareTo(new BigDecimal("120000")));
    }
}

package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.controller.DieuKhienBaoCao;
import com.cinesnack.catalog.repository.KhoBaoCao;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class KhoBaoCaoKiemThu {

    @Test
    void demDonDaThanhToanMotLanVaDungGiaMatHangDaBan() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE DON_HANG(don_hang_id BIGINT,trang_thai VARCHAR(20),tong_tien DECIMAL(12,2),tien_giam DECIMAL(12,2))"
        );
        truyVan.execute(
            "CREATE TABLE THANH_TOAN(don_hang_id BIGINT,trang_thai VARCHAR(20),thanh_toan_luc TIMESTAMP,so_tien DECIMAL(12,2))"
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
            "INSERT INTO THANH_TOAN VALUES(1,'THANH_CONG','2026-11-04 10:00:00',120000),(1,'THAT_BAI','2026-11-05 10:01:00',120000),(2,'THAT_BAI','2026-11-04 10:00:00',90000)"
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT,bat_dau TIMESTAMP,trang_thai VARCHAR(20))"
        );
        truyVan.update("INSERT INTO SUAT_CHIEU VALUES(10,'2026-11-08 20:00:00','SAP_CHIEU')");
        truyVan.update("INSERT INTO VE VALUES(1,'DA_SOAT',40000,10),(1,'DA_THANH_TOAN',40000,10),(2,'CHO_THANH_TOAN',90000,10)");
        truyVan.update("INSERT INTO CHI_TIET_HOA_DON_BONG_NUOC VALUES(1,'DA_NHAN',1,30000),(1,'CHO_NHAN',1,30000)");
        truyVan.execute(
            "CREATE TABLE YEU_CAU_HOAN_TIEN(don_hang_id BIGINT,trang_thai VARCHAR(20),so_tien_da_hoan DECIMAL(18,2),xu_ly_luc TIMESTAMP)"
        );
        var report = new KhoBaoCao(truyVan).baoCaoNgay(LocalDate.of(2026, 11, 4));
        var dichVuNguoiDung = mock(DichVuNguoiDung.class);
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        var vietnamTime = Clock.fixed(
            Instant.parse("2026-11-03T17:01:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh")
        );
        var byShow = new DieuKhienBaoCao(
            new KhoBaoCao(truyVan),
            dichVuNguoiDung,
            vietnamTime
        ).baoCaoSapToi(() -> "admin");
        assertEquals(7, byShow.size());
        assertEquals(LocalDate.of(2026, 11, 5), byShow.get(0).ngay());
        assertEquals(LocalDate.of(2026, 11, 11), byShow.get(6).ngay());
        assertEquals(1, byShow.get(3).soDonHang());
        assertEquals(0, byShow.get(3).tongTienDaThu().compareTo(new BigDecimal("120000")));
        assertEquals(0, byShow.get(0).soDonHang());
        assertEquals(1, report.soDonHang());
        assertEquals(2, report.soVe());
        assertEquals(2, report.soLuongBapNuoc());
        assertEquals(0, report.doanhThuVeGoc().compareTo(new BigDecimal("80000")));
        assertEquals(0, report.doanhThuBapNuocGoc().compareTo(new BigDecimal("60000")));
        assertEquals(0, report.tongTienGiam().compareTo(new BigDecimal("20000")));
        assertEquals(0, report.tongTienDaThu().compareTo(new BigDecimal("120000")));
        assertEquals(0, new KhoBaoCao(truyVan).baoCaoNgay(LocalDate.of(2026, 11, 5)).soDonHang());
        // Tiền thực thu phải lấy từ giao dịch thành công, kể cả snapshot đơn cũ sai lệch.
        truyVan.update("UPDATE DON_HANG SET tong_tien=999999 WHERE don_hang_id=1");
        assertEquals(0,new BigDecimal("120000").compareTo(new KhoBaoCao(truyVan).baoCaoNgay(LocalDate.of(2026,11,4)).tongTienDaThu()));
        // Hủy dịch vụ chưa phải hoàn tiền: giữ nguyên snapshot và giao dịch gốc.
        truyVan.update("UPDATE VE SET trang_thai='HUY' WHERE don_hang_id=1");
        truyVan.update(
            "UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET trang_thai_phuc_vu='HUY' WHERE don_hang_id=1"
        );
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='HUY' WHERE suat_chieu_id=10");
        assertEquals(report, new KhoBaoCao(truyVan).baoCaoNgay(LocalDate.of(2026, 11, 4)));
        var huyTheoSuat = new KhoBaoCao(truyVan)
            .khoangNgay(LocalDate.of(2026, 11, 8), LocalDate.of(2026, 11, 8), true)
            .get(0);
        assertEquals(1, huyTheoSuat.soDonHang());
        assertEquals(0, huyTheoSuat.tongTienDaThu().compareTo(new BigDecimal("120000")));
    }
}

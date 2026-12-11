package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.repository.TicketCheckInRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class TicketCheckInRepositoryTest {

    JdbcTemplate truyVan;
    TicketCheckInRepository khoDuLieu;
    final LocalDateTime start = LocalDateTime.of(2026, 11, 3, 19, 0);

    @BeforeEach
    void chuanBi() {
        truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE DON_HANG(don_hang_id BIGINT PRIMARY KEY,trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE HOA_DON_VE(hoa_don_ve_id BIGINT PRIMARY KEY,don_hang_id BIGINT,trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT PRIMARY KEY,bat_dau TIMESTAMP,ket_thuc TIMESTAMP,trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE VE(ve_id BIGINT PRIMARY KEY,ma_ve VARCHAR(30),hoa_don_ve_id BIGINT,don_hang_id BIGINT,suat_chieu_id BIGINT,trang_thai VARCHAR(20),soat_ve_luc TIMESTAMP,nhan_vien_soat_id BIGINT,in_ve_luc TIMESTAMP,nhan_vien_in_id BIGINT)"
        );
        truyVan.update("INSERT INTO DON_HANG VALUES(1,'DA_THANH_TOAN')");
        truyVan.update("INSERT INTO HOA_DON_VE VALUES(1,1,'DA_THANH_TOAN')");
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(1,?,?,'SAP_CHIEU')",
            start,
            start.plusHours(2)
        );
        truyVan.update(
            "INSERT INTO VE VALUES(1,'VEabc123',1,1,1,'DA_THANH_TOAN',NULL,NULL,NULL,NULL)"
        );
        khoDuLieu = new TicketCheckInRepository(truyVan);
    }

    @Test
    void mocMuonDuocTinhVaGioKetThucBiLoai() {
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start.plusMinutes(15).plusSeconds(1), 15));
        assertEquals(1, khoDuLieu.kiemVe("VEabc123", 7, start.plusMinutes(15), 15));
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 8, start.plusMinutes(15), 15));
    }
    @Test
    void gioiHanKhongChoPhepDungGioBatDauNhungKhongSauDo() {
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start.plusSeconds(1), 0));
        assertEquals(1, khoDuLieu.kiemVe("VEabc123", 7, start, 0));
    }
    @Test
    void gioiHanDaCauHinhVanKhongChoVaoDungGioKetThuc() {
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start.plusHours(2), 600));
        assertEquals(1, khoDuLieu.kiemVe("VEabc123", 7, start.plusHours(2).minusSeconds(1), null));
    }
    @Test
    void chapNhanDungMocMoCuaMotLanVaGhiNhanNhanVien() {
        assertEquals(1, khoDuLieu.kiemVe("VEABC123", 7, start.minusMinutes(30), null));
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 8, start, null));
        assertEquals(
            "DA_SOAT",
            truyVan.queryForObject("SELECT trang_thai FROM VE", String.class)
        );
        assertEquals(
            7L,
            truyVan.queryForObject("SELECT nhan_vien_soat_id FROM VE", Long.class)
        );
        assertEquals(
            start.minusMinutes(30),
            truyVan
                .queryForObject(
                    "SELECT soat_ve_luc FROM VE",
                    java.sql.Timestamp.class
                )
                .toLocalDateTime()
        );
    }

    @Test
    void tuChoiQuaSomVaDungGioKetThuc() {
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start.minusMinutes(31), null));
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start.plusHours(2), null));
    }

    @Test
    void tuChoiDonChuaTraHoacSuatDaHuy() {
        truyVan.update("UPDATE DON_HANG SET trang_thai='CHO_THANH_TOAN'");
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start, null));
        truyVan.update("UPDATE DON_HANG SET trang_thai='DA_THANH_TOAN'");
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='HUY'");
        assertEquals(0, khoDuLieu.kiemVe("VEabc123", 7, start, null));
    }

    @Test
    void haiMayQuetDongThoiKhongCungChapNhanMotVe() throws Exception {
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var gate = new java.util.concurrent.CountDownLatch(1);
        try {
            var a = pool.submit(() -> {
                gate.await();
                return khoDuLieu.kiemVe("VEabc123", 7, start, null);
            });
            var b = pool.submit(() -> {
                gate.await();
                return khoDuLieu.kiemVe("VEabc123", 8, start, null);
            });
            gate.countDown();
            assertEquals(
                1,
                a.get(5, java.util.concurrent.TimeUnit.SECONDS) +
                    b.get(5, java.util.concurrent.TimeUnit.SECONDS)
            );
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void nhanVienChiDuocNhanQuyenInMotLan() {
        assertEquals(1, khoDuLieu.danhDauDaIn("VEabc123", 7, start.minusDays(5)));
        assertEquals(0, khoDuLieu.danhDauDaIn("VEabc123", 8, start.minusDays(4)));
        assertEquals(
            start.minusDays(5),
            truyVan
                .queryForObject(
                    "SELECT in_ve_luc FROM VE",
                    java.sql.Timestamp.class
                )
                .toLocalDateTime()
        );
        assertEquals(
            7L,
            truyVan.queryForObject("SELECT nhan_vien_in_id FROM VE", Long.class)
        );
    }

    @Test
    void veChuaThanhToanKhongDuocIn() {
        truyVan.update("UPDATE HOA_DON_VE SET trang_thai='CHO_THANH_TOAN'");
        assertEquals(0, khoDuLieu.danhDauDaIn("VEabc123", 7, start));
    }

    @Test
    void veDaQuetKhongDuocIn() {
        assertEquals(1, khoDuLieu.kiemVe("VEabc123", 7, start, null));
        assertEquals(0, khoDuLieu.danhDauDaIn("VEabc123", 7, start.plusHours(3)));
    }
}

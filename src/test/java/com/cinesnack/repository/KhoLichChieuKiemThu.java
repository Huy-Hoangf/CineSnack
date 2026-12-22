package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class KhoLichChieuKiemThu {

    @Test
    void khoangTrungLoaiSuatHuyVaChapNhanDungMuoiLamPhut() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:cleaning;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT,phong_id BIGINT,bat_dau TIMESTAMP,ket_thuc TIMESTAMP,trang_thai VARCHAR(20))"
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(1,1,'2026-11-09 08:00:00','2026-11-09 09:45:00','DA_CHIEU')"
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(2,1,'2026-11-09 10:00:00','2026-11-09 12:00:00','HUY')"
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(3,1,'2026-11-09 12:15:00','2026-11-09 14:00:00','SAP_CHIEU')"
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(4,2,'2026-11-09 10:00:00','2026-11-09 12:00:00','SAP_CHIEU')"
        );
        var khoDuLieu = new KhoQuanLySuatChieu(truyVan);
        var batDau = LocalDateTime.parse("2026-11-09T09:45:00");
        var ketThuc = LocalDateTime.parse("2026-11-09T12:15:00");

        assertFalse(khoDuLieu.trungLichChieu(1, batDau, ketThuc, 0));
        assertTrue(khoDuLieu.trungLichChieu(1, batDau.minusSeconds(1), ketThuc, 0));
        assertTrue(khoDuLieu.trungLichChieu(1, batDau, ketThuc.plusSeconds(1), 0));
        assertFalse(khoDuLieu.trungLichChieu(1, batDau, ketThuc.plusSeconds(1), 3));
    }

    @Test
    void giaoNgayGomSuatQuaDemLocVaKhongCatTaiMotTram() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:timeline;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE PHIM(phim_id BIGINT,ten_phim VARCHAR(200),dinh_dang VARCHAR(2))"
        );
        truyVan.execute("CREATE TABLE PHONG_CHIEU(phong_id BIGINT,ten_phong VARCHAR(50))");
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT,phim_id BIGINT,phong_id BIGINT,bat_dau TIMESTAMP,ket_thuc TIMESTAMP,gia_co_ban DECIMAL(12,2),phu_thu_vip DECIMAL(12,2),gia_couple DECIMAL(12,2),trang_thai VARCHAR(20),che_do_gia VARCHAR(10))"
        );
        truyVan.execute("CREATE TABLE DON_HANG(don_hang_id BIGINT,trang_thai VARCHAR(20))");
        truyVan.execute("CREATE TABLE VE(ve_id BIGINT,don_hang_id BIGINT,suat_chieu_id BIGINT,trang_thai VARCHAR(20))");
        truyVan.update("INSERT INTO DON_HANG VALUES(1,'DA_THANH_TOAN')");
        truyVan.update("INSERT INTO VE VALUES(1,1,1,'DA_THANH_TOAN'),(2,1,1,'CHO_THANH_TOAN')");
        truyVan.update("INSERT INTO PHIM VALUES(1,'Phim','2D')");
        truyVan.update("INSERT INTO PHONG_CHIEU VALUES(1,'Room 1'),(2,'Room 2')");
        var day = LocalDateTime.parse("2026-11-09T00:00:00");
        for (int i = 1; i <= 105; i++) truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(?,1,1,?,?,80000,0,NULL,'SAP_CHIEU','MANUAL')",
            i,
            day.plusMinutes(i),
            day.plusMinutes(i + 90)
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(106,1,2,?,?,80000,0,NULL,'HUY','MANUAL')",
            day.minusHours(1),
            day.plusHours(1)
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(107,1,2,?,?,80000,0,NULL,'SAP_CHIEU','MANUAL')",
            day.plusHours(23),
            day.plusHours(25)
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(108,1,2,?,?,80000,0,NULL,'SAP_CHIEU','MANUAL')",
            day.minusHours(2),
            day
        );
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(109,1,2,?,?,80000,0,NULL,'SAP_CHIEU','MANUAL')",
            day.plusDays(1),
            day.plusDays(1).plusHours(2)
        );
        var khoDuLieu = new KhoQuanLySuatChieu(truyVan);
        var all = khoDuLieu.lichChieu(day, day.plusDays(1), null, "");
        assertEquals(107, all.size());
        assertEquals(1L,all.get(0).soVeDaBan());
        assertEquals(106, all.get(105).maSo());
        assertEquals("+07:00", all.get(105).batDau().getOffset().toString());
        assertEquals(2, khoDuLieu.lichChieu(day, day.plusDays(1), 2L, "").size());
        assertEquals(106, khoDuLieu.lichChieu(day, day.plusDays(1), 2L, "HUY").get(0).maSo());
        assertTrue(khoDuLieu.lichChieu(day.plusDays(3), day.plusDays(4), null, "").isEmpty());
    }
}

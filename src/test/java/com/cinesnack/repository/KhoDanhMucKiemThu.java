package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.catalog.repository.KhoDanhMuc;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class KhoDanhMucKiemThu {

    @Test
    void chiTraSuatMoBanVaGheTheoTrangThaiVe() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:catalog;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute("DROP ALL OBJECTS");
        truyVan.execute(
            "CREATE TABLE PHIM(phim_id BIGINT,ten_phim VARCHAR(200),the_loai VARCHAR(100),mo_ta VARCHAR(2000),dien_vien VARCHAR(500),thoi_luong_phut INT,phan_loai_do_tuoi VARCHAR(10),poster_url VARCHAR(500),trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE PHONG_CHIEU(phong_id BIGINT,ten_phong VARCHAR(50),trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT,phim_id BIGINT,phong_id BIGINT,bat_dau TIMESTAMP,ket_thuc TIMESTAMP,gia_co_ban DECIMAL(12,2),phu_thu_vip DECIMAL(12,2),gia_couple DECIMAL(12,2),trang_thai VARCHAR(20),che_do_gia VARCHAR(10))"
        );
        truyVan.execute(
            "CREATE TABLE GHE(ghe_id BIGINT,phong_id BIGINT,ma_ghe VARCHAR(10),loai_ghe VARCHAR(20),trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE VE(suat_chieu_id BIGINT,ghe_id BIGINT,trang_thai VARCHAR(20))"
        );
        truyVan.update(
            "INSERT INTO PHIM VALUES(1,'Phim','Han dong','Noi dung','Dien vien',90,'T13',NULL,'DANG_CHIEU')"
        );
        truyVan.execute("ALTER TABLE PHIM ADD dao_dien VARCHAR(200)");
        truyVan.execute("ALTER TABLE PHIM ADD trailer_url VARCHAR(500)");
        truyVan.execute("ALTER TABLE PHIM ADD dinh_dang VARCHAR(2)");
        truyVan.update("INSERT INTO PHONG_CHIEU VALUES(1,'Phong 1','HOAT_DONG')");
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(1,1,1,TIMESTAMP '2026-10-14 13:00:00',TIMESTAMP '2026-10-14 14:30:00',80000,20000,NULL,'SAP_CHIEU','MANUAL')"
        );
        truyVan.update(
            "INSERT INTO GHE VALUES(11,1,'A1','THUONG','HOAT_DONG'),(12,1,'A2','VIP','HOAT_DONG')"
        );
        truyVan.update("INSERT INTO VE VALUES(1,11,'DA_THANH_TOAN')");
        var kho = new KhoDanhMuc(truyVan);
        var luc = LocalDateTime.of(2026, 10, 14, 12, 0);
        assertEquals(1, kho.layPhim("", "DANG_CHIEU", 0, 20).size());
        assertEquals("Noi dung", kho.layPhim("", "DANG_CHIEU", 0, 20).get(0).moTa());
        assertEquals("Dien vien", kho.timPhim(1).dienVien());
        assertNull(kho.timPhim(1).daoDien());
        var quanTri = new com.cinesnack.catalog.repository.KhoQuanLyPhim(truyVan);
        quanTri.capNhatPhim(
            1,
            new com.cinesnack.catalog.dto.DanhMucQuanTri.YeuCauPhim(
                "Phim",
                "Han dong",
                "Noi dung",
                "Dien vien",
                90,
                "T13",
                null,
                "DANG_CHIEU",
                "<Đạo diễn>",
                "https://example.com/trailer"
            )
        );
        assertEquals("<Đạo diễn>", quanTri.timPhim(1).daoDien());
        assertEquals("https://example.com/trailer", kho.timPhim(1).duongDanTrailer());
        assertEquals("<Đạo diễn>", kho.layPhim("", "", 0, 20).get(0).daoDien());
        assertEquals(0, kho.layPhim("khongcophim", "", 0, 20).size());
        assertEquals(1, kho.laySuat(1L, luc).size());
        assertEquals("+07:00", kho.laySuat(1L, luc).get(0).batDau().getOffset().toString());
        var ghe = kho.layGhe(1, luc);
        assertFalse(ghe.get(0).conTrong());
        assertTrue(ghe.get(1).conTrong());
        truyVan.update(
            "INSERT INTO GHE VALUES(13,1,'A3','COUPLE','HOAT_DONG'),(14,1,'A4','COUPLE','HOAT_DONG')"
        );
        truyVan.update("INSERT INTO VE VALUES(1,13,'CHO_THANH_TOAN')");
        var couple = kho.layGhe(1, luc).get(3);
        assertEquals(13L, couple.maGheCap());
        assertFalse(couple.conTrong());
        assertEquals(0, couple.gia().compareTo(ghe.get(1).gia()));
        truyVan.update("UPDATE SUAT_CHIEU SET gia_couple=150001");
        var cap = kho.layGhe(1, luc);
        assertEquals(150001, cap.get(2).gia().add(cap.get(3).gia()).intValueExact());
        assertEquals(100000, cap.get(1).gia().intValueExact());
        truyVan.update("INSERT INTO GHE VALUES(15,1,'B2','COUPLE','HOAT_DONG'),(16,1,'B3','COUPLE','HOAT_DONG'),(17,1,'B4','COUPLE','HOAT_DONG'),(18,1,'B5','COUPLE','HOAT_DONG')");
        var hangCuoi = kho.layGhe(1, luc).stream().filter(g -> g.ma().startsWith("B")).toList();
        assertEquals(16L, hangCuoi.get(0).maGheCap());
        assertEquals(15L, hangCuoi.get(1).maGheCap());
        assertEquals(18L, hangCuoi.get(2).maGheCap());
        assertTrue(hangCuoi.stream().allMatch(g -> g.conTrong()));
        assertEquals(150001, hangCuoi.get(0).gia().add(hangCuoi.get(1).gia()).intValueExact());
        assertEquals(
            0,
            ghe
                .get(1)
                .gia()
                .compareTo(ghe.get(0).gia().add(new java.math.BigDecimal("20000")))
        );
        assertEquals(0, kho.laySuat(1L, luc.plusHours(1)).size());
        truyVan.update("UPDATE VE SET trang_thai='HUY'");
        assertTrue(kho.layGhe(1, luc).get(0).conTrong());
        truyVan.update("UPDATE SUAT_CHIEU SET bat_dau=?", luc.plusDays(7));
        assertEquals(1, kho.laySuat(1L, luc).size());
        assertTrue(kho.layGhe(1, luc).get(0).conTrong());
        truyVan.update("UPDATE SUAT_CHIEU SET bat_dau=?", luc.plusDays(7).plusSeconds(1));
        assertTrue(kho.laySuat(1L, luc).isEmpty());
        assertFalse(kho.layGhe(1, luc).get(0).conTrong());
        truyVan.update("UPDATE SUAT_CHIEU SET bat_dau=?", luc.plusHours(1));
        truyVan.update("UPDATE PHIM SET trang_thai='NGUNG_CHIEU'");
        assertEquals(0, kho.laySuat(1L, luc).size());
        assertFalse(
            kho
                .layGhe(1, luc)
                .stream()
                .anyMatch(v -> v.conTrong())
        );
    }
}

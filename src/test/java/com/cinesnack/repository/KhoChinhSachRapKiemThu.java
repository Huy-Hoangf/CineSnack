package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.catalog.dto.ChinhSachRap;
import com.cinesnack.catalog.repository.KhoChinhSachRap;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class KhoChinhSachRapKiemThu {

    @Test
    void luuDocBangGiaVaChinhSachCoTheRongKhongDoiGiaSuatDaLuu() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE PHONG_CHIEU(phong_id BIGINT PRIMARY KEY, trang_thai VARCHAR(20))"
        );
        truyVan.execute(
            "CREATE TABLE BANG_GIA_PHONG(phong_id BIGINT PRIMARY KEY REFERENCES PHONG_CHIEU(phong_id) ON DELETE CASCADE, gia_thuong_ngay_thuong DECIMAL(12,2),gia_vip_ngay_thuong DECIMAL(12,2),gia_thuong_cuoi_tuan DECIMAL(12,2),gia_vip_cuoi_tuan DECIMAL(12,2),gia_couple_ngay_thuong DECIMAL(12,2),gia_couple_cuoi_tuan DECIMAL(12,2))"
        );
        truyVan.execute(
            "CREATE TABLE CHINH_SACH_RAP(chinh_sach_id INT PRIMARY KEY,gioi_han_soat_muon_phut INT)"
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(gia_co_ban DECIMAL(12,2),phu_thu_vip DECIMAL(12,2),che_do_gia VARCHAR(10))"
        );
        truyVan.update("INSERT INTO PHONG_CHIEU VALUES(1,'HOAT_DONG'),(2,'DA_XOA')");
        truyVan.update("INSERT INTO CHINH_SACH_RAP VALUES(1,NULL)");
        truyVan.update("INSERT INTO SUAT_CHIEU VALUES(70000,20000,'POLICY')");
        var khoDuLieu = new KhoChinhSachRap(truyVan);
        assertTrue(khoDuLieu.phongTonTai(1));
        assertFalse(khoDuLieu.phongTonTai(2));
        assertNull(khoDuLieu.bangGia(1));
        var initial = new ChinhSachRap.BangGiaPhong(
            new BigDecimal("70000"),
            new BigDecimal("90000"),
            new BigDecimal("100000"),
            new BigDecimal("130000"), new BigDecimal("150000"), new BigDecimal("220000")
        );
        khoDuLieu.luuBangGia(1, initial);
        assertEquals(150000, khoDuLieu.bangGia(1).giaCoupleTrongTuan().intValueExact());
        assertEquals(220000, khoDuLieu.bangGia(1).giaCoupleCuoiTuan().intValueExact());
        assertEquals(
            0,
            initial.giaThuongTrongTuan().compareTo(khoDuLieu.bangGia(1).giaThuongTrongTuan())
        );
        khoDuLieu.luuBangGia(
            1,
            new ChinhSachRap.BangGiaPhong(
                BigDecimal.TEN,
                BigDecimal.TEN,
                BigDecimal.TEN,
                BigDecimal.TEN
            )
        );
        assertEquals(0, BigDecimal.TEN.compareTo(khoDuLieu.bangGia(1).giaVipCuoiTuan()));
        assertEquals(
            70000,
            truyVan.queryForObject("SELECT gia_co_ban FROM SUAT_CHIEU", Integer.class)
        );
        assertNull(khoDuLieu.chinhSach().soPhutSoatTre());
        khoDuLieu.luuChinhSach(new ChinhSachRap.CauHinh(15));
        assertEquals(15, khoDuLieu.chinhSach().soPhutSoatTre());
        khoDuLieu.luuChinhSach(new ChinhSachRap.CauHinh(null));
        assertNull(khoDuLieu.chinhSach().soPhutSoatTre());
        truyVan.update("DELETE FROM PHONG_CHIEU WHERE phong_id=1");
        assertNull(khoDuLieu.bangGia(1));
    }
}

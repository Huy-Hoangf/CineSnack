package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.repository.KhoDonHang;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.ObjectMapper;

class TienDoThanhVienKiemThu {

    @Test
    void tienDoLayNguongTuCauHinhVaChiTinhDonDaThanhToan() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:hang_" + java.util.UUID.randomUUID() + ";DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE HANG_THANH_VIEN(ma_hang VARCHAR(16),ten_hang VARCHAR(100),chi_tieu_toi_thieu DECIMAL(18,2),phan_tram_giam DECIMAL(5,2),giam_toi_da DECIMAL(18,2))"
        );
        truyVan.execute(
            "CREATE TABLE DON_HANG(don_hang_id BIGINT DEFAULT 1,nguoi_dung_id BIGINT,trang_thai VARCHAR(30),tong_tien DECIMAL(18,2))"
        );
        truyVan.update(
            "INSERT INTO HANG_THANH_VIEN VALUES('CO_BAN','Cơ bản',0,0,0),('BAC','Bạc',400,3,50),('VANG','Vàng',1000,5,100)"
        );
        truyVan.update(
            "INSERT INTO DON_HANG(nguoi_dung_id,trang_thai,tong_tien) VALUES(1,'DA_THANH_TOAN',600),(1,'HUY',800),(1,'CHO_THANH_TOAN',900)"
        );
        truyVan.execute(
            "CREATE TABLE YEU_CAU_HOAN_TIEN(don_hang_id BIGINT,trang_thai VARCHAR(20),so_tien_da_hoan DECIMAL(18,2))"
        );
        var kho = new KhoDonHang(truyVan);
        var json = new ObjectMapper().valueToTree(kho.layHangThanhVien(1));
        assertEquals("VANG", json.path("maHangTiepTheo").asString());
        assertEquals(0, new BigDecimal("400").compareTo(json.path("conThieu").decimalValue()));
        assertEquals(0, new BigDecimal("33.33").compareTo(json.path("tienDo").decimalValue()));
        truyVan.update(
            "INSERT INTO DON_HANG(nguoi_dung_id,trang_thai,tong_tien) VALUES(1,'DA_THANH_TOAN',500)"
        );
        json = new ObjectMapper().valueToTree(kho.layHangThanhVien(1));
        assertTrue(json.path("maHangTiepTheo").isNull());
        assertEquals(0, new BigDecimal("100").compareTo(json.path("tienDo").decimalValue()));
    }
}

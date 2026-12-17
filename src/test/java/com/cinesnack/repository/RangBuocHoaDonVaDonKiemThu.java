package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class RangBuocHoaDonVaDonKiemThu {

    @Test
    void schemaTuChoiHoaDonThuocDonKhacNhungChoChiTietChuaPhatHanh() throws Exception {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            "CREATE TABLE HOA_DON_VE(hoa_don_ve_id BIGINT PRIMARY KEY,don_hang_id BIGINT NOT NULL)"
        );
        truyVan.execute(
            "CREATE TABLE HOA_DON_BONG_NUOC(hoa_don_bong_nuoc_id BIGINT PRIMARY KEY,don_hang_id BIGINT NOT NULL)"
        );
        truyVan.execute(
            "CREATE TABLE VE(ve_id BIGINT PRIMARY KEY,hoa_don_ve_id BIGINT NULL,don_hang_id BIGINT NOT NULL)"
        );
        truyVan.execute(
            "CREATE TABLE CHI_TIET_HOA_DON_BONG_NUOC(chi_tiet_id BIGINT PRIMARY KEY,hoa_don_bong_nuoc_id BIGINT NULL,don_hang_id BIGINT NOT NULL)"
        );
        String sql = Files.readString(Path.of("database/cinesnack.sql"));
        int batDau = sql.indexOf("-- P1-05: Rang buoc hoa don cung don hang.");
        int ketThuc = sql.indexOf("-- Ket thuc P1-05.", batDau);
        assertTrue(
            batDau >= 0 && ketThuc > batDau,
            "Phai co rang buoc hoa don cung don trong schema chinh"
        );
        var cauLenh = Pattern.compile(
            "ALTER TABLE [^;]+ ADD CONSTRAINT [^;]+;",
            Pattern.CASE_INSENSITIVE
        ).matcher(sql.substring(batDau, ketThuc));
        int soRangBuoc = 0;
        while (cauLenh.find()) {
            truyVan.execute(cauLenh.group().replace(" WITH CHECK", ""));
            soRangBuoc++;
        }
        assertEquals(4, soRangBuoc);
        truyVan.update("INSERT INTO HOA_DON_VE VALUES(10,1)");
        truyVan.update("INSERT INTO HOA_DON_BONG_NUOC VALUES(20,1)");
        truyVan.update("INSERT INTO VE VALUES(1,NULL,2)");
        truyVan.update("INSERT INTO CHI_TIET_HOA_DON_BONG_NUOC VALUES(1,NULL,2)");
        assertThrows(DataIntegrityViolationException.class, () ->
            truyVan.update("UPDATE VE SET hoa_don_ve_id=10 WHERE ve_id=1")
        );
        assertThrows(DataIntegrityViolationException.class, () ->
            truyVan.update(
                "UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET hoa_don_bong_nuoc_id=20 WHERE chi_tiet_id=1"
            )
        );
        truyVan.update("UPDATE VE SET don_hang_id=1,hoa_don_ve_id=10 WHERE ve_id=1");
        truyVan.update(
            "UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET don_hang_id=1,hoa_don_bong_nuoc_id=20 WHERE chi_tiet_id=1"
        );
    }
}

package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.math.BigDecimal;

class SnapshotSucChuaKiemThu {
    @Test void doiPhongCapNhatSnapshotNhungLichSuGiaoDichDuocBaoVeTaiKhoDuLieu() {
        var truyVan=new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:snapshot-"+java.util.UUID.randomUUID()+";MODE=MSSQLServer;DB_CLOSE_DELAY=-1","sa",""));
        truyVan.execute("CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT PRIMARY KEY,phim_id BIGINT,phong_id BIGINT,bat_dau TIMESTAMP,ket_thuc TIMESTAMP,gia_co_ban DECIMAL,phu_thu_vip DECIMAL,gia_couple DECIMAL,trang_thai VARCHAR(30),che_do_gia VARCHAR(20),suc_chua_luc_tao INT)");
        truyVan.execute("CREATE TABLE GHE(phong_id BIGINT,trang_thai VARCHAR(20))");
        truyVan.execute("CREATE TABLE VE(suat_chieu_id BIGINT)");
        truyVan.update("INSERT INTO SUAT_CHIEU(suat_chieu_id,phong_id,suc_chua_luc_tao) VALUES(1,1,10),(2,1,NULL)");
        truyVan.update("INSERT INTO GHE VALUES(2,'HOAT_DONG'),(2,'HOAT_DONG'),(2,'NGUNG_HOAT_DONG')");
        var kho=new KhoQuanLySuatChieu(truyVan);
        var luc=LocalDateTime.of(2026,12,18,12,0);
        var yeuCau=new DanhMucQuanTri.YeuCauSuatChieu(1L,2L,luc.atOffset(ZoneOffset.ofHours(7)),BigDecimal.TEN,BigDecimal.ZERO,"SAP_CHIEU","MANUAL");
        kho.capNhatSuatChieu(1,yeuCau,luc,luc.plusHours(2));
        assertEquals(2,truyVan.queryForObject("SELECT suc_chua_luc_tao FROM SUAT_CHIEU WHERE suat_chieu_id=1",Integer.class));
        var cungPhong=new DanhMucQuanTri.YeuCauSuatChieu(1L,1L,luc.atOffset(ZoneOffset.ofHours(7)),BigDecimal.TEN,BigDecimal.ZERO,"SAP_CHIEU","MANUAL");
        kho.capNhatSuatChieu(2,cungPhong,luc,luc.plusHours(2));
        assertNull(truyVan.queryForObject("SELECT suc_chua_luc_tao FROM SUAT_CHIEU WHERE suat_chieu_id=2",Integer.class));
        truyVan.update("INSERT INTO VE VALUES(2)");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->kho.capNhatSuatChieu(2,yeuCau,luc,luc.plusHours(2)));
        assertEquals(1L,truyVan.queryForObject("SELECT phong_id FROM SUAT_CHIEU WHERE suat_chieu_id=2",Long.class));
        assertNull(truyVan.queryForObject("SELECT suc_chua_luc_tao FROM SUAT_CHIEU WHERE suat_chieu_id=2",Integer.class));
    }
}

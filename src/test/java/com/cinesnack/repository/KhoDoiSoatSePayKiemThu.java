package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.payment.repository.KhoDoiSoatSePay;
import com.cinesnack.payment.service.DichVuDoiSoatSePay.KetQua;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;

class KhoDoiSoatSePayKiemThu {

    JdbcTemplate truyVan;
    KhoDoiSoatSePay kho;
    final LocalDateTime luc = LocalDateTime.of(2026, 12, 11, 10, 0);

    @BeforeEach
    void chuanBi() {
        truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute(
            """
            CREATE TABLE SEPAY_DOI_SOAT(sepay_id BIGINT PRIMARY KEY,ma_don_hang VARCHAR(30),so_tien_nhan DECIMAL(19,0),
            tong_tien_don DECIMAL(12,2),ly_do VARCHAR(30),nhan_luc TIMESTAMP,trang_thai_xu_ly VARCHAR(20) DEFAULT 'CHO_XU_LY',
            nguoi_xu_ly_id BIGINT,xu_ly_luc TIMESTAMP,ghi_chu VARCHAR(500),tham_chieu_hoan VARCHAR(100),so_tien_hoan DECIMAL(19,0),chung_tu_id VARCHAR(36))
            """
        );
        truyVan.update(
            "INSERT INTO SEPAY_DOI_SOAT(sepay_id,ma_don_hang,so_tien_nhan,tong_tien_don,ly_do,nhan_luc) VALUES(1,'DH01',100000,90000,'SAI_SO_TIEN',?)",
            luc
        );
        kho = new KhoDoiSoatSePay(truyVan);
        truyVan.execute(
            "CREATE TABLE NHAT_KY_QUAN_TRI(nguoi_thuc_hien_id BIGINT,thuc_hien_luc TIMESTAMP,hanh_dong VARCHAR(50),loai_doi_tuong VARCHAR(40),ma_doi_tuong VARCHAR(100),noi_dung VARCHAR(1000))"
        );
    }

    @Test
    void khongHoanMotPhanGiaoDichSai() {
        assertThrows(ResponseStatusException.class, () -> kho.xuLy(1,
            new KetQua("DA_HOAN_TIEN", "Hoan", "REF1", new BigDecimal("99999"), true), 2, luc));
        assertEquals("CHO_XU_LY", truyVan.queryForObject("SELECT trang_thai_xu_ly FROM SEPAY_DOI_SOAT", String.class));
    }

    @Test
    void khongHoanVuotSoTienNhan() {
        assertThrows(ResponseStatusException.class, () ->
            kho.xuLy(
                1,
                new KetQua("DA_HOAN_TIEN", "Hoan", "REF1", new BigDecimal("100001"), true),
                2,
                luc
            )
        );
        assertEquals(
            "CHO_XU_LY",
            truyVan.queryForObject("SELECT trang_thai_xu_ly FROM SEPAY_DOI_SOAT", String.class)
        );
    }

    @Test
    void retryCungKetQuaKhongGhiDeLichSu() {
        var ketQua = new KetQua("DA_HOAN_TIEN", "Hoan", "REF1", new BigDecimal("100000"), true);
        kho.xuLy(1, ketQua, 2, luc);
        kho.xuLy(1, ketQua, 3, luc.plusMinutes(1));
        assertEquals(
            2L,
            truyVan.queryForObject("SELECT nguoi_xu_ly_id FROM SEPAY_DOI_SOAT", Long.class)
        );
        assertEquals(
            1,
            truyVan.queryForObject("SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI", Integer.class)
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                kho.xuLy(1, new KetQua("DA_XU_LY", "Khac", null, null, true), 3, luc)
            )
                .getStatusCode()
                .value()
        );
    }
}

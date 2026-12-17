package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.payment.repository.KhoThanhToan;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class KhoThanhToanTienMatKiemThu {

    @Test
    void docSnapshotTienMatVaGiuNullChoGiaoDichCu() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource("jdbc:h2:mem:cash_audit;DB_CLOSE_DELAY=-1", "sa", "")
        );
        truyVan.execute("DROP ALL OBJECTS");
        truyVan.execute(
            """
            CREATE TABLE THANH_TOAN(thanh_toan_id BIGINT PRIMARY KEY, don_hang_id BIGINT,
                ma_giao_dich VARCHAR(30),phuong_thuc VARCHAR(20),so_tien DECIMAL(18,2),
                trang_thai VARCHAR(20),thanh_toan_luc TIMESTAMP,
                nhan_vien_thanh_toan_id BIGINT,tien_khach_dua DECIMAL(18,2),tien_thua DECIMAL(18,2))
            """
        );
        truyVan.update(
            """
            INSERT INTO THANH_TOAN VALUES
            (1,7,'TM01','TIEN_MAT',75000,'THANH_CONG',CURRENT_TIMESTAMP,2,100000,25000),
            (2,7,'TM02','TIEN_MAT',75000,'THANH_CONG',CURRENT_TIMESTAMP,NULL,NULL,NULL),
            (3,7,'CK01','CHUYEN_KHOAN',75000,'THANH_CONG',CURRENT_TIMESTAMP,NULL,NULL,NULL)
            """
        );
        var ketQua = new KhoThanhToan(truyVan).layDanhSach(7);
        assertEquals(3, ketQua.size());
        assertEquals(2L, ketQua.get(0).nhanVienThanhToanId());
        assertEquals(new BigDecimal("100000.00"), ketQua.get(0).tienKhachDua());
        assertEquals(new BigDecimal("25000.00"), ketQua.get(0).tienThua());
        assertNull(ketQua.get(1).nhanVienThanhToanId());
        assertNull(ketQua.get(1).tienThua());
        assertNull(ketQua.get(2).tienKhachDua());
    }
}

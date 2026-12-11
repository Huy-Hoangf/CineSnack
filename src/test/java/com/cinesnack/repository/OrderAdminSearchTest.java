package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class OrderAdminSearchTest {

    @Test
    void timKiemLocDonKhachVaNguoiDungTruocPhanTrang() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:admin_order_search;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute("DROP ALL OBJECTS");
        truyVan.execute(
            "CREATE TABLE DON_HANG(don_hang_id BIGINT PRIMARY KEY, nguoi_dung_id BIGINT, ma_don_hang VARCHAR(30), email_nhan_ve VARCHAR(150), tong_tien DECIMAL(12,2), trang_thai VARCHAR(20), het_han_luc TIMESTAMP, tao_luc TIMESTAMP, ma_giam_gia VARCHAR(32), tien_giam DECIMAL(12,2) DEFAULT 0)"
        );
        truyVan.update(
            "INSERT INTO DON_HANG(don_hang_id,nguoi_dung_id,ma_don_hang,email_nhan_ve,tong_tien,trang_thai,het_han_luc,tao_luc) VALUES(1,NULL,'DHGUEST','guest@example.com',75000,'CHO_THANH_TOAN',NULL,CURRENT_TIMESTAMP),(2,9,'DHUSER','guest@example.com',75000,'DA_THANH_TOAN',NULL,CURRENT_TIMESTAMP),(3,9,'DHNEW','other@example.com',75000,'CHO_THANH_TOAN',NULL,CURRENT_TIMESTAMP)"
        );
        var repository = new OrderRepository(truyVan);

        assertEquals(
            "DHGUEST",
            repository.layTatCa("DHGUEST", "", 0, 1).get(0).ma()
        );
        assertNull(
            repository
                .layTatCa("guest@example.com", "CHO_THANH_TOAN", 0, 1)
                .get(0)
                .maNguoiDung()
        );
        assertEquals(
            "DHUSER",
            repository
                .layTatCa("guest@example.com", "DA_THANH_TOAN", 0, 1)
                .get(0)
                .ma()
        );
        assertEquals(
            "DHGUEST",
            repository.layTatCa("guest@example.com", "", 1, 1).get(0).ma()
        );
        assertTrue(repository.layTatCa("' OR 1=1 --", "", 0, 20).isEmpty());
    }
}

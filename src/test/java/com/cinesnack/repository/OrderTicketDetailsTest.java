package com.cinesnack.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.booking.repository.OrderRepository;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class OrderTicketDetailsTest {

    @Test
    void veChoThanhToanCoPhimPhongVaGioChieuVietNam() {
        var truyVan = new JdbcTemplate(
            new DriverManagerDataSource(
                "jdbc:h2:mem:ticket_details;DB_CLOSE_DELAY=-1",
                "sa",
                ""
            )
        );
        truyVan.execute("DROP ALL OBJECTS");
        truyVan.execute(
            "CREATE TABLE PHIM(phim_id BIGINT PRIMARY KEY, ten_phim VARCHAR(200))"
        );
        truyVan.execute(
            "CREATE TABLE PHONG_CHIEU(phong_id BIGINT PRIMARY KEY, ten_phong VARCHAR(50))"
        );
        truyVan.execute(
            "CREATE TABLE SUAT_CHIEU(suat_chieu_id BIGINT PRIMARY KEY, phim_id BIGINT, phong_id BIGINT, bat_dau TIMESTAMP)"
        );
        truyVan.execute(
            "CREATE TABLE GHE(ghe_id BIGINT PRIMARY KEY, ma_ghe VARCHAR(10))"
        );
        truyVan.execute(
            "CREATE TABLE VE(ve_id BIGINT, don_hang_id BIGINT, hoa_don_ve_id BIGINT, suat_chieu_id BIGINT, ghe_id BIGINT, ma_ve VARCHAR(30), don_gia DECIMAL(12,2), trang_thai VARCHAR(20), in_ve_luc TIMESTAMP)"
        );
        truyVan.update("INSERT INTO PHIM VALUES(1,'Phim da chon')");
        truyVan.update("INSERT INTO PHONG_CHIEU VALUES(2,'Phong 2')");
        truyVan.update(
            "INSERT INTO SUAT_CHIEU VALUES(3,1,2,TIMESTAMP '2026-10-15 19:30:00')"
        );
        truyVan.update("INSERT INTO GHE VALUES(4,'A1')");
        truyVan.update(
            "INSERT INTO VE VALUES(7,6,null,3,4,'VE01',75000,'CHO_THANH_TOAN',null)"
        );

        var ticket = new OrderRepository(truyVan).layVe(6).get(0);

        assertEquals("Phim da chon", ticket.tenPhim());
        assertEquals("Phong 2", ticket.tenPhong());
        assertEquals(
            OffsetDateTime.parse("2026-10-15T19:30:00+07:00"),
            ticket.batDau()
        );
        assertEquals("CHO_THANH_TOAN", ticket.trangThai());
        assertEquals("A1", ticket.nhanGhe());
        assertFalse(ticket.daIn());
        truyVan.update("UPDATE VE SET in_ve_luc=TIMESTAMP '2026-10-15 18:30:00' WHERE ve_id=7");
        assertTrue(new OrderRepository(truyVan).layVe(6).get(0).daIn());
    }
}

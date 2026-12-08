package com.cinesnack.booking.repository;

import com.cinesnack.booking.entity.*;
import com.cinesnack.common.support.Codes;
import com.cinesnack.common.support.Sql;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderTicketRepository {
    private final JdbcTemplate truyVan;

    public OrderTicketRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public boolean gheDaDuocDat(long maSuat, long maGhe) {
        Integer n = truyVan.queryForObject(
            "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND ghe_id=? AND trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN','DA_SOAT')",
            Integer.class,
            maSuat,
            maGhe
        );
        return n != null && n > 0;
    }

    public void themVe(long maDon, long maSuat, long maGhe, BigDecimal gia) {
        int n = truyVan.update(
            """
            INSERT INTO VE(don_hang_id,suat_chieu_id,ghe_id,phong_id,ma_ve,don_gia,trang_thai)
            SELECT ?,s.suat_chieu_id,?,s.phong_id,?,?,'CHO_THANH_TOAN'
            FROM SUAT_CHIEU s WHERE s.suat_chieu_id=?
            """,
            maDon,
            maGhe,
            Codes.taoMa("VE"),
            gia,
            maSuat
        );
        if (n != 1) throw new IllegalStateException("Thiếu suất chiếu");
    }

    public List<Ticket> layVe(long maDon) {
        return truyVan.query(
            """
            SELECT v.*,g.ma_ghe,p.ten_phim,r.ten_phong,s.bat_dau FROM VE v
            JOIN GHE g ON g.ghe_id=v.ghe_id
            JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
            JOIN PHIM p ON p.phim_id=s.phim_id
            JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE v.don_hang_id=? ORDER BY v.ve_id
            """,
            (d, i) ->
                new Ticket(
                    d.getLong("ve_id"),
                    d.getLong("suat_chieu_id"),
                    d.getLong("ghe_id"),
                    d.getString("ma_ghe"),
                    d.getString("ma_ve"),
                    d.getBigDecimal("don_gia"),
                    d.getString("trang_thai"),
                    d.getString("ten_phim"),
                    d.getString("ten_phong"),
                    Sql.docThoiGian(d, "bat_dau").atOffset(
                        ZoneOffset.ofHours(7)
                    ),
                    d.getTimestamp("in_ve_luc") != null
                ),
            maDon
        );
    }
}

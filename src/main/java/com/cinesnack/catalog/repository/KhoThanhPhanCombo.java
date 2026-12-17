package com.cinesnack.catalog.repository;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoThanhPhanCombo {

    public record ThanhPhan(
        @JsonProperty("productId") @Positive long maSanPham,
        @JsonProperty("name") String ten,
        @JsonProperty("quantity") @Min(1) @Max(100) int soLuong,
        @JsonProperty("status") String trangThai
    ) {}

    private final JdbcTemplate truyVan;

    public KhoThanhPhanCombo(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public boolean khoaCombo(long ma) {
        return !truyVan
            .queryForList("SELECT combo_id FROM COMBO WITH (UPDLOCK,HOLDLOCK) WHERE combo_id=?", ma)
            .isEmpty();
    }

    public List<ThanhPhan> danhSach(long ma) {
        return truyVan.query(
            """
            SELECT p.san_pham_id,p.ten_san_pham,c.so_luong,p.trang_thai FROM COMBO_SAN_PHAM c
            JOIN SAN_PHAM p ON p.san_pham_id=c.san_pham_id WHERE c.combo_id=? ORDER BY p.san_pham_id
            """,
            (d, i) -> new ThanhPhan(d.getLong(1), d.getString(2), d.getInt(3), d.getString(4)),
            ma
        );
    }

    public boolean khoaSanPhamHoatDong(long ma) {
        return !truyVan
            .queryForList(
                "SELECT san_pham_id FROM SAN_PHAM WITH (HOLDLOCK) WHERE san_pham_id=? AND trang_thai='HOAT_DONG'",
                ma
            )
            .isEmpty();
    }

    public void thayThe(long ma, List<ThanhPhan> cacPhan) {
        truyVan.update("DELETE FROM COMBO_SAN_PHAM WHERE combo_id=?", ma);
        for (var phan : cacPhan)
            truyVan.update(
                "INSERT INTO COMBO_SAN_PHAM(combo_id,san_pham_id,so_luong) VALUES(?,?,?)",
                ma,
                phan.maSanPham(),
                phan.soLuong()
            );
    }
}

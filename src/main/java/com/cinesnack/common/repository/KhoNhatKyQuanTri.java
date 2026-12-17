package com.cinesnack.common.repository;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoNhatKyQuanTri {
    private final JdbcTemplate truyVan;

    public KhoNhatKyQuanTri(JdbcTemplate truyVan) { this.truyVan = truyVan; }

    public void ghi(long nguoiThucHien, LocalDateTime thoiDiem, String hanhDong,
        String loaiDoiTuong, String maDoiTuong, String noiDung) {
        truyVan.update("""
            INSERT INTO NHAT_KY_QUAN_TRI(nguoi_thuc_hien_id,thuc_hien_luc,hanh_dong,loai_doi_tuong,ma_doi_tuong,noi_dung)
            VALUES(?,?,?,?,?,?)
            """, nguoiThucHien, thoiDiem, hanhDong, loaiDoiTuong, maDoiTuong, noiDung);
    }
}

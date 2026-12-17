package com.cinesnack.common.repository;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoNhatKyQuanTri {

    public record DongNhatKy(long ma,long nguoiThucHien,LocalDateTime thoiDiem,String hanhDong,
        String loaiDoiTuong,String maDoiTuong,String noiDung) {}

    private final JdbcTemplate truyVan;

    public KhoNhatKyQuanTri(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public java.util.List<DongNhatKy> danhSach(int trang,int kichThuoc,String tim,String hanhDong) {
        return truyVan.query("""
            SELECT * FROM NHAT_KY_QUAN_TRI WHERE (?='' OR hanh_dong=?)
            AND (?='' OR ma_doi_tuong LIKE ? OR noi_dung LIKE ?)
            ORDER BY thuc_hien_luc DESC,nhat_ky_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,(d,i)->new DongNhatKy(d.getLong("nhat_ky_id"),d.getLong("nguoi_thuc_hien_id"),
                d.getTimestamp("thuc_hien_luc").toLocalDateTime(),d.getString("hanh_dong"),d.getString("loai_doi_tuong"),
                d.getString("ma_doi_tuong"),d.getString("noi_dung")),hanhDong,hanhDong,tim,"%"+tim+"%","%"+tim+"%",(long)trang*kichThuoc,kichThuoc);
    }

    public void ghi(
        long nguoiThucHien,
        LocalDateTime thoiDiem,
        String hanhDong,
        String loaiDoiTuong,
        String maDoiTuong,
        String noiDung
    ) {
        truyVan.update(
            """
            INSERT INTO NHAT_KY_QUAN_TRI(nguoi_thuc_hien_id,thuc_hien_luc,hanh_dong,loai_doi_tuong,ma_doi_tuong,noi_dung)
            VALUES(?,?,?,?,?,?)
            """,
            nguoiThucHien,
            thoiDiem,
            hanhDong,
            loaiDoiTuong,
            maDoiTuong,
            noiDung
        );
    }
}

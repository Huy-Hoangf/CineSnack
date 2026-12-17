package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.common.support.TienIchSql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoQuanLyPhim {

    private final JdbcTemplate truyVan;

    public KhoQuanLyPhim(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<DanhMuc.Phim> dsPhim(int trang, int kichThuoc) {
        return truyVan.query(
            "SELECT * FROM PHIM ORDER BY phim_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (r, i) -> docPhim(r),
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public DanhMuc.Phim timPhim(long maSo) {
        var cacDong = truyVan.query(
            "SELECT * FROM PHIM WHERE phim_id=?",
            (r, i) -> docPhim(r),
            maSo
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    public DanhMuc.Phim khoaPhim(long maSo) {
        var cacDong = truyVan.query(
            "SELECT * FROM PHIM WITH (XLOCK,HOLDLOCK) WHERE phim_id=?",
            (r, i) -> docPhim(r),
            maSo
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    public long themPhim(DanhMucQuanTri.YeuCauPhim m) {
        return TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO PHIM(ten_phim,the_loai,mo_ta,dien_vien,thoi_luong_phut,phan_loai_do_tuoi,poster_url,trang_thai,dao_dien,trailer_url,dinh_dang) OUTPUT INSERTED.phim_id VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            m.ten().trim(),
            m.theLoai().trim(),
            m.moTa() == null ? null : m.moTa().trim(),
            m.dienVien() == null ? null : m.dienVien().trim(),
            m.thoiLuong(),
            m.phanLoaiDoTuoi(),
            m.duongDanAnh(),
            m.trangThai(),
            m.daoDien() == null ? null : m.daoDien().trim(),
            m.duongDanTrailer(),
            m.dinhDang()
        );
    }

    public void capNhatPhim(long maSo, DanhMucQuanTri.YeuCauPhim m) {
        truyVan.update(
            "UPDATE PHIM SET ten_phim=?,the_loai=?,mo_ta=?,dien_vien=?,thoi_luong_phut=?,phan_loai_do_tuoi=?,poster_url=?,trang_thai=?,dao_dien=?,trailer_url=?,dinh_dang=COALESCE(CAST(? AS VARCHAR(2)),dinh_dang) WHERE phim_id=?",
            m.ten().trim(),
            m.theLoai().trim(),
            m.moTa() == null ? null : m.moTa().trim(),
            m.dienVien() == null ? null : m.dienVien().trim(),
            m.thoiLuong(),
            m.phanLoaiDoTuoi(),
            m.duongDanAnh(),
            m.trangThai(),
            m.daoDien() == null ? null : m.daoDien().trim(),
            m.duongDanTrailer(),
            m.dinhDang(),
            maSo
        );
    }

    public boolean phimCoSuatChieu(long maSo) {
        return dem("SELECT COUNT(*) FROM SUAT_CHIEU WHERE phim_id=?", maSo);
    }

    public boolean phimCoSuatToiKhacDinhDangPhong(
        long maSo,
        String dinhDang,
        LocalDateTime hienTai
    ) {
        return dem(
            """
            SELECT COUNT(*) FROM SUAT_CHIEU s JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE s.phim_id=? AND s.trang_thai<>'HUY' AND s.ket_thuc>?
              AND UPPER(LTRIM(RTRIM(r.loai_phong)))<>?
            """,
            maSo,
            hienTai,
            dinhDang
        );
    }

    public boolean phimCoVe(long maSo) {
        return dem(
            "SELECT COUNT(*) FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id WHERE s.phim_id=?",
            maSo
        );
    }

    public boolean phimCoVeChoThanhToan(long maSo) {
        return dem(
            "SELECT COUNT(*) FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id WHERE s.phim_id=? AND v.trang_thai='CHO_THANH_TOAN'",
            maSo
        );
    }

    public record VeChuaPhucVu(long soSuat, long soVe) {}

    public VeChuaPhucVu demVeChuaPhucVu(long maPhim, LocalDateTime hienTai) {
        return truyVan.queryForObject(
            """
            SELECT COUNT(DISTINCT s.suat_chieu_id) so_suat, COUNT(*) so_ve
            FROM SUAT_CHIEU s JOIN VE v ON v.suat_chieu_id=s.suat_chieu_id
            WHERE s.phim_id=? AND s.ket_thuc>? AND s.trang_thai<>'HUY'
              AND v.trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN','DA_SOAT')
            """,
            (dong, viTri) -> new VeChuaPhucVu(dong.getLong("so_suat"), dong.getLong("so_ve")),
            maPhim,
            hienTai
        );
    }

    public void luuTruPhim(long maSo) {
        truyVan.update("UPDATE PHIM SET trang_thai='NGUNG_CHIEU' WHERE phim_id=?", maSo);
    }

    public void xoaPhim(long maSo) {
        truyVan.update("DELETE FROM PHIM WHERE phim_id=?", maSo);
    }

    private boolean dem(String cauLenh, Object... args) {
        return truyVan.queryForObject(cauLenh, Integer.class, args) > 0;
    }

    private DanhMuc.Phim docPhim(ResultSet r) throws SQLException {
        return new DanhMuc.Phim(
            r.getLong("phim_id"),
            r.getString("ten_phim"),
            r.getString("the_loai"),
            r.getString("mo_ta"),
            r.getString("dien_vien"),
            r.getInt("thoi_luong_phut"),
            r.getString("phan_loai_do_tuoi"),
            r.getString("poster_url"),
            r.getString("trang_thai"),
            r.getString("dao_dien"),
            r.getString("trailer_url"),
            r.getString("dinh_dang")
        );
    }
}

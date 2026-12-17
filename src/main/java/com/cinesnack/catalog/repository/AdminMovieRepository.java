package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.common.support.Sql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminMovieRepository {

    private final JdbcTemplate jdbc;

    public AdminMovieRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Catalog.Movie> dsPhim(int page, int size) {
        return jdbc.query(
            "SELECT * FROM PHIM ORDER BY phim_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (r, i) -> docPhim(r),
            (long) page * size,
            size
        );
    }

    public Catalog.Movie timPhim(long id) {
        var rows = jdbc.query(
            "SELECT * FROM PHIM WHERE phim_id=?",
            (r, i) -> docPhim(r),
            id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Catalog.Movie khoaPhim(long id) {
        var rows = jdbc.query(
            "SELECT * FROM PHIM WITH (XLOCK,HOLDLOCK) WHERE phim_id=?",
            (r, i) -> docPhim(r),
            id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public long themPhim(AdminCatalog.MovieRequest m) {
        return Sql.themVaLayMa(
            jdbc,
            "INSERT INTO PHIM(ten_phim,the_loai,mo_ta,dien_vien,thoi_luong_phut,phan_loai_do_tuoi,poster_url,trang_thai,dao_dien,trailer_url,dinh_dang) OUTPUT INSERTED.phim_id VALUES(?,?,?,?,?,?,?,?,?,?,?)",
            m.name().trim(),
            m.genre().trim(),
            m.description() == null ? null : m.description().trim(),
            m.actors() == null ? null : m.actors().trim(),
            m.duration(),
            m.ageRating(),
            m.posterUrl(),
            m.status(),
            m.director() == null ? null : m.director().trim(),
            m.trailerUrl(),
            m.format()
        );
    }

    public void capNhatPhim(long id, AdminCatalog.MovieRequest m) {
        jdbc.update(
            "UPDATE PHIM SET ten_phim=?,the_loai=?,mo_ta=?,dien_vien=?,thoi_luong_phut=?,phan_loai_do_tuoi=?,poster_url=?,trang_thai=?,dao_dien=?,trailer_url=?,dinh_dang=COALESCE(CAST(? AS VARCHAR(2)),dinh_dang) WHERE phim_id=?",
            m.name().trim(),
            m.genre().trim(),
            m.description() == null ? null : m.description().trim(),
            m.actors() == null ? null : m.actors().trim(),
            m.duration(),
            m.ageRating(),
            m.posterUrl(),
            m.status(),
            m.director() == null ? null : m.director().trim(),
            m.trailerUrl(),
            m.format(),
            id
        );
    }

    public boolean phimCoSuatChieu(long id) {
        return count("SELECT COUNT(*) FROM SUAT_CHIEU WHERE phim_id=?", id);
    }

    public boolean phimCoSuatToiKhacDinhDangPhong(long id, String format, LocalDateTime now) {
        return count(
            """
            SELECT COUNT(*) FROM SUAT_CHIEU s JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE s.phim_id=? AND s.trang_thai<>'HUY' AND s.ket_thuc>?
              AND UPPER(LTRIM(RTRIM(r.loai_phong)))<>?
            """,
            id, now, format
        );
    }

    public boolean phimCoVe(long id) {
        return count(
            "SELECT COUNT(*) FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id WHERE s.phim_id=?",
            id
        );
    }

    public boolean phimCoVeChoThanhToan(long id) {
        return count(
            "SELECT COUNT(*) FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id WHERE s.phim_id=? AND v.trang_thai='CHO_THANH_TOAN'",
            id
        );
    }

    public record VeChuaPhucVu(long soSuat, long soVe) {}

    public VeChuaPhucVu demVeChuaPhucVu(long maPhim, LocalDateTime hienTai) {
        return jdbc.queryForObject("""
            SELECT COUNT(DISTINCT s.suat_chieu_id) so_suat, COUNT(*) so_ve
            FROM SUAT_CHIEU s JOIN VE v ON v.suat_chieu_id=s.suat_chieu_id
            WHERE s.phim_id=? AND s.ket_thuc>? AND s.trang_thai<>'HUY'
              AND v.trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN','DA_SOAT')
            """, (dong, viTri) -> new VeChuaPhucVu(dong.getLong("so_suat"), dong.getLong("so_ve")),
            maPhim, hienTai);
    }

    public void luuTruPhim(long id) {
        jdbc.update(
            "UPDATE PHIM SET trang_thai='NGUNG_CHIEU' WHERE phim_id=?",
            id
        );
    }

    public void xoaPhim(long id) {
        jdbc.update("DELETE FROM PHIM WHERE phim_id=?", id);
    }

    private boolean count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args) > 0;
    }

    private Catalog.Movie docPhim(ResultSet r) throws SQLException {
        return new Catalog.Movie(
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

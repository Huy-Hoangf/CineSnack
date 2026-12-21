package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.QuanLyPhong.*;
import com.cinesnack.common.support.TienIchSql;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoQuanLyPhong {

    private final JdbcTemplate truyVan;

    public KhoQuanLyPhong(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<Phong> dsPhong(int trang, int kichThuoc) {
        return truyVan.query(
            """
            SELECT r.*,(SELECT COUNT(*) FROM GHE g WHERE g.phong_id=r.phong_id) so_ghe
            FROM PHONG_CHIEU r WHERE r.trang_thai<>'DA_XOA'
            ORDER BY r.phong_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (r, i) ->
                new Phong(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    r.getInt("so_ghe")
                ),
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public List<Phong> phongDaLuuTru(int trang, int kichThuoc) {
        return truyVan.query(
            """
            SELECT r.*,(SELECT COUNT(*) FROM GHE g WHERE g.phong_id=r.phong_id) so_ghe
            FROM PHONG_CHIEU r WHERE r.trang_thai='DA_XOA'
            ORDER BY r.phong_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (r, i) ->
                new Phong(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    r.getInt("so_ghe")
                ),
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public int khoiPhucPhong(long maSo) {
        return truyVan.update(
            "UPDATE PHONG_CHIEU SET trang_thai='NGUNG_HOAT_DONG' WHERE phong_id=? AND trang_thai='DA_XOA'",
            maSo
        );
    }

    public Phong khoaPhong(long maSo) {
        var cacDong = truyVan.query(
            "SELECT * FROM PHONG_CHIEU WITH (XLOCK,HOLDLOCK) WHERE phong_id=? AND trang_thai<>'DA_XOA'",
            (r, i) ->
                new Phong(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    0
                ),
            maSo
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    public long themPhong(YeuCauPhong yeuCau) {
        return TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,?,?)",
            yeuCau.ten().trim(),
            yeuCau.loai().trim(),
            yeuCau.trangThai()
        );
    }

    public void capNhatPhong(long maSo, YeuCauPhong yeuCau) {
        truyVan.update(
            "UPDATE PHONG_CHIEU SET ten_phong=?,loai_phong=?,trang_thai=? WHERE phong_id=?",
            yeuCau.ten().trim(),
            yeuCau.loai().trim(),
            yeuCau.trangThai(),
            maSo
        );
    }

    public boolean coSuatChieuSapToi(long phong, LocalDateTime hienTai) {
        return Boolean.TRUE.equals(
            truyVan.queryForObject(
                """
                SELECT CAST(CASE WHEN EXISTS (
                    SELECT 1 FROM SUAT_CHIEU
                    WHERE phong_id=? AND ket_thuc>? AND trang_thai<>'HUY'
                ) THEN 1 ELSE 0 END AS BIT)
                """,
                Boolean.class,
                phong,
                hienTai
            )
        );
    }

    public boolean phongCoVe(long phong) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE phong_id=?",
                Integer.class,
                phong
            ) > 0
        );
    }

    public boolean phongCoSuatChieu(long phong) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SUAT_CHIEU WHERE phong_id=?",
                Integer.class,
                phong
            ) > 0
        );
    }

    public void luuTruPhong(long phong) {
        truyVan.update("UPDATE PHONG_CHIEU SET trang_thai='DA_XOA' WHERE phong_id=?", phong);
    }

    public void xoaGhe(long phong) {
        truyVan.update("DELETE FROM GHE WHERE phong_id=?", phong);
    }

    public void xoaPhong(long phong) {
        truyVan.update("DELETE FROM PHONG_CHIEU WHERE phong_id=?", phong);
    }

    public int demGhe(long phong) {
        return truyVan.queryForObject(
            "SELECT COUNT(*) FROM GHE WHERE phong_id=?",
            Integer.class,
            phong
        );
    }

    public List<Ghe> dsGhe(long phong) {
        return truyVan.query(
            "SELECT * FROM GHE WHERE phong_id=? ORDER BY ma_ghe",
            (r, i) ->
                new Ghe(
                    r.getLong("ghe_id"),
                    r.getString("ma_ghe"),
                    r.getString("loai_ghe"),
                    r.getString("trang_thai")
                ),
            phong
        );
    }

    public Ghe timGhe(long phong, long maSo) {
        return dsGhe(phong)
            .stream()
            .filter(s -> s.maSo() == maSo)
            .findFirst()
            .orElse(null);
    }

    public boolean gheCoVe(long maSo) {
        return (
            truyVan.queryForObject("SELECT COUNT(*) FROM VE WHERE ghe_id=?", Integer.class, maSo) >
            0
        );
    }

    public void themGhe(long phong, String ma, String loai) {
        truyVan.update(
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) VALUES(?,?,?,'HOAT_DONG')",
            phong,
            ma,
            loai
        );
    }

    public void capNhatGhe(long phong, long maSo, YeuCauGhe yeuCau) {
        truyVan.update(
            "UPDATE GHE SET ma_ghe=?,loai_ghe=?,trang_thai=? WHERE phong_id=? AND ghe_id=?",
            yeuCau.ma(),
            yeuCau.loai(),
            yeuCau.trangThai(),
            phong,
            maSo
        );
    }
}

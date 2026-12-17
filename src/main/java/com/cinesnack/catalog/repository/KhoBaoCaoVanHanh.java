package com.cinesnack.catalog.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoBaoCaoVanHanh {

    private final JdbcTemplate truyVan;

    public KhoBaoCaoVanHanh(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record Suat(
        long maSuat,
        long maPhong,
        String tenPhong,
        long maPhim,
        String tenPhim,
        Integer sucChua,
        long daBan,
        long dangGiu
    ) {}

    public record Don(long ma, BigDecimal daThu) {}

    public record DonVi(String loai, long ma, int soLuong, BigDecimal gia, Long maPhim) {}

    public List<Suat> cacSuat(LocalDate tu, LocalDate den) {
        return truyVan.query(
            """
            SELECT s.suat_chieu_id,s.phong_id,r.ten_phong,s.phim_id,p.ten_phim,s.suc_chua_luc_tao,
                COALESCE(v.da_ban,0) da_ban,COALESCE(v.dang_giu,0) dang_giu
            FROM SUAT_CHIEU s JOIN PHIM p ON p.phim_id=s.phim_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            LEFT JOIN (SELECT v.suat_chieu_id,
                SUM(CASE WHEN v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT') AND d.trang_thai='DA_THANH_TOAN' THEN 1 ELSE 0 END) da_ban,
                SUM(CASE WHEN v.trang_thai='CHO_THANH_TOAN' AND d.trang_thai='CHO_THANH_TOAN' AND d.het_han_luc>DATEADD(HOUR,7,SYSUTCDATETIME()) THEN 1 ELSE 0 END) dang_giu
                FROM VE v JOIN DON_HANG d ON d.don_hang_id=v.don_hang_id GROUP BY v.suat_chieu_id) v ON v.suat_chieu_id=s.suat_chieu_id
            WHERE s.trang_thai<>'HUY' AND s.bat_dau>=? AND s.bat_dau<? ORDER BY s.bat_dau,s.suat_chieu_id
            """,
            (d, i) ->
                new Suat(
                    d.getLong(1),
                    d.getLong(2),
                    d.getString(3),
                    d.getLong(4),
                    d.getString(5),
                    d.getObject(6, Integer.class),
                    d.getLong(7),
                    d.getLong(8)
                ),
            tu.atStartOfDay(),
            den.plusDays(1).atStartOfDay()
        );
    }

    public List<Don> cacDon(LocalDate tu, LocalDate den) {
        return truyVan.query(
            """
            SELECT d.don_hang_id,SUM(t.so_tien) da_thu FROM DON_HANG d JOIN THANH_TOAN t ON t.don_hang_id=d.don_hang_id
            WHERE d.trang_thai='DA_THANH_TOAN' AND t.trang_thai='THANH_CONG' AND EXISTS(
                SELECT 1 FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
                WHERE v.don_hang_id=d.don_hang_id AND s.trang_thai<>'HUY' AND s.bat_dau>=? AND s.bat_dau<?)
            GROUP BY d.don_hang_id ORDER BY d.don_hang_id
            """,
            (d, i) -> new Don(d.getLong(1), d.getBigDecimal(2)),
            tu.atStartOfDay(),
            den.plusDays(1).atStartOfDay()
        );
    }

    public List<DonVi> donVi(long maDon, LocalDate tu, LocalDate den) {
        var cacDong = truyVan.query(
            """
            SELECT v.ve_id,v.don_gia,CASE WHEN s.trang_thai<>'HUY' AND s.bat_dau>=? AND s.bat_dau<?
                AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT') THEN s.phim_id END phim_id
            FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id WHERE v.don_hang_id=? ORDER BY v.ve_id
            """,
            (d, i) ->
                new DonVi("VE", d.getLong(1), 1, d.getBigDecimal(2), d.getObject(3, Long.class)),
            tu.atStartOfDay(),
            den.plusDays(1).atStartOfDay(),
            maDon
        );
        cacDong.addAll(
            truyVan.query(
                "SELECT chi_tiet_id,so_luong,don_gia FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=? ORDER BY chi_tiet_id",
                (d, i) -> new DonVi("BAP", d.getLong(1), d.getInt(2), d.getBigDecimal(3), null),
                maDon
            )
        );
        return cacDong;
    }
}

package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.QuanLyPhong;
import com.cinesnack.common.support.TienIchSql;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoDanhMuc {

    private final JdbcTemplate truyVan;

    public KhoDanhMuc(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<DanhMuc.Phim> layPhim(String tuTim, String trangThai, int trang, int soLuong) {
        return truyVan.query(
            """
            SELECT * FROM PHIM WHERE trang_thai IN ('DANG_CHIEU','SAP_CHIEU')
            AND (?='' OR trang_thai=?) AND (ten_phim LIKE ? OR the_loai LIKE ?)
            ORDER BY phim_id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (d, i) ->
                new DanhMuc.Phim(
                    d.getLong("phim_id"),
                    d.getString("ten_phim"),
                    d.getString("the_loai"),
                    d.getString("mo_ta"),
                    d.getString("dien_vien"),
                    d.getInt("thoi_luong_phut"),
                    d.getString("phan_loai_do_tuoi"),
                    d.getString("poster_url"),
                    d.getString("trang_thai"),
                    d.getString("dao_dien"),
                    d.getString("trailer_url"),
                    d.getString("dinh_dang")
                ),
            trangThai,
            trangThai,
            "%" + tuTim + "%",
            "%" + tuTim + "%",
            (long) trang * soLuong,
            soLuong
        );
    }

    public DanhMuc.Phim timPhim(long maPhim) {
        var ds = truyVan.query(
            "SELECT * FROM PHIM WHERE phim_id=? AND trang_thai IN ('DANG_CHIEU','SAP_CHIEU')",
            (d, i) ->
                new DanhMuc.Phim(
                    d.getLong("phim_id"),
                    d.getString("ten_phim"),
                    d.getString("the_loai"),
                    d.getString("mo_ta"),
                    d.getString("dien_vien"),
                    d.getInt("thoi_luong_phut"),
                    d.getString("phan_loai_do_tuoi"),
                    d.getString("poster_url"),
                    d.getString("trang_thai"),
                    d.getString("dao_dien"),
                    d.getString("trailer_url"),
                    d.getString("dinh_dang")
                ),
            maPhim
        );
        return ds.isEmpty() ? null : ds.get(0);
    }

    public List<DanhMuc.SuatChieu> laySuat(Long maPhim, LocalDateTime luc) {
        return truyVan.query(
            """
            SELECT s.*,p.ten_phim,r.ten_phong FROM SUAT_CHIEU s
            JOIN PHIM p ON p.phim_id=s.phim_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE s.trang_thai<>'HUY' AND s.bat_dau>? AND s.bat_dau<=? AND r.trang_thai='HOAT_DONG'
              AND p.trang_thai='DANG_CHIEU' AND (CAST(? AS bigint) IS NULL OR s.phim_id=?) ORDER BY s.bat_dau,s.suat_chieu_id FETCH FIRST 300 ROWS ONLY
            """,
            (d, i) ->
                new DanhMuc.SuatChieu(
                    d.getLong("suat_chieu_id"),
                    d.getLong("phim_id"),
                    d.getString("ten_phim"),
                    d.getLong("phong_id"),
                    d.getString("ten_phong"),
                    TienIchSql.docThoiGian(d, "bat_dau").atOffset(ZoneOffset.ofHours(7)),
                    TienIchSql.docThoiGian(d, "ket_thuc").atOffset(ZoneOffset.ofHours(7)),
                    d.getBigDecimal("gia_co_ban"),
                    d.getBigDecimal("phu_thu_vip"),
                    "SAP_CHIEU",
                    d.getString("che_do_gia"), null, null, d.getBigDecimal("gia_couple")
                ),
            luc,
            luc.plusDays(7),
            maPhim,
            maPhim
        );
    }

    public List<DanhMuc.Ghe> layGhe(long maSuat, LocalDateTime luc) {
        var dsGhe = truyVan.query(
            """
            SELECT g.ghe_id,g.ma_ghe,g.loai_ghe,
              s.gia_co_ban, s.phu_thu_vip, s.gia_couple,
              CASE WHEN g.trang_thai='HOAT_DONG' AND r.trang_thai='HOAT_DONG' AND p.trang_thai='DANG_CHIEU' AND s.trang_thai<>'HUY' AND s.bat_dau>? AND s.bat_dau<=?
                AND NOT EXISTS(SELECT 1 FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.ghe_id=g.ghe_id
                  AND v.trang_thai IN('CHO_THANH_TOAN','DA_THANH_TOAN','DA_SOAT')) THEN 1 ELSE 0 END con_trong
            FROM SUAT_CHIEU s JOIN GHE g ON g.phong_id=s.phong_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id JOIN PHIM p ON p.phim_id=s.phim_id
            WHERE s.suat_chieu_id=? ORDER BY g.ghe_id
            """,
            (d, i) ->
                new DanhMuc.Ghe(
                    d.getLong("ghe_id"),
                    d.getString("ma_ghe"),
                    d.getString("loai_ghe"),
                    d.getInt("con_trong") == 1,
                    com.cinesnack.catalog.dto.QuanLyPhong.giaMotCho(d.getString("ma_ghe"), d.getString("loai_ghe"),
                        d.getBigDecimal("gia_co_ban"), d.getBigDecimal("phu_thu_vip"), d.getBigDecimal("gia_couple"))
                ),
            luc,
            luc.plusDays(7),
            maSuat
        );
        var couples = new HashMap<String, DanhMuc.Ghe>();
        for (var ghe : dsGhe) {
            if ("COUPLE".equals(ghe.loai())) couples.put(ghe.ma(), ghe);
        }
        return dsGhe
            .stream()
            .map(ghe -> {
                if (!"COUPLE".equals(ghe.loai())) return ghe;
                var partner = couples.get(QuanLyPhong.maGheGhepCap(ghe.ma()));
                return new DanhMuc.Ghe(
                    ghe.maSo(),
                    ghe.ma(),
                    ghe.loai(),
                    partner != null && partner.conTrong() && ghe.conTrong(),
                    ghe.gia(),
                    partner == null ? null : partner.maSo()
                );
            })
            .toList();
    }

    public DanhMuc.BapNuoc layBapNuoc() {
        var sanPham = truyVan.query(
            "SELECT san_pham_id,ten_san_pham,gia_ban FROM SAN_PHAM WHERE trang_thai='HOAT_DONG' ORDER BY san_pham_id FETCH FIRST 200 ROWS ONLY",
            (d, i) ->
                new DanhMuc.MonAn(
                    d.getLong("san_pham_id"),
                    d.getString("ten_san_pham"),
                    d.getBigDecimal("gia_ban")
                )
        );
        var combo = truyVan.query(
            """
            SELECT combo_id,ten_combo,gia_ban FROM COMBO WHERE trang_thai='HOAT_DONG'
            AND EXISTS(SELECT 1 FROM COMBO_SAN_PHAM c WHERE c.combo_id=COMBO.combo_id)
            AND NOT EXISTS(SELECT 1 FROM COMBO_SAN_PHAM c JOIN SAN_PHAM p ON p.san_pham_id=c.san_pham_id
                WHERE c.combo_id=COMBO.combo_id AND p.trang_thai<>'HOAT_DONG') ORDER BY combo_id FETCH FIRST 200 ROWS ONLY
            """,
            (d, i) ->
                new DanhMuc.MonAn(
                    d.getLong("combo_id"),
                    d.getString("ten_combo"),
                    d.getBigDecimal("gia_ban")
                )
        );
        var thanhPhan = new KhoThanhPhanCombo(truyVan);
        return new DanhMuc.BapNuoc(
            sanPham,
            combo
                .stream()
                .map(muc ->
                    new DanhMuc.MonAn(
                        muc.maSo(),
                        muc.ten(),
                        muc.gia(),
                        thanhPhan.danhSach(muc.maSo())
                    )
                )
                .toList()
        );
    }
}

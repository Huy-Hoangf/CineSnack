package com.cinesnack.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class KhoThongBao {

    private final JdbcTemplate truyVan;

    public KhoThongBao(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record ThongBao(
        String maGiamGia,
        String tieuDe,
        String loaiGiam,
        BigDecimal giaTri,
        BigDecimal donToiThieu,
        BigDecimal giamToiDa,
        LocalDateTime ketThuc,
        boolean daDoc,
        String noiDung,
        String maDon,
        String loaiThongBao
    ) {
        public ThongBao(
            String maGiamGia,
            String tieuDe,
            String loaiGiam,
            BigDecimal giaTri,
            BigDecimal donToiThieu,
            BigDecimal giamToiDa,
            LocalDateTime ketThuc,
            boolean daDoc
        ) {
            this(
                maGiamGia,
                tieuDe,
                loaiGiam,
                giaTri,
                donToiThieu,
                giamToiDa,
                ketThuc,
                daDoc,
                null,
                null,
                null
            );
        }
    }

    // Thong bao duoc suy ra tu chien dich con hieu luc, khong can scheduler.
    public List<ThongBao> layThongBao(
        long maNguoiDung,
        BigDecimal tongChiTieu,
        LocalDateTime hienTai
    ) {
        var ketQua = new java.util.ArrayList<>(
            truyVan.query(
                """
                SELECT m.ma,m.ten_chuong_trinh,m.loai,m.gia_tri,m.don_toi_thieu,m.giam_toi_da,m.ket_thuc,
                  CASE WHEN d.nguoi_dung_id IS NULL THEN 0 ELSE 1 END AS da_doc
                FROM MA_GIAM_GIA m
                LEFT JOIN HANG_THANH_VIEN h ON h.ma_hang=m.hang_toi_thieu
                LEFT JOIN THONG_BAO_DA_DOC d ON d.ma_giam_gia=m.ma AND d.nguoi_dung_id=?
                WHERE m.gui_thong_bao=1 AND m.dang_hoat_dong=1 AND m.bat_dau<=? AND m.ket_thuc>?
                  AND (m.hang_toi_thieu IS NULL OR h.chi_tieu_toi_thieu<=?)
                  AND m.gioi_han_luot > (SELECT COUNT_BIG(*) FROM DON_HANG dh WHERE dh.ma_giam_gia=m.ma
                    AND (dh.trang_thai='DA_THANH_TOAN' OR (dh.trang_thai='CHO_THANH_TOAN' AND dh.het_han_luc>?)))
                  AND (m.gioi_han_moi_nguoi IS NULL OR m.gioi_han_moi_nguoi > (
                    SELECT COUNT_BIG(*) FROM DON_HANG dh WHERE dh.ma_giam_gia=m.ma AND dh.nguoi_dung_id=?
                      AND (dh.trang_thai='DA_THANH_TOAN' OR (dh.trang_thai='CHO_THANH_TOAN' AND dh.het_han_luc>?))))
                ORDER BY m.bat_dau DESC,m.ma
                """,
                (dong, viTri) ->
                    new ThongBao(
                        dong.getString("ma"),
                        dong.getString("ten_chuong_trinh"),
                        dong.getString("loai"),
                        dong.getBigDecimal("gia_tri"),
                        dong.getBigDecimal("don_toi_thieu"),
                        dong.getBigDecimal("giam_toi_da"),
                        dong.getTimestamp("ket_thuc").toLocalDateTime(),
                        dong.getBoolean("da_doc")
                    ),
                maNguoiDung,
                hienTai,
                hienTai,
                tongChiTieu,
                hienTai,
                maNguoiDung,
                hienTai
            )
        );
        ketQua.addAll(
            truyVan.query(
                """
                SELECT TOP(100) t.*,d.ma_don_hang FROM THONG_BAO_DON_HANG t JOIN DON_HANG d ON d.don_hang_id=t.don_hang_id
                WHERE d.nguoi_dung_id=? ORDER BY t.thong_bao_id DESC
                """,
                (dong, viTri) ->
                    new ThongBao(
                        "DON:" + dong.getLong("thong_bao_id"),
                        dong.getString("tieu_de"),
                        "THONG_BAO",
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null,
                        dong.getTimestamp("doc_luc") != null,
                        dong.getString("noi_dung"),
                        dong.getString("ma_don_hang"),
                        dong.getString("loai")
                    ),
                maNguoiDung
            )
        );
        return List.copyOf(ketQua);
    }

    @Transactional
    public void danhDauDaDoc(String maGiamGia, long maNguoiDung, LocalDateTime hienTai) {
        if (maGiamGia.startsWith("DON:")) {
            long ma = Long.parseLong(maGiamGia.substring(4));
            truyVan.update(
                """
                UPDATE t SET doc_luc=? FROM THONG_BAO_DON_HANG t JOIN DON_HANG d ON d.don_hang_id=t.don_hang_id
                WHERE t.thong_bao_id=? AND d.nguoi_dung_id=? AND t.doc_luc IS NULL
                """,
                hienTai,
                ma,
                maNguoiDung
            );
            return;
        }
        truyVan.update(
            """
            INSERT INTO THONG_BAO_DA_DOC(ma_giam_gia,nguoi_dung_id,doc_luc)
            SELECT ?,?,? WHERE NOT EXISTS (
                SELECT 1 FROM THONG_BAO_DA_DOC WITH (UPDLOCK,HOLDLOCK)
                WHERE ma_giam_gia=? AND nguoi_dung_id=?
            )
            """,
            maGiamGia,
            maNguoiDung,
            hienTai,
            maGiamGia,
            maNguoiDung
        );
    }

    @Transactional
    public void danhDauTatCa(long maNguoiDung, BigDecimal chiTieu, LocalDateTime hienTai) {
        truyVan.update("""
            UPDATE t SET doc_luc=? FROM THONG_BAO_DON_HANG t JOIN DON_HANG d ON d.don_hang_id=t.don_hang_id
            WHERE d.nguoi_dung_id=? AND t.doc_luc IS NULL
            """,hienTai,maNguoiDung);
        for (var thongBao : layThongBao(maNguoiDung, chiTieu, hienTai))
            if (!thongBao.daDoc()) danhDauDaDoc(thongBao.maGiamGia(), maNguoiDung, hienTai);
    }
}

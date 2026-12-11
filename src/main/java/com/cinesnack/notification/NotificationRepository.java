package com.cinesnack.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class NotificationRepository {
    private final JdbcTemplate truyVan;

    public NotificationRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record ThongBao(String maGiamGia, String tieuDe, String loaiGiam,
        BigDecimal giaTri, BigDecimal donToiThieu, BigDecimal giamToiDa,
        LocalDateTime ketThuc, boolean daDoc) {}

    // Thong bao duoc suy ra tu chien dich con hieu luc, khong can scheduler.
    public List<ThongBao> layThongBao(long maNguoiDung, BigDecimal tongChiTieu, LocalDateTime hienTai) {
        return truyVan.query("""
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
            """, (dong, viTri) -> new ThongBao(dong.getString("ma"),dong.getString("ten_chuong_trinh"),
                dong.getString("loai"),dong.getBigDecimal("gia_tri"),dong.getBigDecimal("don_toi_thieu"),
                dong.getBigDecimal("giam_toi_da"),dong.getTimestamp("ket_thuc").toLocalDateTime(),
                dong.getBoolean("da_doc")), maNguoiDung,hienTai,hienTai,tongChiTieu,hienTai,maNguoiDung,hienTai);
    }

    @Transactional
    public void danhDauDaDoc(String maGiamGia, long maNguoiDung, LocalDateTime hienTai) {
        truyVan.update("""
            INSERT INTO THONG_BAO_DA_DOC(ma_giam_gia,nguoi_dung_id,doc_luc)
            SELECT ?,?,? WHERE NOT EXISTS (
                SELECT 1 FROM THONG_BAO_DA_DOC WITH (UPDLOCK,HOLDLOCK)
                WHERE ma_giam_gia=? AND nguoi_dung_id=?
            )
            """, maGiamGia,maNguoiDung,hienTai,maGiamGia,maNguoiDung);
    }
}

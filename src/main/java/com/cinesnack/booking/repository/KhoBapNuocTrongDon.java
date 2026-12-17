package com.cinesnack.booking.repository;

import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.KhoDonHang.MonChoNhan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoBapNuocTrongDon {

    private final JdbcTemplate truyVan;

    public KhoBapNuocTrongDon(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public void themBapNuoc(
        long maDon,
        Long maSanPham,
        Long maCombo,
        String ten,
        int soLuong,
        BigDecimal gia
    ) {
        int n = truyVan.update(
            """
            INSERT INTO CHI_TIET_HOA_DON_BONG_NUOC(don_hang_id,san_pham_id,combo_id,ten_luc_mua,so_luong,don_gia,trang_thai_phuc_vu)
            VALUES(?,?,?,?,?,?,'CHO_THANH_TOAN')
            """,
            maDon,
            maSanPham,
            maCombo,
            ten,
            soLuong,
            gia
        );
        if (n != 1) throw new IllegalStateException("Không tạo được chi tiết bắp nước");
        if (maCombo != null) truyVan.update(
            """
            UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET thanh_phan_luc_mua=(
                SELECT p.san_pham_id AS productId,p.ten_san_pham AS name,c.so_luong AS quantity
                FROM COMBO_SAN_PHAM c JOIN SAN_PHAM p ON p.san_pham_id=c.san_pham_id
                WHERE c.combo_id=? ORDER BY p.san_pham_id FOR JSON PATH)
            WHERE don_hang_id=? AND combo_id=? AND thanh_phan_luc_mua IS NULL
            """,
            maCombo,
            maDon,
            maCombo
        );
    }

    public List<MatHangTrongDon> layBapNuoc(long maDon) {
        return truyVan.query(
            "SELECT c.* FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=? ORDER BY c.chi_tiet_id",
            (d, i) ->
                new MatHangTrongDon(
                    d.getLong("chi_tiet_id"),
                    d.getObject("san_pham_id", Long.class),
                    d.getObject("combo_id", Long.class),
                    d.getString("ten_luc_mua"),
                    d.getInt("so_luong"),
                    d.getBigDecimal("don_gia"),
                    d.getString("trang_thai_phuc_vu"),
                    d.getString("thanh_phan_luc_mua")
                ),
            maDon
        );
    }

    public int giaoBapNuoc(String maDon, long chiTietId, long nhanVienId, LocalDateTime luc) {
        return truyVan.update(
            """
            UPDATE c SET trang_thai_phuc_vu='DA_NHAN',nhan_luc=?,nhan_vien_giao_id=?
            FROM CHI_TIET_HOA_DON_BONG_NUOC c
            JOIN DON_HANG d ON d.don_hang_id=c.don_hang_id
            JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
            WHERE d.ma_don_hang=? AND c.chi_tiet_id=? AND c.trang_thai_phuc_vu='CHO_NHAN'
              AND d.trang_thai='DA_THANH_TOAN' AND h.trang_thai='DA_THANH_TOAN'
            """,
            luc,
            nhanVienId,
            maDon,
            chiTietId
        );
    }

    public int giaoTheoHoaDon(String ma, long maNhanVien, LocalDateTime hienTai) {
        truyVan.queryForList(
            """
            SELECT don_hang_id FROM DON_HANG WITH (UPDLOCK,HOLDLOCK)
            WHERE don_hang_id=(SELECT don_hang_id FROM HOA_DON_BONG_NUOC WHERE ma_hoa_don=?)
            """,
            ma
        );
        return truyVan.update(
            """
            UPDATE c SET trang_thai_phuc_vu='DA_NHAN',nhan_luc=?,nhan_vien_giao_id=?
            FROM CHI_TIET_HOA_DON_BONG_NUOC c
            JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
            JOIN DON_HANG d ON d.don_hang_id=c.don_hang_id AND d.don_hang_id=h.don_hang_id
            WHERE h.ma_hoa_don=? AND c.trang_thai_phuc_vu='CHO_NHAN'
              AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN'
            """,
            hienTai,
            maNhanVien,
            ma
        );
    }

    public List<MonChoNhan> choNhanBapNuoc() {
        return truyVan.query(
            """
            SELECT TOP(100) d.ma_don_hang,d.email_nhan_ve,c.chi_tiet_id,c.ten_luc_mua,c.so_luong
            FROM CHI_TIET_HOA_DON_BONG_NUOC c
            JOIN DON_HANG d ON d.don_hang_id=c.don_hang_id
            JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
            WHERE c.trang_thai_phuc_vu='CHO_NHAN' AND d.trang_thai='DA_THANH_TOAN'
              AND h.trang_thai='DA_THANH_TOAN'
            ORDER BY d.tao_luc,c.chi_tiet_id
            """,
            (r, i) ->
                new MonChoNhan(
                    r.getString(1),
                    r.getString(2),
                    r.getLong(3),
                    r.getString(4),
                    r.getInt(5)
                )
        );
    }
}

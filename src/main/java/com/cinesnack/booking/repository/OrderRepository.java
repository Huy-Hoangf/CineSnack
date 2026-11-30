package com.cinesnack.booking.repository;

import com.cinesnack.booking.entity.*;
import com.cinesnack.common.support.Codes;
import com.cinesnack.common.support.Sql;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {

    private final JdbcTemplate truyVan;

    public OrderRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public Order timVaKhoa(String ma) {
        return timTheoMa(
            "SELECT * FROM DON_HANG WITH (UPDLOCK, HOLDLOCK) WHERE ma_don_hang = ?",
            ma
        );
    }

    public Order timTheoMa(String ma) {
        return timTheoMa("SELECT * FROM DON_HANG WHERE ma_don_hang = ?", ma);
    }

    private Order timTheoMa(String sql, String ma) {
        var ds = truyVan.query(sql, (dong, viTri) -> docDonHang(dong), ma);
        return ds.isEmpty() ? null : ds.get(0);
    }

    public List<Order> layDanhSach(long maNguoiDung, int trang, int kichThuoc) {
        return truyVan.query(
            "SELECT * FROM DON_HANG WHERE nguoi_dung_id=? ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (dong, viTri) -> docDonHang(dong),
            maNguoiDung,
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public List<Order> layDanhSachKhach(
        Set<String> maDon,
        int trang,
        int kichThuoc
    ) {
        if (maDon.isEmpty()) return List.of();

        String placeholders = String.join(
            ",",
            Collections.nCopies(maDon.size(), "?")
        );
        List<Object> thamSo = new ArrayList<>(maDon);
        thamSo.add((long) trang * kichThuoc);
        thamSo.add(kichThuoc);
        return truyVan.query(
            "SELECT * FROM DON_HANG WHERE nguoi_dung_id IS NULL AND ma_don_hang IN (" +
                placeholders +
                ") ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (dong, viTri) -> docDonHang(dong),
            thamSo.toArray()
        );
    }

    public List<Order> layTatCa(int trang, int kichThuoc) {
        return layTatCa("", "", trang, kichThuoc);
    }

    public List<Order> layTatCa(
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        return truyVan.query(
            """
            SELECT * FROM DON_HANG
            WHERE (?='' OR trang_thai=?) AND (ma_don_hang LIKE ? OR email_nhan_ve LIKE ?)
            ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (dong, viTri) -> docDonHang(dong),
            trangThai,
            trangThai,
            "%" + tuTim + "%",
            "%" + tuTim + "%",
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public long taoDonHang(
        Long maNguoiDung,
        String ma,
        String email,
        BigDecimal tong,
        LocalDateTime hetHan,
        LocalDateTime hienTai
    ) {
        return Sql.themVaLayMa(
            truyVan,
            """
            INSERT INTO DON_HANG(nguoi_dung_id,ma_don_hang,email_nhan_ve,tong_tien,trang_thai,het_han_luc,tao_luc)
            OUTPUT INSERTED.don_hang_id VALUES(?,?,?,?,'CHO_THANH_TOAN',?,?)
            """,
            maNguoiDung,
            ma,
            email,
            tong,
            hetHan,
            hienTai
        );
    }

    public void luuGiamGia(long id, String code, BigDecimal amount) {
        truyVan.update("UPDATE DON_HANG SET ma_giam_gia=?,tien_giam=? WHERE don_hang_id=?", code, amount, id);
    }

    public boolean gheDaDuocDat(long maSuat, long maGhe) {
        Integer n = truyVan.queryForObject(
            "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND ghe_id=? AND trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN','DA_SOAT')",
            Integer.class,
            maSuat,
            maGhe
        );
        return n != null && n > 0;
    }

    public void themVe(long maDon, long maSuat, long maGhe, BigDecimal gia) {
        int n = truyVan.update(
            """
            INSERT INTO VE(don_hang_id,suat_chieu_id,ghe_id,phong_id,ma_ve,don_gia,trang_thai)
            SELECT ?,s.suat_chieu_id,?,s.phong_id,?,?,'CHO_THANH_TOAN'
            FROM SUAT_CHIEU s WHERE s.suat_chieu_id=?
            """,
            maDon,
            maGhe,
            Codes.taoMa("VE"),
            gia,
            maSuat
        );
        if (n != 1) throw new IllegalStateException("Thiếu suất chiếu");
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
        if (n != 1) throw new IllegalStateException(
            "Không tạo được chi tiết bắp nước"
        );
    }

    public List<Ticket> layVe(long maDon) {
        return truyVan.query(
            """
            SELECT v.*,g.ma_ghe,p.ten_phim,r.ten_phong,s.bat_dau FROM VE v
            JOIN GHE g ON g.ghe_id=v.ghe_id
            JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
            JOIN PHIM p ON p.phim_id=s.phim_id
            JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE v.don_hang_id=? ORDER BY v.ve_id
            """,
            (d, i) ->
                new Ticket(
                    d.getLong("ve_id"),
                    d.getLong("suat_chieu_id"),
                    d.getLong("ghe_id"),
                    d.getString("ma_ghe"),
                    d.getString("ma_ve"),
                    d.getBigDecimal("don_gia"),
                    d.getString("trang_thai"),
                    d.getString("ten_phim"),
                    d.getString("ten_phong"),
                    Sql.docThoiGian(d, "bat_dau").atOffset(
                        ZoneOffset.ofHours(7)
                    ),
                    d.getTimestamp("in_ve_luc") != null
                ),
            maDon
        );
    }

    public List<OrderItem> layBapNuoc(long maDon) {
        return truyVan.query(
            "SELECT c.* FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=? ORDER BY c.chi_tiet_id",
            (d, i) ->
                new OrderItem(
                    d.getLong("chi_tiet_id"),
                    d.getObject("san_pham_id", Long.class),
                    d.getObject("combo_id", Long.class),
                    d.getString("ten_luc_mua"),
                    d.getInt("so_luong"),
                    d.getBigDecimal("don_gia"),
                    d.getString("trang_thai_phuc_vu")
                ),
            maDon
        );
    }

    public BigDecimal tinhTongChiTiet(long maDon) {
        return truyVan.queryForObject(
            """
            SELECT COALESCE((SELECT SUM(v.don_gia) FROM VE v WHERE v.don_hang_id=?),0)
                 + COALESCE((SELECT SUM(c.so_luong*c.don_gia) FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=?),0)
                 - (SELECT tien_giam FROM DON_HANG WHERE don_hang_id=?)
            """,
            BigDecimal.class,
            maDon,
            maDon,
            maDon
        );
    }

    public boolean coTheThanhToan(long maDon, LocalDateTime luc) {
        Integer sai = truyVan.queryForObject(
            """
            SELECT
            (SELECT COUNT(*) FROM VE v
             JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id JOIN GHE g ON g.ghe_id=v.ghe_id
             JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id JOIN PHIM p ON p.phim_id=s.phim_id
             WHERE v.don_hang_id=? AND (v.trang_thai<>'CHO_THANH_TOAN' OR s.trang_thai<>'SAP_CHIEU' OR s.bat_dau<=? OR g.phong_id<>s.phong_id OR g.trang_thai<>'HOAT_DONG' OR r.trang_thai<>'HOAT_DONG' OR p.trang_thai<>'DANG_CHIEU'))
            + (SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC c
               WHERE c.don_hang_id=? AND c.trang_thai_phuc_vu<>'CHO_THANH_TOAN')
            """,
            Integer.class,
            maDon,
            luc,
            maDon
        );
        Integer n = truyVan.queryForObject(
            """
            SELECT (SELECT COUNT(*) FROM VE v WHERE v.don_hang_id=?)
                 + (SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=?)
            """,
            Integer.class,
            maDon,
            maDon
        );
        return sai != null && sai == 0 && n != null && n > 0;
    }

    public int doiTrangThai(long maDon, String cu, String moi) {
        return truyVan.update(
            "UPDATE DON_HANG SET trang_thai=? WHERE don_hang_id=? AND trang_thai=?",
            moi,
            maDon,
            cu
        );
    }

    public void xacNhanChiTietDaThanhToan(long maDon) {
        doiChiTiet(maDon, "DA_THANH_TOAN", "CHO_NHAN");
    }

    public int giaoBapNuoc(
        String maDon,
        long chiTietId,
        long nhanVienId,
        LocalDateTime luc
    ) {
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

    public int giaoTheoHoaDon(String code, long staffId, LocalDateTime now) {
        return truyVan.update(
            """
            UPDATE c SET trang_thai_phuc_vu='DA_NHAN',nhan_luc=?,nhan_vien_giao_id=?
            FROM CHI_TIET_HOA_DON_BONG_NUOC c
            JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
            JOIN DON_HANG d ON d.don_hang_id=c.don_hang_id AND d.don_hang_id=h.don_hang_id
            WHERE h.ma_hoa_don=? AND c.trang_thai_phuc_vu='CHO_NHAN'
              AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN'
            """,
            now, staffId, code
        );
    }

    public record Pickup(
        String orderCode,
        String email,
        long itemId,
        String name,
        int quantity
    ) {}

    public List<Pickup> choNhanBapNuoc() {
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
                new Pickup(
                    r.getString(1),
                    r.getString(2),
                    r.getLong(3),
                    r.getString(4),
                    r.getInt(5)
                )
        );
    }

    public void dongChiTiet(long maDon, String trangThai) {
        doiChiTiet(maDon, trangThai, trangThai);
    }

    private void doiChiTiet(long maDon, String ve, String bap) {
        truyVan.update(
            "UPDATE VE SET trang_thai=? WHERE don_hang_id=? AND trang_thai='CHO_THANH_TOAN'",
            ve,
            maDon
        );
        truyVan.update(
            "UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET trang_thai_phuc_vu=? WHERE don_hang_id=? AND trang_thai_phuc_vu='CHO_THANH_TOAN'",
            bap,
            maDon
        );
    }

    public List<String> layMaDonHetHan(LocalDateTime luc) {
        return truyVan.queryForList(
            "SELECT TOP(100) ma_don_hang FROM DON_HANG WHERE trang_thai='CHO_THANH_TOAN' AND het_han_luc<=? ORDER BY het_han_luc,don_hang_id",
            String.class,
            luc
        );
    }

    private Order docDonHang(ResultSet d) throws SQLException {
        return new Order(
            d.getLong("don_hang_id"),
            d.getObject("nguoi_dung_id", Long.class),
            d.getString("ma_don_hang"),
            d.getString("email_nhan_ve"),
            d.getBigDecimal("tong_tien"),
            d.getString("trang_thai"),
            Sql.docThoiGian(d, "het_han_luc"),
            Sql.docThoiGian(d, "tao_luc"),
            d.getString("ma_giam_gia"),
            d.getBigDecimal("tien_giam")
        );
    }
}

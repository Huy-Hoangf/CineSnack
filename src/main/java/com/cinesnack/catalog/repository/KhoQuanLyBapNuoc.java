package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.MatHangQuanTri;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class KhoQuanLyBapNuoc {

    private final JdbcTemplate truyVan;

    public KhoQuanLyBapNuoc(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<MatHangQuanTri> danhSach() {
        var cacSanPham = truyVan.query(
            "SELECT san_pham_id,ten_san_pham,gia_ban,trang_thai,loai_san_pham FROM SAN_PHAM ORDER BY san_pham_id",
            (dong, viTri) -> anhXa(dong, true)
        );
        cacSanPham.addAll(
            truyVan.query(
                "SELECT combo_id,ten_combo,gia_ban,trang_thai FROM COMBO ORDER BY combo_id",
                (dong, viTri) -> anhXa(dong, false)
            )
        );
        return cacSanPham;
    }

    public MatHangQuanTri taoMatHang(
        boolean laSanPham,
        String ten,
        String loaiSanPham,
        BigDecimal gia,
        String trangThai
    ) {
        String cauLenh = laSanPham
            ? "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) VALUES(?,?,?,?)"
            : "INSERT INTO COMBO(ten_combo,gia_ban,trang_thai) VALUES(?,?,?)";
        String cotMa = laSanPham ? "san_pham_id" : "combo_id";
        var khoa = new GeneratedKeyHolder();
        truyVan.update(ketNoi -> {
            var lenh = ketNoi.prepareStatement(cauLenh, new String[] { cotMa });
            lenh.setString(1, ten);
            if (laSanPham) {
                lenh.setString(2, loaiSanPham);
                lenh.setBigDecimal(3, gia);
                lenh.setString(4, trangThai);
            } else {
                lenh.setBigDecimal(2, gia);
                lenh.setString(3, trangThai);
            }
            return lenh;
        }, khoa);
        return tim(laSanPham, khoa.getKey().longValue());
    }

    public MatHangQuanTri capNhatMatHang(
        boolean laSanPham,
        long maSo,
        String ten,
        String loaiSanPham,
        BigDecimal gia,
        String trangThai
    ) {
        int dem = laSanPham
            ? truyVan.update(
                  "UPDATE SAN_PHAM SET ten_san_pham=COALESCE(?,ten_san_pham),loai_san_pham=COALESCE(?,loai_san_pham),gia_ban=?,trang_thai=? WHERE san_pham_id=?",
                  ten,
                  loaiSanPham,
                  gia,
                  trangThai,
                  maSo
              )
            : truyVan.update(
                  "UPDATE COMBO SET ten_combo=COALESCE(?,ten_combo),gia_ban=?,trang_thai=? WHERE combo_id=?",
                  ten,
                  gia,
                  trangThai,
                  maSo
              );
        return dem == 1 ? tim(laSanPham, maSo) : null;
    }

    public boolean daDuocDatTrongDon(boolean laSanPham, long maSo) {
        String column = laSanPham ? "san_pham_id" : "combo_id";
        Integer dem = truyVan.queryForObject(
            "SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE " + column + "=?",
            Integer.class,
            maSo
        );
        return dem != null && dem > 0;
    }

    public boolean daDungTrongCombo(long maSanPham) {
        Integer dem = truyVan.queryForObject(
            "SELECT COUNT(*) FROM COMBO_SAN_PHAM WHERE san_pham_id=?",
            Integer.class,
            maSanPham
        );
        return dem != null && dem > 0;
    }

    public void xoaChiTietCombo(long comboId) {
        truyVan.update("DELETE FROM COMBO_SAN_PHAM WHERE combo_id=?", comboId);
    }

    public int xoaMatHang(boolean laSanPham, long maSo) {
        return laSanPham
            ? truyVan.update("DELETE FROM SAN_PHAM WHERE san_pham_id=?", maSo)
            : truyVan.update("DELETE FROM COMBO WHERE combo_id=?", maSo);
    }

    private MatHangQuanTri tim(boolean laSanPham, long maSo) {
        String cauLenh = laSanPham
            ? "SELECT san_pham_id,ten_san_pham,gia_ban,trang_thai,loai_san_pham FROM SAN_PHAM WHERE san_pham_id=?"
            : "SELECT combo_id,ten_combo,gia_ban,trang_thai FROM COMBO WHERE combo_id=?";
        return truyVan.queryForObject(cauLenh, (dong, viTri) -> anhXa(dong, laSanPham), maSo);
    }

    private MatHangQuanTri anhXa(ResultSet dong, boolean laSanPham) throws SQLException {
        return new MatHangQuanTri(
            dong.getLong(1),
            laSanPham ? "PRODUCT" : "COMBO",
            dong.getString(2),
            dong.getBigDecimal(3),
            dong.getString(4),
            laSanPham ? dong.getString(5) : null
        );
    }
}

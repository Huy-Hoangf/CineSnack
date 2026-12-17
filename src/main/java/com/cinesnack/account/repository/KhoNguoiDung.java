package com.cinesnack.account.repository;

import com.cinesnack.account.entity.NguoiDung;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoNguoiDung {

    private final JdbcTemplate truyVan;

    public KhoNguoiDung(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public void taoKhachHang(String hoTen, String thuDienTu, String matKhauHash) {
        truyVan.update(
            """
            INSERT INTO NGUOI_DUNG (ho_ten, email, mat_khau_hash, vai_tro, trang_thai)
            VALUES (?, ?, ?, 'KHACH_HANG', 'HOAT_DONG')
            """,
            hoTen,
            thuDienTu,
            matKhauHash
        );
    }

    public NguoiDung timTheoThuDienTu(String thuDienTu) {
        var dsNguoiDung = truyVan.query(
            """
            SELECT nguoi_dung_id, email, mat_khau_hash, vai_tro, trang_thai
            FROM NGUOI_DUNG WHERE email = ?
            """,
            (dong, viTri) ->
                new NguoiDung(
                    dong.getLong("nguoi_dung_id"),
                    dong.getString("email"),
                    dong.getString("mat_khau_hash"),
                    dong.getString("vai_tro"),
                    dong.getString("trang_thai")
                ),
            thuDienTu
        );
        return dsNguoiDung.isEmpty() ? null : dsNguoiDung.get(0);
    }
}

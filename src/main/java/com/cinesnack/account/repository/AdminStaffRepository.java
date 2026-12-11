package com.cinesnack.account.repository;

import com.cinesnack.account.dto.StaffAccount;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminStaffRepository {

    private final JdbcTemplate truyVan;

    public AdminStaffRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    private StaffAccount docNhanVien(java.sql.ResultSet r)
        throws java.sql.SQLException {
        return new StaffAccount(
            r.getLong("nguoi_dung_id"),
            r.getString("ho_ten"),
            r.getString("email"),
            r.getString("vai_tro"),
            r.getString("trang_thai")
        );
    }

    public List<StaffAccount> danhSach() {
        return truyVan.query(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE vai_tro IN ('NHAN_VIEN','QUAN_TRI') ORDER BY nguoi_dung_id DESC",
            (r, i) -> docNhanVien(r)
        );
    }

    public StaffAccount timTheoThuDienTu(String email) {
        return truyVan.queryForObject(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE email=?",
            (r, i) -> docNhanVien(r),
            email
        );
    }

    public StaffAccount timTheoMa(long id) {
        return truyVan.queryForObject(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE nguoi_dung_id=?",
            (r, i) -> docNhanVien(r),
            id
        );
    }

    public void taoNhanVien(String name, String email, String hash, String role) {
        truyVan.update(
            "INSERT INTO NGUOI_DUNG(ho_ten,email,mat_khau_hash,vai_tro,trang_thai) VALUES(?,?,?,?,'HOAT_DONG')",
            name,
            email,
            hash,
            role
        );
    }

    public int doiTrangThai(long id, String status) {
        return truyVan.update(
            "UPDATE NGUOI_DUNG SET trang_thai=? WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'",
            status,
            id
        );
    }
}

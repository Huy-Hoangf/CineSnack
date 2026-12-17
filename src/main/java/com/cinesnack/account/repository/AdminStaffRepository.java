package com.cinesnack.account.repository;

import com.cinesnack.account.dto.StaffAccount;
import java.util.List;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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
                r.getString("trang_thai"));
    }

    public List<StaffAccount> danhSach() {
        return truyVan.query(
                "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE vai_tro IN ('NHAN_VIEN','QUAN_TRI') ORDER BY nguoi_dung_id DESC",
                (r, i) -> docNhanVien(r));
    }

    public List<StaffAccount> danhSach(String tuTim, int trang, int soLuong) {
        return truyVan.query("""
                SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG
                WHERE vai_tro IN ('NHAN_VIEN','QUAN_TRI') AND (CHARINDEX(?,ho_ten)>0 OR CHARINDEX(?,email)>0 OR ?='')
                ORDER BY nguoi_dung_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
                """, (dong, viTri) -> docNhanVien(dong), tuTim, tuTim, tuTim, (long) trang * soLuong, soLuong);
    }

    @Transactional
    public int doiTrangThaiCoNhatKy(long maNhanVien, String trangThai, long maQuanTri) {
        return thayDoiCoNhatKy(maNhanVien, "trang_thai", trangThai, maQuanTri,
                "HOAT_DONG".equals(trangThai) ? "MO_KHOA" : "KHOA");
    }

    @Transactional
    public int doiHoTen(long maNhanVien, String hoTen, long maQuanTri) {
        return thayDoiCoNhatKy(maNhanVien, "ho_ten", hoTen, maQuanTri, "SUA_TEN");
    }

    private int thayDoiCoNhatKy(long maNhanVien, String cot, String giaTriMoi, long maQuanTri, String hanhDong) {
        // Column names are private constants from the two methods above, never request
        // input.
        var ds = truyVan.query(
                "SELECT " + cot
                        + " FROM NGUOI_DUNG WITH (UPDLOCK,HOLDLOCK) WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'",
                (dong, viTri) -> dong.getString(1), maNhanVien);
        if (ds.isEmpty())
            return 0;
        if (ds.get(0).equals(giaTriMoi))
            return 1;
        truyVan.update("UPDATE NGUOI_DUNG SET " + cot + "=? WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'", giaTriMoi,
                maNhanVien);
        truyVan.update("""
                INSERT INTO LICH_SU_NHAN_VIEN(nhan_vien_id,quan_tri_id,hanh_dong,gia_tri_cu,gia_tri_moi)
                VALUES(?,?,?,?,?)
                """, maNhanVien, maQuanTri, hanhDong, ds.get(0), giaTriMoi);
        return 1;
    }

    public record NhatKy(long id, long adminId, String action, String oldValue, String newValue,
            OffsetDateTime createdAt) {
    }

    public List<NhatKy> lichSu(long maNhanVien) {
        return truyVan.query("""
                SELECT TOP (20) nhat_ky_id,quan_tri_id,hanh_dong,gia_tri_cu,gia_tri_moi,thuc_hien_luc
                FROM LICH_SU_NHAN_VIEN WHERE nhan_vien_id=? ORDER BY nhat_ky_id DESC
                """, (dong, viTri) -> new NhatKy(dong.getLong("nhat_ky_id"), dong.getLong("quan_tri_id"),
                dong.getString("hanh_dong"), dong.getString("gia_tri_cu"), dong.getString("gia_tri_moi"),
                dong.getTimestamp("thuc_hien_luc").toLocalDateTime().atOffset(ZoneOffset.ofHours(7))), maNhanVien);
    }

    public StaffAccount timTheoThuDienTu(String email) {
        return truyVan.queryForObject(
                "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE email=?",
                (r, i) -> docNhanVien(r),
                email);
    }

    public StaffAccount timTheoMa(long id) {
        return truyVan.queryForObject(
                "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE nguoi_dung_id=?",
                (r, i) -> docNhanVien(r),
                id);
    }

    public void taoNhanVien(String name, String email, String hash, String role) {
        truyVan.update(
                "INSERT INTO NGUOI_DUNG(ho_ten,email,mat_khau_hash,vai_tro,trang_thai) VALUES(?,?,?,?,'HOAT_DONG')",
                name,
                email,
                hash,
                role);
    }

    public int doiTrangThai(long id, String status) {
        return truyVan.update(
                "UPDATE NGUOI_DUNG SET trang_thai=? WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'",
                status,
                id);
    }
}

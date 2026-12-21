package com.cinesnack.account.repository;

import com.cinesnack.account.dto.TaiKhoanNhanVien;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class KhoQuanLyNhanVien {

    private final JdbcTemplate truyVan;

    public KhoQuanLyNhanVien(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    private TaiKhoanNhanVien docNhanVien(java.sql.ResultSet r) throws java.sql.SQLException {
        return new TaiKhoanNhanVien(
            r.getLong("nguoi_dung_id"),
            r.getString("ho_ten"),
            r.getString("email"),
            r.getString("vai_tro"),
            r.getString("trang_thai")
        );
    }

    public List<TaiKhoanNhanVien> danhSach() {
        return truyVan.query(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE vai_tro IN ('NHAN_VIEN','QUAN_TRI') ORDER BY nguoi_dung_id DESC",
            (r, i) -> docNhanVien(r)
        );
    }

    public List<TaiKhoanNhanVien> danhSach(String tuTim, int trang, int soLuong) {
        return truyVan.query(
            """
            SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG
            WHERE vai_tro IN ('NHAN_VIEN','QUAN_TRI') AND (position(lower(?) in lower(ho_ten))>0 OR position(lower(?) in lower(email))>0 OR ?='')
            ORDER BY nguoi_dung_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (dong, viTri) -> docNhanVien(dong),
            tuTim,
            tuTim,
            tuTim,
            (long) trang * soLuong,
            soLuong
        );
    }

    @Transactional
    public int doiTrangThaiCoNhatKy(long maNhanVien, String trangThai, long maQuanTri) {
        return thayDoiCoNhatKy(
            maNhanVien,
            "trang_thai",
            trangThai,
            maQuanTri,
            "HOAT_DONG".equals(trangThai) ? "MO_KHOA" : "KHOA"
        );
    }

    @Transactional
    public int doiHoTen(long maNhanVien, String hoTen, long maQuanTri) {
        return thayDoiCoNhatKy(maNhanVien, "ho_ten", hoTen, maQuanTri, "SUA_TEN");
    }

    private int thayDoiCoNhatKy(
        long maNhanVien,
        String cot,
        String giaTriMoi,
        long maQuanTri,
        String hanhDong
    ) {
        // Tên cột chỉ lấy từ hai hàm nội bộ phía trên, không lấy từ request.
        var ds = truyVan.query(
            "SELECT " +
                cot +
                " FROM NGUOI_DUNG WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN' FOR UPDATE",
            (dong, viTri) -> dong.getString(1),
            maNhanVien
        );
        if (ds.isEmpty()) return 0;
        if (ds.get(0).equals(giaTriMoi)) return 1;
        truyVan.update(
            "UPDATE NGUOI_DUNG SET " + cot + "=? WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'",
            giaTriMoi,
            maNhanVien
        );
        truyVan.update(
            """
            INSERT INTO LICH_SU_NHAN_VIEN(nhan_vien_id,quan_tri_id,hanh_dong,gia_tri_cu,gia_tri_moi)
            VALUES(?,?,?,?,?)
            """,
            maNhanVien,
            maQuanTri,
            hanhDong,
            ds.get(0),
            giaTriMoi
        );
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(
            maQuanTri,java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).withNano(0),
            hanhDong+"_NHAN_VIEN","NGUOI_DUNG",Long.toString(maNhanVien),"Thay đổi "+cot+" từ "+ds.get(0)+" thành "+giaTriMoi+".");
        return 1;
    }

    public record NhatKy(
        @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("adminId") long maQuanTri,
        @com.fasterxml.jackson.annotation.JsonProperty("action") String hanhDong,
        @com.fasterxml.jackson.annotation.JsonProperty("oldValue") String giaTriCu,
        @com.fasterxml.jackson.annotation.JsonProperty("newValue") String giaTriMoi,
        @com.fasterxml.jackson.annotation.JsonProperty("createdAt") OffsetDateTime taoLuc
    ) {}

    public List<NhatKy> lichSu(long maNhanVien) {
        return truyVan.query(
            """
            SELECT nhat_ky_id,quan_tri_id,hanh_dong,gia_tri_cu,gia_tri_moi,thuc_hien_luc
            FROM LICH_SU_NHAN_VIEN WHERE nhan_vien_id=? ORDER BY nhat_ky_id DESC FETCH FIRST 20 ROWS ONLY
            """,
            (dong, viTri) ->
                new NhatKy(
                    dong.getLong("nhat_ky_id"),
                    dong.getLong("quan_tri_id"),
                    dong.getString("hanh_dong"),
                    dong.getString("gia_tri_cu"),
                    dong.getString("gia_tri_moi"),
                    dong
                        .getTimestamp("thuc_hien_luc")
                        .toLocalDateTime()
                        .atOffset(ZoneOffset.ofHours(7))
                ),
            maNhanVien
        );
    }

    public TaiKhoanNhanVien timTheoThuDienTu(String thuDienTu) {
        return truyVan.queryForObject(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE email=?",
            (r, i) -> docNhanVien(r),
            thuDienTu
        );
    }

    public TaiKhoanNhanVien timTheoMa(long maSo) {
        return truyVan.queryForObject(
            "SELECT nguoi_dung_id,ho_ten,email,vai_tro,trang_thai FROM NGUOI_DUNG WHERE nguoi_dung_id=?",
            (r, i) -> docNhanVien(r),
            maSo
        );
    }

    public void taoNhanVien(String ten, String thuDienTu, String hash, String vaiTro) {
        truyVan.update(
            "INSERT INTO NGUOI_DUNG(ho_ten,email,mat_khau_hash,vai_tro,trang_thai) VALUES(?,?,?,?,'HOAT_DONG')",
            ten,
            thuDienTu,
            hash,
            vaiTro
        );
    }

    public int doiTrangThai(long maSo, String trangThai) {
        return truyVan.update(
            "UPDATE NGUOI_DUNG SET trang_thai=? WHERE nguoi_dung_id=? AND vai_tro='NHAN_VIEN'",
            trangThai,
            maSo
        );
    }
}

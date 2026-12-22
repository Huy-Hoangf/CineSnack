package com.cinesnack.payment.repository;

import com.cinesnack.common.support.MaNghiepVu;
import com.cinesnack.common.support.TienIchSql;
import com.cinesnack.payment.entity.ThanhToan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoThanhToan {

    public record DoiSoatSePay(
        @com.fasterxml.jackson.annotation.JsonProperty("transactionId") String maGiaoDich,
        @com.fasterxml.jackson.annotation.JsonProperty("orderCode") String maDonHang,
        @com.fasterxml.jackson.annotation.JsonProperty("amount") BigDecimal soTien,
        @com.fasterxml.jackson.annotation.JsonProperty("expectedAmount") BigDecimal soTienDuKien,
        @com.fasterxml.jackson.annotation.JsonProperty("reason") String lyDo,
        @com.fasterxml.jackson.annotation.JsonProperty("receivedAt") OffsetDateTime nhanLuc
    ) {}

    public record LanGuiThu(
        @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("staffId") Long maNhanVien,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
        @com.fasterxml.jackson.annotation.JsonProperty("updatedAt") OffsetDateTime capNhatLuc
    ) {}

    private final JdbcTemplate truyVan;

    public KhoThanhToan(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public ThanhToan taoThanhToanTienMat(long maDonHang, BigDecimal soTien, LocalDateTime hienTai) {
        String ma = MaNghiepVu.taoMa("TM");
        long maSo = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO THANH_TOAN(don_hang_id, nha_cung_cap, ma_giao_dich, phuong_thuc, so_tien, trang_thai, thanh_toan_luc)
            OUTPUT INSERTED.thanh_toan_id VALUES (?, 'TAI_QUAY', ?, 'TIEN_MAT', ?, 'THANH_CONG', ?)
            """,
            maDonHang,
            ma,
            soTien,
            hienTai
        );
        return new ThanhToan(maSo, maDonHang, ma, "TIEN_MAT", soTien, "THANH_CONG", hienTai);
    }

    public ThanhToan taoThanhToanTienMat(
        long maDonHang,
        BigDecimal soTien,
        LocalDateTime hienTai,
        long nhanVienId,
        BigDecimal tienKhachDua,
        BigDecimal tienThua
    ) {
        String ma = MaNghiepVu.taoMa("TM");
        long maSo = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,
                trang_thai,thanh_toan_luc,nhan_vien_thanh_toan_id,tien_khach_dua,tien_thua)
            OUTPUT INSERTED.thanh_toan_id VALUES (?,'TAI_QUAY',?,'TIEN_MAT',?,'THANH_CONG',?,?,?,?)
            """,
            maDonHang,
            ma,
            soTien,
            hienTai,
            nhanVienId,
            tienKhachDua,
            tienThua
        );
        return new ThanhToan(
            maSo,
            maDonHang,
            ma,
            "TIEN_MAT",
            soTien,
            "THANH_CONG",
            hienTai,
            nhanVienId,
            tienKhachDua,
            tienThua
        );
    }

    public ThanhToan taoThanhToanChuyenKhoan(
        long maDonHang,
        BigDecimal soTien,
        String maGiaoDich,
        LocalDateTime hienTai
    ) {
        long maSo = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,trang_thai,thanh_toan_luc) OUTPUT INSERTED.thanh_toan_id VALUES(?,'DOI_SOAT_TAI_QUAY',?,'CHUYEN_KHOAN',?,'THANH_CONG',?)",
            maDonHang,
            maGiaoDich,
            soTien,
            hienTai
        );
        return new ThanhToan(
            maSo,
            maDonHang,
            maGiaoDich,
            "CHUYEN_KHOAN",
            soTien,
            "THANH_CONG",
            hienTai
        );
    }

    public boolean daNhanSePay(long idSePay) {
        return !truyVan
            .queryForList(
                "SELECT thanh_toan_id FROM THANH_TOAN WITH (UPDLOCK, HOLDLOCK) WHERE nha_cung_cap='SEPAY' AND ma_giao_dich=?",
                Long.class,
                Long.toString(idSePay)
            )
            .isEmpty();
    }

    public boolean daDoiSoatSePay(long idSePay) {
        return !truyVan
            .queryForList(
                "SELECT sepay_id FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?",
                Long.class,
                idSePay
            )
            .isEmpty();
    }

    public void luuDoiSoatSePay(
        long maSo,
        String ma,
        BigDecimal daNhan,
        BigDecimal giaTriDuKien,
        String lyDo,
        LocalDateTime hienTai
    ) {
        truyVan.update(
            """
            INSERT INTO SEPAY_DOI_SOAT(sepay_id,ma_don_hang,so_tien_nhan,tong_tien_don,ly_do,nhan_luc)
            SELECT ?,?,?,?,?,?
            WHERE NOT EXISTS (SELECT 1 FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?)
            """,
            maSo,
            ma,
            daNhan,
            giaTriDuKien,
            lyDo,
            hienTai,
            maSo
        );
    }

    public void xoaDoiSoatSePay(long maSo, String ma) {
        truyVan.update("DELETE FROM SEPAY_DOI_SOAT WHERE sepay_id=? AND ma_don_hang=?", maSo, ma);
    }

    public List<DoiSoatSePay> layDoiSoatSePay(int trang, int kichThuoc, String tuKhoaTim) {
        return truyVan.query(
            """
            SELECT sepay_id,ma_don_hang,so_tien_nhan,tong_tien_don,ly_do,nhan_luc
            FROM SEPAY_DOI_SOAT
            WHERE CHARINDEX(?,ma_don_hang)>0 OR CHARINDEX(?,CONVERT(VARCHAR(20),sepay_id))>0 OR ?=''
            ORDER BY nhan_luc DESC, sepay_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (dong, viTri) ->
                new DoiSoatSePay(
                    dong.getString("sepay_id"),
                    dong.getString("ma_don_hang"),
                    dong.getBigDecimal("so_tien_nhan"),
                    dong.getBigDecimal("tong_tien_don"),
                    dong.getString("ly_do"),
                    TienIchSql.docThoiGian(dong, "nhan_luc").atOffset(ZoneOffset.ofHours(7))
                ),
            tuKhoaTim,
            tuKhoaTim,
            tuKhoaTim,
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public void choGuiHoaDon(long maDon, LocalDateTime hienTai) {
        truyVan.update(
            """
            INSERT INTO LICH_SU_GUI_HOA_DON(don_hang_id,trang_thai,tao_luc,cap_nhat_luc)
            VALUES (?,'PENDING',?,?)
            """,
            maDon,
            hienTai,
            hienTai
        );
    }

    public List<String> layMaDonChoGui(int gioiHan) {
        return truyVan.queryForList(
            """
            SELECT TOP (?) d.ma_don_hang FROM LICH_SU_GUI_HOA_DON h
            JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
            WHERE h.trang_thai='PENDING' AND d.trang_thai='DA_THANH_TOAN'
              AND d.email_nhan_ve IS NOT NULL AND LEN(LTRIM(RTRIM(d.email_nhan_ve)))>0
              AND NOT EXISTS (SELECT 1 FROM LICH_SU_GUI_HOA_DON moi
                  WHERE moi.don_hang_id=h.don_hang_id AND moi.lan_gui_id>h.lan_gui_id)
            ORDER BY h.lan_gui_id
            """,
            String.class,
            gioiHan
        );
    }

    public void danhDauGuiChuaXacDinh(LocalDateTime mocQuaHan, LocalDateTime hienTai) {
        truyVan.update(
            """
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='UNKNOWN',cap_nhat_luc=?
            WHERE trang_thai='SENDING' AND cap_nhat_luc<?
            """,
            hienTai,
            mocQuaHan
        );
    }

    public Long batDauGuiHoaDon(String ma, LocalDateTime hienTai) {
        return truyVan
            .queryForList(
                """
                UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='SENDING', cap_nhat_luc=?
                OUTPUT INSERTED.lan_gui_id
                WHERE lan_gui_id=(
                    SELECT TOP 1 h.lan_gui_id FROM LICH_SU_GUI_HOA_DON h
                    JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                    WHERE d.ma_don_hang=? ORDER BY h.lan_gui_id DESC
                ) AND trang_thai='PENDING'
                """,
                Long.class,
                hienTai,
                ma
            )
            .stream()
            .findFirst()
            .orElse(null);
    }

    public void ketThucGuiHoaDon(long maLanGui, String trangThai, LocalDateTime hienTai) {
        truyVan.update(
            """
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai=?, cap_nhat_luc=?
            WHERE lan_gui_id=? AND trang_thai='SENDING'
            """,
            trangThai,
            hienTai,
            maLanGui
        );
    }

    public boolean danhDauQuaHanChoGui(
        long maLanGui,
        LocalDateTime mocGio,
        LocalDateTime hienTai
    ) {
        return (
            truyVan.update(
                """
                UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='FAILED', cap_nhat_luc=?
                WHERE lan_gui_id=? AND trang_thai='PENDING' AND cap_nhat_luc<=?
                """,
                hienTai,
                maLanGui,
                mocGio
            ) == 1
        );
    }

    public long taoLanGuiLai(long maDon, long maNhanVien, LocalDateTime hienTai) {
        return TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO LICH_SU_GUI_HOA_DON(don_hang_id,nhan_vien_id,trang_thai,tao_luc,cap_nhat_luc)
            OUTPUT INSERTED.lan_gui_id VALUES (?,?,'PENDING',?,?)
            """,
            maDon,
            maNhanVien,
            hienTai,
            hienTai
        );
    }

    public List<LanGuiThu> lichSuGuiHoaDon(long maDon, int gioiHan) {
        return truyVan.query(
            """
            SELECT TOP (?) lan_gui_id,nhan_vien_id,trang_thai,cap_nhat_luc
            FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=? ORDER BY lan_gui_id DESC
            """,
            (dong, viTri) ->
                new LanGuiThu(
                    dong.getLong("lan_gui_id"),
                    dong.getObject("nhan_vien_id", Long.class),
                    dong.getString("trang_thai"),
                    TienIchSql.docThoiGian(dong, "cap_nhat_luc").atOffset(ZoneOffset.ofHours(7))
                ),
            gioiHan,
            maDon
        );
    }

    public void taoThanhToanSePay(
        long maDonHang,
        BigDecimal soTien,
        long idSePay,
        LocalDateTime luc
    ) {
        truyVan.update(
            """
            INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,trang_thai,thanh_toan_luc)
            VALUES (?,'SEPAY',?,'CHUYEN_KHOAN',?,'THANH_CONG',?)
            """,
            maDonHang,
            Long.toString(idSePay),
            soTien,
            luc
        );
    }

    public List<ThanhToan> layDanhSach(long maDonHang) {
        return truyVan.query(
            "SELECT * FROM THANH_TOAN WHERE don_hang_id = ? ORDER BY thanh_toan_id",
            (dong, viTri) ->
                new ThanhToan(
                    dong.getLong("thanh_toan_id"),
                    dong.getLong("don_hang_id"),
                    dong.getString("ma_giao_dich"),
                    dong.getString("phuong_thuc"),
                    dong.getBigDecimal("so_tien"),
                    dong.getString("trang_thai"),
                    TienIchSql.docThoiGian(dong, "thanh_toan_luc"),
                    dong.getObject("nhan_vien_thanh_toan_id", Long.class),
                    dong.getBigDecimal("tien_khach_dua"),
                    dong.getBigDecimal("tien_thua")
                ),
            maDonHang
        );
    }

    public ThanhToan timThanhToanThanhCong(long maDonHang) {
        return layDanhSach(maDonHang)
            .stream()
            .filter(giaoDich -> "THANH_CONG".equals(giaoDich.trangThai()))
            .findFirst()
            .orElse(null);
    }
}

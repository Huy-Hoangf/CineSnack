package com.cinesnack.payment.repository;

import com.cinesnack.common.support.Codes;
import com.cinesnack.common.support.Sql;
import com.cinesnack.payment.entity.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PaymentRepository {

    public record SepayReview(String transactionId, String orderCode, BigDecimal amount,
        BigDecimal expectedAmount, String reason, OffsetDateTime receivedAt) {}

    public record EmailAttempt(long id, Long staffId, String status, OffsetDateTime updatedAt) {}

    private final JdbcTemplate truyVan;

    public PaymentRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public Payment taoThanhToanTienMat(
        long maDonHang,
        BigDecimal soTien,
        LocalDateTime hienTai
    ) {
        String ma = Codes.taoMa("TM");
        long maSo = Sql.themVaLayMa(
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
        return new Payment(
            maSo,
            maDonHang,
            ma,
            "TIEN_MAT",
            soTien,
            "THANH_CONG",
            hienTai
        );
    }

    public Payment taoThanhToanTienMat(long maDonHang, BigDecimal soTien,
        LocalDateTime hienTai, long nhanVienId, BigDecimal tienKhachDua, BigDecimal tienThua) {
        String ma = Codes.taoMa("TM");
        long maSo = Sql.themVaLayMa(truyVan, """
            INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,
                trang_thai,thanh_toan_luc,nhan_vien_thanh_toan_id,tien_khach_dua,tien_thua)
            OUTPUT INSERTED.thanh_toan_id VALUES (?,'TAI_QUAY',?,'TIEN_MAT',?,'THANH_CONG',?,?,?,?)
            """, maDonHang, ma, soTien, hienTai, nhanVienId, tienKhachDua, tienThua);
        return new Payment(maSo, maDonHang, ma, "TIEN_MAT", soTien, "THANH_CONG", hienTai,
            nhanVienId, tienKhachDua, tienThua);
    }

    public Payment taoThanhToanChuyenKhoan(
        long maDonHang,
        BigDecimal soTien,
        String maGiaoDich,
        LocalDateTime hienTai
    ) {
        long maSo = Sql.themVaLayMa(
            truyVan,
            "INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,trang_thai,thanh_toan_luc) OUTPUT INSERTED.thanh_toan_id VALUES(?,'DOI_SOAT_TAI_QUAY',?,'CHUYEN_KHOAN',?,'THANH_CONG',?)",
            maDonHang,
            maGiaoDich,
            soTien,
            hienTai
        );
        return new Payment(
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
        return !truyVan.queryForList(
            "SELECT thanh_toan_id FROM THANH_TOAN WITH (UPDLOCK, HOLDLOCK) WHERE nha_cung_cap='SEPAY' AND ma_giao_dich=?",
            Long.class,
            Long.toString(idSePay)
        ).isEmpty();
    }

    public boolean daDoiSoatSePay(long idSePay) {
        return !truyVan.queryForList(
            "SELECT sepay_id FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?",
            Long.class, idSePay).isEmpty();
    }

    public void luuDoiSoatSePay(long id, String code, BigDecimal received, BigDecimal expected,
        String reason, LocalDateTime now) {
        truyVan.update("""
            INSERT INTO SEPAY_DOI_SOAT(sepay_id,ma_don_hang,so_tien_nhan,tong_tien_don,ly_do,nhan_luc)
            SELECT ?,?,?,?,?,?
            WHERE NOT EXISTS (SELECT 1 FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?)
            """, id, code, received, expected, reason, now, id);
    }

    public void xoaDoiSoatSePay(long id, String code) {
        truyVan.update("DELETE FROM SEPAY_DOI_SOAT WHERE sepay_id=? AND ma_don_hang=?", id, code);
    }

    public List<SepayReview> layDoiSoatSePay(int page, int size, String search) {
        return truyVan.query("""
            SELECT sepay_id,ma_don_hang,so_tien_nhan,tong_tien_don,ly_do,nhan_luc
            FROM SEPAY_DOI_SOAT
            WHERE CHARINDEX(?,ma_don_hang)>0 OR CHARINDEX(?,CONVERT(VARCHAR(20),sepay_id))>0 OR ?=''
            ORDER BY nhan_luc DESC, sepay_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """, (row, index) -> new SepayReview(row.getString("sepay_id"), row.getString("ma_don_hang"),
                row.getBigDecimal("so_tien_nhan"), row.getBigDecimal("tong_tien_don"),
                row.getString("ly_do"), Sql.docThoiGian(row, "nhan_luc").atOffset(ZoneOffset.ofHours(7))),
            search, search, search, (long) page * size, size);
    }

    public void choGuiHoaDon(long orderId, LocalDateTime now) {
        truyVan.update("""
            INSERT INTO LICH_SU_GUI_HOA_DON(don_hang_id,trang_thai,tao_luc,cap_nhat_luc)
            VALUES (?,'PENDING',?,?)
            """, orderId, now, now);
    }

    public List<String> layMaDonChoGui(int gioiHan) {
        return truyVan.queryForList("""
            SELECT TOP (?) d.ma_don_hang FROM LICH_SU_GUI_HOA_DON h
            JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
            WHERE h.trang_thai='PENDING' AND d.trang_thai='DA_THANH_TOAN'
              AND d.email_nhan_ve IS NOT NULL AND LEN(LTRIM(RTRIM(d.email_nhan_ve)))>0
              AND NOT EXISTS (SELECT 1 FROM LICH_SU_GUI_HOA_DON moi
                  WHERE moi.don_hang_id=h.don_hang_id AND moi.lan_gui_id>h.lan_gui_id)
            ORDER BY h.lan_gui_id
            """, String.class, gioiHan);
    }

    public void danhDauGuiChuaXacDinh(LocalDateTime mocQuaHan, LocalDateTime hienTai) {
        truyVan.update("""
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='UNKNOWN',cap_nhat_luc=?
            WHERE trang_thai='SENDING' AND cap_nhat_luc<?
            """, hienTai, mocQuaHan);
    }

    public Long batDauGuiHoaDon(String code, LocalDateTime now) {
        return truyVan.queryForList("""
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='SENDING', cap_nhat_luc=?
            OUTPUT INSERTED.lan_gui_id
            WHERE lan_gui_id=(
                SELECT TOP 1 h.lan_gui_id FROM LICH_SU_GUI_HOA_DON h
                JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                WHERE d.ma_don_hang=? ORDER BY h.lan_gui_id DESC
            ) AND trang_thai='PENDING'
            """, Long.class, now, code).stream().findFirst().orElse(null);
    }

    public void ketThucGuiHoaDon(long attemptId, String status, LocalDateTime now) {
        truyVan.update("""
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai=?, cap_nhat_luc=?
            WHERE lan_gui_id=? AND trang_thai='SENDING'
            """, status, now, attemptId);
    }

    public boolean danhDauQuaHanChoGui(long attemptId, LocalDateTime cutoff, LocalDateTime now) {
        return truyVan.update("""
            UPDATE LICH_SU_GUI_HOA_DON SET trang_thai='FAILED', cap_nhat_luc=?
            WHERE lan_gui_id=? AND trang_thai='PENDING' AND cap_nhat_luc<=?
            """, now, attemptId, cutoff) == 1;
    }

    public long taoLanGuiLai(long orderId, long staffId, LocalDateTime now) {
        return Sql.themVaLayMa(truyVan, """
            INSERT INTO LICH_SU_GUI_HOA_DON(don_hang_id,nhan_vien_id,trang_thai,tao_luc,cap_nhat_luc)
            OUTPUT INSERTED.lan_gui_id VALUES (?,?,'PENDING',?,?)
            """, orderId, staffId, now, now);
    }

    public List<EmailAttempt> lichSuGuiHoaDon(long orderId, int limit) {
        return truyVan.query("""
            SELECT TOP (?) lan_gui_id,nhan_vien_id,trang_thai,cap_nhat_luc
            FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=? ORDER BY lan_gui_id DESC
            """, (row, index) -> new EmailAttempt(row.getLong("lan_gui_id"), row.getObject("nhan_vien_id", Long.class),
                row.getString("trang_thai"), Sql.docThoiGian(row, "cap_nhat_luc").atOffset(ZoneOffset.ofHours(7))),
            limit, orderId);
    }

    public void taoThanhToanSePay(
        long maDonHang, BigDecimal soTien, long idSePay, LocalDateTime luc
    ) {
        truyVan.update(
            """
            INSERT INTO THANH_TOAN(don_hang_id,nha_cung_cap,ma_giao_dich,phuong_thuc,so_tien,trang_thai,thanh_toan_luc)
            VALUES (?,'SEPAY',?,'CHUYEN_KHOAN',?,'THANH_CONG',?)
            """,
            maDonHang, Long.toString(idSePay), soTien, luc
        );
    }

    public List<Payment> layDanhSach(long maDonHang) {
        return truyVan.query(
            "SELECT * FROM THANH_TOAN WHERE don_hang_id = ? ORDER BY thanh_toan_id",
            (dong, viTri) ->
                new Payment(
                    dong.getLong("thanh_toan_id"),
                    dong.getLong("don_hang_id"),
                    dong.getString("ma_giao_dich"),
                    dong.getString("phuong_thuc"),
                    dong.getBigDecimal("so_tien"),
                    dong.getString("trang_thai"),
                    Sql.docThoiGian(dong, "thanh_toan_luc"),
                    dong.getObject("nhan_vien_thanh_toan_id", Long.class),
                    dong.getBigDecimal("tien_khach_dua"),
                    dong.getBigDecimal("tien_thua")
                ),
            maDonHang
        );
    }

    public Payment timThanhToanThanhCong(long maDonHang) {
        return layDanhSach(maDonHang)
            .stream()
            .filter(giaoDich -> "THANH_CONG".equals(giaoDich.trangThai()))
            .findFirst()
            .orElse(null);
    }
}

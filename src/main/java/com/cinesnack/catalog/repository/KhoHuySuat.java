package com.cinesnack.catalog.repository;

import com.cinesnack.common.support.TienIchSql;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoHuySuat {

    public record YeuCauHoanTien(
        @com.fasterxml.jackson.annotation.JsonProperty("orderCode") String maDonHang,
        @com.fasterxml.jackson.annotation.JsonProperty("maximumAmount") BigDecimal mucToiDa,
        @com.fasterxml.jackson.annotation.JsonProperty("manualReview") boolean duyetThuCong,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai
    ) {}

    public record DonLienQuan(long maDon, String maDonHang, BigDecimal daThu, BigDecimal giaGoc,
                            BigDecimal ve, BigDecimal bap, int soSuat) {}

    private List<DonLienQuan> donLienQuan(long maSuat) {
        return truyVan.query("""
            SELECT d.don_hang_id,d.ma_don_hang,
              COALESCE((SELECT SUM(t.so_tien) FROM THANH_TOAN t WHERE t.don_hang_id=d.don_hang_id
                AND t.trang_thai='THANH_CONG'),0), d.tong_tien+d.tien_giam,
              SUM(v.don_gia),
              COALESCE((SELECT SUM(c.don_gia*c.so_luong) FROM CHI_TIET_HOA_DON_BONG_NUOC c
                WHERE c.don_hang_id=d.don_hang_id AND c.trang_thai_phuc_vu='CHO_NHAN' AND c.nhan_luc IS NULL),0),
              (SELECT COUNT(DISTINCT z.suat_chieu_id) FROM VE z JOIN SUAT_CHIEU s ON s.suat_chieu_id=z.suat_chieu_id
                WHERE z.don_hang_id=d.don_hang_id AND z.trang_thai<>'HUY' AND s.trang_thai<>'HUY')
            FROM DON_HANG d JOIN VE v ON v.don_hang_id=d.don_hang_id
            WHERE v.suat_chieu_id=? AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT','CHO_THANH_TOAN')
              AND d.trang_thai IN ('DA_THANH_TOAN','CHO_THANH_TOAN')
            GROUP BY d.don_hang_id,d.ma_don_hang,d.tong_tien,d.tien_giam
            """, (r,i) -> new DonLienQuan(r.getLong(1),r.getString(2),r.getBigDecimal(3),
                r.getBigDecimal(4),r.getBigDecimal(5),r.getBigDecimal(6),r.getInt(7)), maSuat);
    }

    public record XemTruoc(
        @com.fasterxml.jackson.annotation.JsonProperty("showtimeId") long maSuatChieu, List<DonLienQuan> donLienQuan,
        LocalDateTime ketThuc, String tenPhim, String tenPhong,
        @com.fasterxml.jackson.annotation.JsonProperty("startsAt") LocalDateTime batDau,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
        @com.fasterxml.jackson.annotation.JsonProperty("cancellationRecorded") boolean daGhiNhanHuy,
        @com.fasterxml.jackson.annotation.JsonProperty("paidOrders") long donDaTra,
        @com.fasterxml.jackson.annotation.JsonProperty("heldTickets") long veDangGiu,
        @com.fasterxml.jackson.annotation.JsonProperty("paidTickets") long veDaTra,
        @com.fasterxml.jackson.annotation.JsonProperty("checkedTickets") long veDaSoat,
        @com.fasterxml.jackson.annotation.JsonProperty("paidAmount") BigDecimal soTienDaThu,
        @com.fasterxml.jackson.annotation.JsonProperty("snackQuantity") long soPhanBapNuoc,
        @com.fasterxml.jackson.annotation.JsonProperty("refunds") List<YeuCauHoanTien> yeuCauHoan
    ) {}

    private final JdbcTemplate truyVan;

    public KhoHuySuat(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<String> maDonAnhHuong(long maSuat) {
        return truyVan.queryForList(
            """
            SELECT d.ma_don_hang FROM DON_HANG d WHERE EXISTS
            (SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=?)
            ORDER BY d.don_hang_id
            """,
            String.class,
            maSuat
        );
    }

    public boolean khoaPhongDangNgung(long phong) {
        return !truyVan.queryForList("""
            SELECT phong_id FROM PHONG_CHIEU WITH (HOLDLOCK)
            WHERE phong_id=? AND trang_thai='NGUNG_HOAT_DONG'
            """, Long.class, phong).isEmpty();
    }

    public boolean thuocPhong(long suat, long phong) {
        return !truyVan.queryForList("SELECT suat_chieu_id FROM SUAT_CHIEU WHERE suat_chieu_id=? AND phong_id=?",
            Long.class, suat, phong).isEmpty();
    }

    public boolean khoaSuat(long maSuat) {
        return !truyVan
            .queryForList(
                "SELECT suat_chieu_id FROM SUAT_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE suat_chieu_id=?",
                Long.class,
                maSuat
            )
            .isEmpty();
    }

    public void khoaVe(long maSuat) {
        // Serialize against atomic check-in before rechecking DA_SOAT. A plain
        // count followed by UPDATE could otherwise miss a scanner in this gap.
        truyVan.queryForList(
            "SELECT ve_id FROM VE WITH (UPDLOCK,HOLDLOCK) WHERE suat_chieu_id=? ORDER BY ve_id",
            Long.class,
            maSuat
        );
        truyVan.queryForList(
            """
            SELECT c.chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC c WITH (UPDLOCK,HOLDLOCK)
            WHERE EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=c.don_hang_id AND v.suat_chieu_id=?)
            ORDER BY c.chi_tiet_id
            """,
            Long.class,
            maSuat
        );
    }

    public XemTruoc xemTruoc(long maSuat) {
        var cacSuat = truyVan.query(
            """
            SELECT s.bat_dau,s.trang_thai,s.ket_thuc,p.ten_phim,r.ten_phong,
              (SELECT COUNT(*) FROM HUY_SUAT_CHIEU h WHERE h.suat_chieu_id=s.suat_chieu_id) da_huy,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai='CHO_THANH_TOAN') ve_giu,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT')) ve_tra,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai='DA_SOAT') ve_soat
            FROM SUAT_CHIEU s JOIN PHIM p ON p.phim_id=s.phim_id
            JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id WHERE s.suat_chieu_id=?
            """,
            (r, i) -> new Object[] {
                TienIchSql.docThoiGian(r, "bat_dau"),
                r.getString("trang_thai"),
                r.getLong("da_huy"),
                r.getLong("ve_giu"),
                r.getLong("ve_tra"),
                r.getLong("ve_soat"), TienIchSql.docThoiGian(r,"ket_thuc"), r.getString("ten_phim"), r.getString("ten_phong"),
            },
            maSuat
        );
        if (cacSuat.isEmpty()) return null;
        var dong = cacSuat.get(0);
        var tong = truyVan.queryForMap(
            """
            SELECT COUNT(*) so_don,COALESCE(SUM(d.tong_tien),0) so_tien,
              COALESCE(SUM(c.so_luong),0) bap
            FROM DON_HANG d LEFT JOIN (
                SELECT don_hang_id,SUM(CAST(so_luong AS BIGINT)) so_luong FROM CHI_TIET_HOA_DON_BONG_NUOC GROUP BY don_hang_id
            ) c ON c.don_hang_id=d.don_hang_id WHERE d.trang_thai='DA_THANH_TOAN'
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=?)
            """,
            maSuat
        );
        return new XemTruoc(
            maSuat, donLienQuan(maSuat),
            (LocalDateTime) dong[6], (String) dong[7], (String) dong[8], (LocalDateTime) dong[0],
            (String) dong[1],
            (long) dong[2] > 0,
            ((Number) tong.get("so_don")).longValue(),
            (long) dong[3],
            (long) dong[4],
            (long) dong[5],
            (BigDecimal) tong.get("so_tien"),
            ((Number) tong.get("bap")).longValue(),
            truyVan.query(
                """
                SELECT d.ma_don_hang,y.gioi_han_so_tien,y.can_duyet_thu_cong,y.trang_thai
                FROM YEU_CAU_HOAN_TIEN y JOIN DON_HANG d ON d.don_hang_id=y.don_hang_id
                WHERE y.suat_chieu_id=? ORDER BY y.yeu_cau_id
                """,
                (r, i) ->
                    new YeuCauHoanTien(
                        r.getString(1),
                        r.getBigDecimal(2),
                        r.getBoolean(3),
                        r.getString(4)
                    ),
                maSuat
            )
        );
    }

    public boolean coBapNuocDaNhan(long maSuat) {
        return truyVan.queryForObject("""
            SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC c
            WHERE (c.trang_thai_phuc_vu='DA_NHAN' OR c.nhan_luc IS NOT NULL)
              AND EXISTS (SELECT 1 FROM VE v WHERE v.don_hang_id=c.don_hang_id
                AND v.suat_chieu_id=? AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT'))
            """, Long.class, maSuat) > 0;
    }

    public void canDoiChieu(long ma) {
        truyVan.update("UPDATE YEU_CAU_HOAN_TIEN SET can_duyet_thu_cong=1 WHERE yeu_cau_id=? AND chuan_bi_luc IS NULL", ma);
    }

    public List<Long> maHoanToanBo(long maSuat) {
        return truyVan.queryForList("""
            SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN
            WHERE suat_chieu_id=? AND can_duyet_thu_cong=0 AND trang_thai='CHO_XU_LY'
              AND chuan_bi_luc IS NULL ORDER BY yeu_cau_id
            """, Long.class, maSuat);
    }

    public boolean coDonChuaTraHonHop(long maSuat) {
        return (
            truyVan.queryForObject(
                """
                SELECT COUNT(*) FROM DON_HANG d WHERE d.trang_thai='CHO_THANH_TOAN'
                AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=?)
                AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id<>? AND v.trang_thai<>'HUY')
                """,
                Integer.class,
                maSuat,
                maSuat
            ) > 0
        );
    }

    public void ghiNhanHuy(long maSuat, long quanTri, String lyDo, LocalDateTime luc, boolean khanCap) {
        truyVan.update(
            "INSERT INTO HUY_SUAT_CHIEU(suat_chieu_id,ly_do,quan_tri_id,huy_luc) VALUES (?,?,?,?)",
            maSuat,
            lyDo,
            quanTri,
            luc
        );
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='HUY' WHERE suat_chieu_id=?", maSuat);
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(
            quanTri,
            luc,
            khanCap ? "DUNG_SUAT_KHAN_CAP" : "HUY_SUAT",
            "SUAT_CHIEU",
            Long.toString(maSuat),
            lyDo
        );
    }

    public void thongBaoHuy(long maSuat, String lyDo, boolean khanCap, LocalDateTime luc, List<DonLienQuan> cacDon) {
        var thongBao = new com.cinesnack.notification.KhoThongBaoDonHang(truyVan);
        var thongTin = thongBao.moTaSuat(maSuat);
        for (var don : cacDon) {
            var xuLy = truyVan.query("""
                SELECT so_tien_can_hoan,can_duyet_thu_cong FROM YEU_CAU_HOAN_TIEN
                WHERE suat_chieu_id=? AND don_hang_id=?
                """, (r,i) -> {
                    var tien = r.getBigDecimal(1);
                    if (tien == null) return "Đã tạo yêu cầu hoàn tiền mặt tại quầy. Vui lòng liên hệ rạp để đối chiếu số tiền.";
                    if (tien.signum() == 0) return "Không phát sinh tiền hoàn.";
                    return "Chờ hoàn " + tien.toPlainString() + " VND. Vui lòng mang mã đơn hàng hoặc vé đến quầy CineSnack để nhận tiền mặt.";
                }, maSuat, don.maDon());
            thongBao.tao(don.maDon(), "HUY_SUAT:" + maSuat + ":" + don.maDon(), "HUY_SUAT",
                khanCap ? "Dừng suất khẩn cấp" : "Suất chiếu đã bị hủy",
                thongTin + " · Đơn " + don.maDonHang() + ". Lý do: " + lyDo +
                ". Vé của suất này đã ngừng sử dụng. " + (xuLy.isEmpty()
                ? "Không thanh toán đơn này. Nếu đã chuyển tiền hoặc có vé suất khác, vui lòng liên hệ rạp để đối chiếu."
                : xuLy.get(0)), luc);
        }
    }

    public void taoYeuCauHoan(long maSuat) {
        // Legacy mixed orders have no exact discount allocation: retain a bounded request
        // for manual review; this amount is a ceiling, never an automatic payout.
        truyVan.update(
            """
            INSERT INTO YEU_CAU_HOAN_TIEN(suat_chieu_id,don_hang_id,gioi_han_so_tien,can_duyet_thu_cong,trang_thai,nguoi_tao_id,tao_luc,ly_do)
            SELECT ?,d.don_hang_id,d.tong_tien,
              CASE WHEN EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id<>?)
                OR EXISTS(SELECT 1 FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=d.don_hang_id AND c.trang_thai_phuc_vu='DA_NHAN')
              THEN 1 ELSE 0 END,'CHO_XU_LY',h.quan_tri_id,h.huy_luc,h.ly_do
            FROM DON_HANG d CROSS JOIN HUY_SUAT_CHIEU h WHERE d.trang_thai='DA_THANH_TOAN' AND h.suat_chieu_id=?
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=? AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT'))
            """,
            maSuat,
            maSuat,
            maSuat,
            maSuat
        );
    }

    public void voHieuHoaVeVaDonChuaTra(long maSuat) {
        truyVan.update(
            """
            UPDATE c SET trang_thai_phuc_vu='HUY',suat_huy_id=? FROM CHI_TIET_HOA_DON_BONG_NUOC c
            JOIN DON_HANG d ON d.don_hang_id=c.don_hang_id
            WHERE c.trang_thai_phuc_vu IN ('CHO_THANH_TOAN','CHO_NHAN')
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=?)
              AND NOT EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id<>? AND v.trang_thai<>'HUY'
                AND NOT EXISTS(SELECT 1 FROM HUY_SUAT_CHIEU h WHERE h.suat_chieu_id=v.suat_chieu_id))
              AND c.nhan_luc IS NULL
            """,
            maSuat,
            maSuat,
            maSuat
        );
        truyVan.update(
            """
            UPDATE DON_HANG SET trang_thai='HUY' WHERE trang_thai='CHO_THANH_TOAN'
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=DON_HANG.don_hang_id AND v.suat_chieu_id=?)
              AND NOT EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=DON_HANG.don_hang_id
                AND v.suat_chieu_id<>? AND v.trang_thai<>'HUY')
            """,
            maSuat,
            maSuat
        );
        truyVan.update(
            "UPDATE VE SET trang_thai='HUY' WHERE suat_chieu_id=? AND trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN')",
            maSuat
        );
    }
}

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
        BigDecimal maximumAmount,
        boolean manualReview,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai
    ) {}

    public record XemTruoc(
        long showtimeId,
        @com.fasterxml.jackson.annotation.JsonProperty("startsAt") LocalDateTime batDau,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
        boolean cancellationRecorded,
        long paidOrders,
        long heldTickets,
        long paidTickets,
        long checkedTickets,
        @com.fasterxml.jackson.annotation.JsonProperty("paidAmount") BigDecimal soTienDaThu,
        long snackQuantity,
        List<YeuCauHoanTien> refunds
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
            SELECT s.bat_dau,s.trang_thai,
              (SELECT COUNT(*) FROM HUY_SUAT_CHIEU h WHERE h.suat_chieu_id=s.suat_chieu_id) da_huy,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai='CHO_THANH_TOAN') ve_giu,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai='DA_THANH_TOAN') ve_tra,
              (SELECT COUNT(*) FROM VE v WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai='DA_SOAT') ve_soat
            FROM SUAT_CHIEU s WHERE suat_chieu_id=?
            """,
            (r, i) -> new Object[] {
                TienIchSql.docThoiGian(r, "bat_dau"),
                r.getString("trang_thai"),
                r.getLong("da_huy"),
                r.getLong("ve_giu"),
                r.getLong("ve_tra"),
                r.getLong("ve_soat"),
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
            maSuat,
            (LocalDateTime) dong[0],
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
                AND v.suat_chieu_id=? AND v.trang_thai='DA_THANH_TOAN')
            """, Long.class, maSuat) > 0;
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

    public void ghiNhanHuy(long maSuat, long quanTri, String lyDo, LocalDateTime luc) {
        truyVan.update(
            "INSERT INTO HUY_SUAT_CHIEU(suat_chieu_id,ly_do,quan_tri_id,huy_luc) VALUES (?,?,?,?)",
            maSuat,
            lyDo,
            quanTri,
            luc
        );
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='HUY' WHERE suat_chieu_id=?", maSuat);
        var cacDon = truyVan.queryForList(
            "SELECT d.don_hang_id FROM DON_HANG d WHERE EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=?)",
            Long.class,
            maSuat
        );
        var thongBao = new com.cinesnack.notification.KhoThongBaoDonHang(truyVan);
        for (long maDon : cacDon)
            thongBao.tao(
                maDon,
                "HUY_SUAT:" + maSuat + ":" + maDon,
                "HUY_SUAT",
                "Suất chiếu đã bị hủy",
                "CineSnack đã hủy suất chiếu do: " +
                    lyDo +
                    ". Vé của suất này không còn được sử dụng. Đơn chưa thanh toán được hủy; đơn đã thanh toán được đối chiếu hoàn tiền cho dịch vụ bị ảnh hưởng.",
                luc
            );
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(
            quanTri,
            luc,
            "HUY_SUAT",
            "SUAT_CHIEU",
            Long.toString(maSuat),
            lyDo
        );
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
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id=? AND v.trang_thai='DA_THANH_TOAN')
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
              AND NOT EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=d.don_hang_id AND v.suat_chieu_id<>? AND v.trang_thai<>'HUY')
              AND NOT EXISTS(SELECT 1 FROM CHI_TIET_HOA_DON_BONG_NUOC c2 WHERE c2.don_hang_id=d.don_hang_id AND c2.trang_thai_phuc_vu='DA_NHAN')
            """,
            maSuat,
            maSuat,
            maSuat
        );
        truyVan.update(
            """
            UPDATE DON_HANG SET trang_thai='HUY' WHERE trang_thai='CHO_THANH_TOAN'
              AND EXISTS(SELECT 1 FROM VE v WHERE v.don_hang_id=DON_HANG.don_hang_id AND v.suat_chieu_id=?)
            """,
            maSuat
        );
        truyVan.update(
            "UPDATE VE SET trang_thai='HUY' WHERE suat_chieu_id=? AND trang_thai IN ('CHO_THANH_TOAN','DA_THANH_TOAN')",
            maSuat
        );
    }
}

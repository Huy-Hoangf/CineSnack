package com.cinesnack.booking.repository;

import com.cinesnack.booking.entity.Ve;
import com.cinesnack.common.support.TienIchSql;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoSoatVe {

    private final JdbcTemplate truyVan;

    public KhoSoatVe(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public void khoaDonCuaVe(String maVe) {
        truyVan.queryForList(
            """
            SELECT don_hang_id FROM DON_HANG WITH (UPDLOCK,HOLDLOCK)
            WHERE don_hang_id=(SELECT don_hang_id FROM VE WHERE UPPER(ma_ve)=UPPER(?))
            """,
            maVe
        );
    }

    // Cập nhật có điều kiện ngăn hai máy soát cùng chấp nhận một vé.
    public int kiemVe(String ma, long nhanVien, LocalDateTime hienTai, Integer soPhutSoatTre) {
        khoaDonCuaVe(ma);
        return truyVan.update(
            """
            UPDATE VE SET trang_thai='DA_SOAT',soat_ve_luc=?,nhan_vien_soat_id=?
            WHERE UPPER(ma_ve)=UPPER(?) AND trang_thai='DA_THANH_TOAN'
            AND EXISTS (SELECT 1 FROM HOA_DON_VE h JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                WHERE h.hoa_don_ve_id=VE.hoa_don_ve_id AND d.don_hang_id=VE.don_hang_id
                AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN')
            AND EXISTS (SELECT 1 FROM SUAT_CHIEU s JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
                WHERE r.trang_thai='HOAT_DONG' AND s.suat_chieu_id=VE.suat_chieu_id AND s.trang_thai<>'HUY' AND s.bat_dau<=? AND s.ket_thuc>?
                AND (?=1 OR s.bat_dau>=?))
            """,
            hienTai,
            nhanVien,
            ma,
            hienTai.plusMinutes(30),
            hienTai,
            soPhutSoatTre == null ? 1 : 0,
            hienTai.minusMinutes(soPhutSoatTre == null ? 0 : soPhutSoatTre)
        );
    }

    // Legacy first request: browser print dialogs cannot confirm physical printing.
    public int danhDauDaIn(String ma, long nhanVien, LocalDateTime hienTai) {
        khoaDonCuaVe(ma);
        return truyVan.update(
            """
            UPDATE VE SET in_ve_luc=?,nhan_vien_in_id=?
            WHERE UPPER(ma_ve)=UPPER(?) AND trang_thai='DA_THANH_TOAN' AND in_ve_luc IS NULL
            AND EXISTS (SELECT 1 FROM HOA_DON_VE h JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                WHERE h.hoa_don_ve_id=VE.hoa_don_ve_id AND d.don_hang_id=VE.don_hang_id
                AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN')
            AND EXISTS (SELECT 1 FROM SUAT_CHIEU s WHERE s.suat_chieu_id=VE.suat_chieu_id
                AND s.trang_thai IN ('SAP_CHIEU','DANG_CHIEU','DA_CHIEU'))
            """,
            hienTai,
            nhanVien,
            ma
        );
    }

    public void luuLichSuIn(
        String maVe,
        long nhanVien,
        LocalDateTime luc,
        String lyDo,
        String maYeuCau
    ) {
        truyVan.update(
            """
            INSERT INTO LICH_SU_IN_VE(ve_id,nhan_vien_id,yeu_cau_luc,ly_do,ma_yeu_cau)
            SELECT ve_id,?,?,?,? FROM VE WHERE UPPER(ma_ve)=UPPER(?)
            """,
            nhanVien,
            luc,
            lyDo,
            maYeuCau,
            maVe
        );
    }

    public record YeuCauInLai(long id, String code, long staffId, LocalDateTime requestedAt,
        String reason, String status) {}

    // Dùng nhật ký hiện có để lưu yêu cầu, quyết định và lần sử dụng quyền in lại.
    private java.util.List<YeuCauInLai> docYeuCauInLai(String dieuKien, Object... thamSo) {
        return truyVan.query("""
            SELECT TOP (100) r.nhat_ky_id,r.ma_doi_tuong,r.nguoi_thuc_hien_id,r.thuc_hien_luc,r.noi_dung,
                COALESCE((SELECT TOP (1) d.hanh_dong FROM NHAT_KY_QUAN_TRI d
                    WHERE d.loai_doi_tuong='QUYET_DINH_IN_LAI' AND d.ma_doi_tuong=CAST(r.nhat_ky_id AS VARCHAR(100))
                    ORDER BY d.nhat_ky_id DESC),'CHO_DUYET') trang_thai
            FROM NHAT_KY_QUAN_TRI r WHERE r.hanh_dong='YEU_CAU_IN_LAI' AND r.loai_doi_tuong='VE_IN_LAI'
            """ + dieuKien + " ORDER BY r.nhat_ky_id DESC", (d,i) -> new YeuCauInLai(
                d.getLong("nhat_ky_id"), d.getString("ma_doi_tuong"), d.getLong("nguoi_thuc_hien_id"),
                d.getTimestamp("thuc_hien_luc").toLocalDateTime(), d.getString("noi_dung"), d.getString("trang_thai")), thamSo);
    }

    public java.util.List<YeuCauInLai> dsYeuCauInLai(Long nhanVien) {
        return nhanVien == null ? docYeuCauInLai("") : docYeuCauInLai(" AND r.nguoi_thuc_hien_id=?", nhanVien);
    }

    private YeuCauInLai yeuCauGanNhat(String maVe) {
        return docYeuCauInLai(" AND r.ma_doi_tuong=?", maVe.toUpperCase(java.util.Locale.ROOT))
            .stream().findFirst().orElse(null);
    }

    private boolean khoaVeDaInHopLe(String maVe) {
        khoaDonCuaVe(maVe);
        return !truyVan.queryForList("""
            SELECT ve_id FROM VE WITH (UPDLOCK,HOLDLOCK)
            WHERE UPPER(ma_ve)=UPPER(?) AND trang_thai='DA_THANH_TOAN' AND in_ve_luc IS NOT NULL
            AND EXISTS (SELECT 1 FROM HOA_DON_VE h JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                WHERE h.hoa_don_ve_id=VE.hoa_don_ve_id AND d.don_hang_id=VE.don_hang_id
                AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN')
            AND EXISTS (SELECT 1 FROM SUAT_CHIEU s WHERE s.suat_chieu_id=VE.suat_chieu_id
                AND s.trang_thai IN ('SAP_CHIEU','DANG_CHIEU','DA_CHIEU'))
            """, maVe).isEmpty();
    }

    public YeuCauInLai taoYeuCauInLai(String maVe, long nhanVien, String lyDo, LocalDateTime luc) {
        if (!khoaVeDaInHopLe(maVe)) return null;
        var cu = yeuCauGanNhat(maVe);
        if (cu != null && java.util.List.of("CHO_DUYET", "DA_DUYET_IN_LAI").contains(cu.status()))
            return cu.staffId() == nhanVien && cu.reason().equals(lyDo) ? cu : null;
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(nhanVien, luc, "YEU_CAU_IN_LAI",
            "VE_IN_LAI", maVe.toUpperCase(java.util.Locale.ROOT), lyDo);
        return yeuCauGanNhat(maVe);
    }

    public boolean quyetDinhInLai(long id, long quanTri, boolean duyet, String ghiChu, LocalDateTime luc) {
        var banDau = docYeuCauInLai(" AND r.nhat_ky_id=?", id).stream().findFirst().orElse(null);
        if (banDau == null) return false;
        // Cùng thứ tự khóa đơn rồi vé với thao tác soát/in.
        boolean hopLe = khoaVeDaInHopLe(banDau.code());
        if (duyet && !hopLe) return false;
        var hienTai = yeuCauGanNhat(banDau.code());
        if (hienTai == null || hienTai.id() != id || !"CHO_DUYET".equals(hienTai.status())) return false;
        ghiQuyetDinh(id, quanTri, duyet ? "DA_DUYET_IN_LAI" : "TU_CHOI_IN_LAI", ghiChu, luc);
        return true;
    }

    private void ghiQuyetDinh(long id, long nguoi, String hanhDong, String ghiChu, LocalDateTime luc) {
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(nguoi, luc, hanhDong,
            "QUYET_DINH_IN_LAI", Long.toString(id), ghiChu);
    }

    // Called inside the service transaction. Serialize requests on the ticket before
    // checking the request key, so retries and two terminals cannot create duplicate history.
    public boolean ghiNhanYeuCauIn(
        String maVe,
        long nhanVien,
        LocalDateTime luc,
        String lyDo,
        String maYeuCau
    ) {
        khoaDonCuaVe(maVe);
        var cacVe = truyVan.queryForList(
            """
            SELECT ve_id,in_ve_luc FROM VE WITH (UPDLOCK,HOLDLOCK)
            WHERE UPPER(ma_ve)=UPPER(?)
            """,
            maVe
        );
        if (cacVe.isEmpty()) return false;
        long maSo = ((Number) cacVe.get(0).get("ve_id")).longValue();
        var lichSu = truyVan.queryForList(
            """
            SELECT nhan_vien_id,ly_do FROM LICH_SU_IN_VE WHERE ve_id=? AND ma_yeu_cau=?
            """,
            maSo,
            maYeuCau
        );
        boolean lapLai = !lichSu.isEmpty();
        if (
            lapLai &&
            (((Number) lichSu.get(0).get("nhan_vien_id")).longValue() != nhanVien ||
                !java.util.Objects.equals(lichSu.get(0).get("ly_do"), lyDo))
        ) return false;
        YeuCauInLai quyenInLai = null;
        if (!lapLai && cacVe.get(0).get("in_ve_luc") != null) {
            if (lyDo == null || lyDo.isBlank()) return false;
            quyenInLai = yeuCauGanNhat(maVe);
            if (quyenInLai == null || !"DA_DUYET_IN_LAI".equals(quyenInLai.status()) ||
                quyenInLai.staffId() != nhanVien || !quyenInLai.reason().equals(lyDo)) return false;
        }
        int soDong = truyVan.update(
            """
            UPDATE VE SET nhan_vien_in_id=CASE WHEN in_ve_luc IS NULL THEN ? ELSE nhan_vien_in_id END,
                in_ve_luc=COALESCE(in_ve_luc,?)
            WHERE ve_id=? AND trang_thai='DA_THANH_TOAN'
            AND EXISTS (SELECT 1 FROM HOA_DON_VE h JOIN DON_HANG d ON d.don_hang_id=h.don_hang_id
                WHERE h.hoa_don_ve_id=VE.hoa_don_ve_id AND d.don_hang_id=VE.don_hang_id
                AND h.trang_thai='DA_THANH_TOAN' AND d.trang_thai='DA_THANH_TOAN')
            AND EXISTS (SELECT 1 FROM SUAT_CHIEU s WHERE s.suat_chieu_id=VE.suat_chieu_id
                AND s.trang_thai IN ('SAP_CHIEU','DANG_CHIEU','DA_CHIEU'))
            """,
            nhanVien,
            luc,
            maSo
        );
        if (soDong != 1) return false;
        if (!lapLai) luuLichSuIn(maVe, nhanVien, luc, lyDo, maYeuCau);
        if (quyenInLai != null) ghiQuyetDinh(quyenInLai.id(), nhanVien, "DA_IN_LAI", maYeuCau, luc);
        return true;
    }

    public Ve timThongTinVe(String ma) {
        var cacVe = truyVan.query(
            """
            SELECT v.*,g.ma_ghe,p.ten_phim,r.ten_phong,s.bat_dau FROM VE v
            JOIN GHE g ON g.ghe_id=v.ghe_id JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
            JOIN PHIM p ON p.phim_id=s.phim_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id
            WHERE UPPER(v.ma_ve)=UPPER(?)
            """,
            (d, i) ->
                new Ve(
                    d.getLong("ve_id"),
                    d.getLong("suat_chieu_id"),
                    d.getLong("ghe_id"),
                    d.getString("ma_ghe"),
                    d.getString("ma_ve"),
                    d.getBigDecimal("don_gia"),
                    d.getString("trang_thai"),
                    d.getString("ten_phim"),
                    d.getString("ten_phong"),
                    TienIchSql.docThoiGian(d, "bat_dau").atOffset(ZoneOffset.ofHours(7)),
                    d.getTimestamp("in_ve_luc") != null
                ),
            ma
        );
        return cacVe.isEmpty() ? null : cacVe.get(0);
    }
}

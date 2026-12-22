package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.common.support.TienIchSql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoQuanLySuatChieu {

    private final JdbcTemplate truyVan;
    private final java.time.Clock dongHo;
    private static final String TRUY_VAN_SUAT_CHIEU =
        "SELECT s.*,p.ten_phim,p.dinh_dang,r.ten_phong,(SELECT COUNT(*) FROM VE v JOIN DON_HANG d ON d.don_hang_id=v.don_hang_id WHERE v.suat_chieu_id=s.suat_chieu_id AND v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT') AND d.trang_thai='DA_THANH_TOAN') so_ve_da_ban FROM SUAT_CHIEU s JOIN PHIM p ON p.phim_id=s.phim_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id ";

    public KhoQuanLySuatChieu(JdbcTemplate truyVan) {
        this(truyVan, java.time.Clock.system(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public KhoQuanLySuatChieu(JdbcTemplate truyVan, java.time.Clock dongHo) {
        this.truyVan = truyVan;
        this.dongHo = dongHo;
    }

    public List<DanhMuc.SuatChieu> dsSuatChieu(int trang, int kichThuoc) {
        return truyVan.query(
            TRUY_VAN_SUAT_CHIEU +
                "ORDER BY s.bat_dau DESC,s.suat_chieu_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (r, i) -> docSuatChieu(r),
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public List<DanhMuc.SuatChieu> lichChieu(
        LocalDateTime batDau,
        LocalDateTime ketThuc,
        Long maPhong,
        String trangThai
    ) {
        return truyVan
            .query(
                TRUY_VAN_SUAT_CHIEU +
                    "WHERE s.bat_dau<? AND s.ket_thuc>? AND (? IS NULL OR s.phong_id=?) " +
                    "ORDER BY s.phong_id,s.bat_dau,s.suat_chieu_id",
                (r, i) -> docSuatChieu(r),
                ketThuc,
                batDau,
                maPhong,
                maPhong
            )
            .stream()
            .filter(suat -> trangThai.isEmpty() || trangThai.equals(suat.trangThai()))
            .toList();
    }

    public DanhMuc.SuatChieu timSuatChieu(long maSo) {
        var cacDong = truyVan.query(
            TRUY_VAN_SUAT_CHIEU + "WHERE s.suat_chieu_id=?",
            (r, i) -> docSuatChieu(r),
            maSo
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    public DanhMuc.SuatChieu khoaSuatChieu(long maSo) {
        var cacDong = truyVan.query(
            "SELECT suat_chieu_id FROM SUAT_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE suat_chieu_id=?",
            (r, i) -> r.getLong(1),
            maSo
        );
        return cacDong.isEmpty() ? null : timSuatChieu(maSo);
    }

    // Serialize schedule writes per room; the DB overlap trigger is a second guard.
    public String khoaLoaiPhongHoatDong(long maSo) {
        var cacDong = truyVan.query(
            "SELECT UPPER(LTRIM(RTRIM(loai_phong))) FROM PHONG_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE phong_id=? AND trang_thai='HOAT_DONG'",
            (r, i) -> r.getString(1),
            maSo
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    public boolean coGheHoatDong(long maPhong) {
        return dem("SELECT COUNT(*) FROM GHE WHERE phong_id=? AND trang_thai='HOAT_DONG'", maPhong);
    }

    public boolean trungLichChieu(
        long maPhong,
        LocalDateTime batDau,
        LocalDateTime ketThuc,
        long excludedId
    ) {
        return dem(
            "SELECT COUNT(*) FROM SUAT_CHIEU WHERE phong_id=? AND suat_chieu_id<>? AND trang_thai<>'HUY' AND bat_dau<? AND ket_thuc>?",
            maPhong,
            excludedId,
            ketThuc,
            batDau
        );
    }

    public boolean suatChieuCoVe(long maSo) {
        return dem("SELECT COUNT(*) FROM VE WHERE suat_chieu_id=?", maSo);
    }

    public boolean suatChieuCoLichSuHuy(long maSo) {
        return dem("SELECT COUNT(*) FROM HUY_SUAT_CHIEU WHERE suat_chieu_id=?", maSo);
    }

    public long themSuatChieu(
        DanhMucQuanTri.YeuCauSuatChieu s,
        LocalDateTime batDau,
        LocalDateTime ketThuc
    ) {
        // INSERT OUTPUT INTO is required because SUAT_CHIEU has an enabled trigger.
        return TienIchSql.themVaLayMa(
            truyVan,
            "SET NOCOUNT ON; DECLARE @ids TABLE(id BIGINT); INSERT INTO SUAT_CHIEU(phim_id,phong_id,bat_dau,ket_thuc,gia_co_ban,phu_thu_vip,gia_couple,trang_thai,che_do_gia,suc_chua_luc_tao) OUTPUT INSERTED.suat_chieu_id INTO @ids VALUES(?,?,?,?,?,?,?,?,?,(SELECT COUNT(*) FROM GHE WHERE phong_id=? AND trang_thai='HOAT_DONG')); SELECT id FROM @ids; SET NOCOUNT OFF;",
            s.maPhim(),
            s.maPhong(),
            batDau,
            ketThuc,
            s.gia(),
            s.phuThuVip(),
            s.giaCouple(),
            s.trangThai(),
            s.cheDoGia(),
            s.maPhong()
        );
    }

    public void capNhatSuatChieu(
        long maSo,
        DanhMucQuanTri.YeuCauSuatChieu s,
        LocalDateTime batDau,
        LocalDateTime ketThuc
    ) {
        int soDong = truyVan.update(
            "UPDATE SUAT_CHIEU SET phim_id=?,phong_id=?,bat_dau=?,ket_thuc=?,gia_co_ban=?,phu_thu_vip=?,gia_couple=?,trang_thai=?,che_do_gia=?,suc_chua_luc_tao=CASE WHEN phong_id<>? THEN (SELECT COUNT(*) FROM GHE WHERE phong_id=? AND trang_thai='HOAT_DONG') ELSE suc_chua_luc_tao END WHERE suat_chieu_id=? AND NOT EXISTS (SELECT 1 FROM VE WHERE suat_chieu_id=?)",
            s.maPhim(),
            s.maPhong(),
            batDau,
            ketThuc,
            s.gia(),
            s.phuThuVip(),
            s.giaCouple(),
            s.trangThai(),
            s.cheDoGia(),
            s.maPhong(),
            s.maPhong(),
            maSo,
            maSo
        );
        if (soDong != 1) throw new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.CONFLICT,
            "Suất chiếu không tồn tại hoặc đã phát sinh lịch sử vé; không thể cập nhật."
        );
    }

    public void xoaSuatChieu(long maSo) {
        truyVan.update("DELETE FROM SUAT_CHIEU WHERE suat_chieu_id=?", maSo);
    }

    public List<DanhMucQuanTri.Phong> dsPhong() {
        return truyVan.query(
            "SELECT phong_id,ten_phong,UPPER(LTRIM(RTRIM(loai_phong))) FROM PHONG_CHIEU WHERE trang_thai='HOAT_DONG' ORDER BY phong_id",
            (r, i) -> new DanhMucQuanTri.Phong(r.getLong(1), r.getString(2), r.getString(3))
        );
    }

    private boolean dem(String cauLenh, Object... args) {
        return truyVan.queryForObject(cauLenh, Integer.class, args) > 0;
    }

    private DanhMuc.SuatChieu docSuatChieu(ResultSet r) throws SQLException {
        return new DanhMuc.SuatChieu(
            r.getLong("suat_chieu_id"),
            r.getLong("phim_id"),
            r.getString("ten_phim"),
            r.getLong("phong_id"),
            r.getString("ten_phong"),
            TienIchSql.docThoiGian(r, "bat_dau").atOffset(ZoneOffset.ofHours(7)),
            TienIchSql.docThoiGian(r, "ket_thuc").atOffset(ZoneOffset.ofHours(7)),
            r.getBigDecimal("gia_co_ban"),
            r.getBigDecimal("phu_thu_vip"),
            com.cinesnack.catalog.service.TrangThaiSuatChieu.hieuLuc(
                r.getString("trang_thai"),
                TienIchSql.docThoiGian(r, "bat_dau"),
                TienIchSql.docThoiGian(r, "ket_thuc"),
                LocalDateTime.now(dongHo)
            ),
            r.getString("che_do_gia"),
            r.getString("dinh_dang"),
            r.getLong("so_ve_da_ban"),
            r.getBigDecimal("gia_couple")
        );
    }
}

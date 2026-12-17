package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.common.support.Sql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminShowtimeRepository {

    private final JdbcTemplate jdbc;
    private final java.time.Clock dongHo;
    private static final String SHOW_SELECT =
        "SELECT s.*,p.ten_phim,p.dinh_dang,r.ten_phong FROM SUAT_CHIEU s JOIN PHIM p ON p.phim_id=s.phim_id JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id ";

    public AdminShowtimeRepository(JdbcTemplate jdbc) {
        this(jdbc,java.time.Clock.system(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
    }
    @org.springframework.beans.factory.annotation.Autowired
    public AdminShowtimeRepository(JdbcTemplate jdbc,java.time.Clock dongHo) {
        this.jdbc=jdbc;this.dongHo=dongHo;
    }

    public List<Catalog.Show> dsSuatChieu(int page, int size) {
        return jdbc.query(
            SHOW_SELECT +
                "ORDER BY s.bat_dau DESC,s.suat_chieu_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (r, i) -> docSuatChieu(r),
            (long) page * size,
            size
        );
    }

    public List<Catalog.Show> lichChieu(LocalDateTime start, LocalDateTime end, Long roomId, String status) {
        return jdbc.query(
            SHOW_SELECT + "WHERE s.bat_dau<? AND s.ket_thuc>? AND (? IS NULL OR s.phong_id=?) " +
                "ORDER BY s.phong_id,s.bat_dau,s.suat_chieu_id",
            (r, i) -> docSuatChieu(r), end, start, roomId, roomId
        ).stream().filter(suat -> status.isEmpty() || status.equals(suat.trangThai())).toList();
    }

    public Catalog.Show timSuatChieu(long id) {
        var rows = jdbc.query(
            SHOW_SELECT + "WHERE s.suat_chieu_id=?",
            (r, i) -> docSuatChieu(r),
            id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public Catalog.Show khoaSuatChieu(long id) {
        var rows = jdbc.query(
            "SELECT suat_chieu_id FROM SUAT_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE suat_chieu_id=?",
            (r, i) -> r.getLong(1),
            id
        );
        return rows.isEmpty() ? null : timSuatChieu(id);
    }

    // Serialize schedule writes per room; the DB overlap trigger is a second guard.
    public String khoaLoaiPhongHoatDong(long id) {
        var rows = jdbc.query(
            "SELECT UPPER(LTRIM(RTRIM(loai_phong))) FROM PHONG_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE phong_id=? AND trang_thai='HOAT_DONG'",
            (r, i) -> r.getString(1),
            id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public boolean coGheHoatDong(long roomId) {
        return count(
            "SELECT COUNT(*) FROM GHE WHERE phong_id=? AND trang_thai='HOAT_DONG'",
            roomId
        );
    }

    public boolean trungLichChieu(
        long roomId,
        LocalDateTime start,
        LocalDateTime end,
        long excludedId
    ) {
        return count(
            "SELECT COUNT(*) FROM SUAT_CHIEU WHERE phong_id=? AND suat_chieu_id<>? AND trang_thai<>'HUY' AND bat_dau<? AND ket_thuc>?",
            roomId,
            excludedId,
            end,
            start
        );
    }

    public boolean suatChieuCoVe(long id) {
        return count("SELECT COUNT(*) FROM VE WHERE suat_chieu_id=?", id);
    }
    public boolean suatChieuCoLichSuHuy(long id) {
        return count("SELECT COUNT(*) FROM HUY_SUAT_CHIEU WHERE suat_chieu_id=?",id);
    }

    public long themSuatChieu(
        AdminCatalog.ShowRequest s,
        LocalDateTime start,
        LocalDateTime end
    ) {
        // INSERT OUTPUT INTO is required because SUAT_CHIEU has an enabled trigger.
        return Sql.themVaLayMa(
            jdbc,
            "SET NOCOUNT ON; DECLARE @ids TABLE(id BIGINT); INSERT INTO SUAT_CHIEU(phim_id,phong_id,bat_dau,ket_thuc,gia_co_ban,phu_thu_vip,trang_thai,che_do_gia,suc_chua_luc_tao) OUTPUT INSERTED.suat_chieu_id INTO @ids VALUES(?,?,?,?,?,?,?,?,(SELECT COUNT(*) FROM GHE WHERE phong_id=? AND trang_thai='HOAT_DONG')); SELECT id FROM @ids; SET NOCOUNT OFF;",
            s.movieId(),
            s.roomId(),
            start,
            end,
            s.price(),
            s.vipSurcharge(),
            s.status(),
            s.pricingMode(),
            s.roomId()
        );
    }

    public void capNhatSuatChieu(
        long id,
        AdminCatalog.ShowRequest s,
        LocalDateTime start,
        LocalDateTime end
    ) {
        jdbc.update(
            "UPDATE SUAT_CHIEU SET phim_id=?,phong_id=?,bat_dau=?,ket_thuc=?,gia_co_ban=?,phu_thu_vip=?,trang_thai=?,che_do_gia=? WHERE suat_chieu_id=?",
            s.movieId(),
            s.roomId(),
            start,
            end,
            s.price(),
            s.vipSurcharge(),
            s.status(),
            s.pricingMode(),
            id
        );
    }

    public void xoaSuatChieu(long id) {
        jdbc.update("DELETE FROM SUAT_CHIEU WHERE suat_chieu_id=?", id);
    }

    public List<AdminCatalog.Room> dsPhong() {
        return jdbc.query(
            "SELECT phong_id,ten_phong,UPPER(LTRIM(RTRIM(loai_phong))) FROM PHONG_CHIEU WHERE trang_thai='HOAT_DONG' ORDER BY phong_id",
            (r, i) -> new AdminCatalog.Room(r.getLong(1), r.getString(2), r.getString(3))
        );
    }

    private boolean count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args) > 0;
    }

    private Catalog.Show docSuatChieu(ResultSet r) throws SQLException {
        return new Catalog.Show(
            r.getLong("suat_chieu_id"),
            r.getLong("phim_id"),
            r.getString("ten_phim"),
            r.getLong("phong_id"),
            r.getString("ten_phong"),
            Sql.docThoiGian(r, "bat_dau").atOffset(ZoneOffset.ofHours(7)),
            Sql.docThoiGian(r, "ket_thuc").atOffset(ZoneOffset.ofHours(7)),
            r.getBigDecimal("gia_co_ban"),
            r.getBigDecimal("phu_thu_vip"),
            com.cinesnack.catalog.service.TrangThaiSuatChieu.hieuLuc(r.getString("trang_thai"),
                Sql.docThoiGian(r,"bat_dau"),Sql.docThoiGian(r,"ket_thuc"),LocalDateTime.now(dongHo)),
            r.getString("che_do_gia"),
            r.getString("dinh_dang")
        );
    }
}

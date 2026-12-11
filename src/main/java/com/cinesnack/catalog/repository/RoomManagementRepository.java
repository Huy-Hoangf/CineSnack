package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.RoomManagement.*;
import com.cinesnack.common.support.Sql;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RoomManagementRepository {

    private final JdbcTemplate truyVan;

    public RoomManagementRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public List<Room> dsPhong(int page, int size) {
        return truyVan.query(
            """
            SELECT r.*,(SELECT COUNT(*) FROM GHE g WHERE g.phong_id=r.phong_id) so_ghe
            FROM PHONG_CHIEU r WHERE r.trang_thai<>'DA_XOA'
            ORDER BY r.phong_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (r, i) ->
                new Room(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    r.getInt("so_ghe")
                ),
            (long) page * size,
            size
        );
    }

    public List<Room> phongDaLuuTru(int page, int size) {
        return truyVan.query(
            """
            SELECT r.*,(SELECT COUNT(*) FROM GHE g WHERE g.phong_id=r.phong_id) so_ghe
            FROM PHONG_CHIEU r WHERE r.trang_thai='DA_XOA'
            ORDER BY r.phong_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (r, i) ->
                new Room(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    r.getInt("so_ghe")
                ),
            (long) page * size,
            size
        );
    }

    public int khoiPhucPhong(long id) {
        return truyVan.update(
            "UPDATE PHONG_CHIEU SET trang_thai='NGUNG_HOAT_DONG' WHERE phong_id=? AND trang_thai='DA_XOA'",
            id
        );
    }

    public Room khoaPhong(long id) {
        var rows = truyVan.query(
            "SELECT * FROM PHONG_CHIEU WITH (XLOCK,HOLDLOCK) WHERE phong_id=? AND trang_thai<>'DA_XOA'",
            (r, i) ->
                new Room(
                    r.getLong("phong_id"),
                    r.getString("ten_phong"),
                    r.getString("loai_phong"),
                    r.getString("trang_thai"),
                    0
                ),
            id
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public long themPhong(RoomRequest yeuCau) {
        return Sql.themVaLayMa(
            truyVan,
            "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,?,?)",
            yeuCau.name().trim(),
            yeuCau.type().trim(),
            yeuCau.status()
        );
    }

    public void capNhatPhong(long id, RoomRequest yeuCau) {
        truyVan.update(
            "UPDATE PHONG_CHIEU SET ten_phong=?,loai_phong=?,trang_thai=? WHERE phong_id=?",
            yeuCau.name().trim(),
            yeuCau.type().trim(),
            yeuCau.status(),
            id
        );
    }

    public boolean coSuatChieuSapToi(long room, LocalDateTime now) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SUAT_CHIEU WHERE phong_id=? AND ket_thuc>? AND trang_thai IN ('SAP_CHIEU','DANG_CHIEU')",
                Integer.class,
                room,
                now
            ) > 0
        );
    }

    public boolean phongCoVe(long room) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE phong_id=?",
                Integer.class,
                room
            ) > 0
        );
    }

    public boolean phongCoSuatChieu(long room) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SUAT_CHIEU WHERE phong_id=?",
                Integer.class,
                room
            ) > 0
        );
    }

    public void luuTruPhong(long room) {
        truyVan.update(
            "UPDATE PHONG_CHIEU SET trang_thai='DA_XOA' WHERE phong_id=?",
            room
        );
    }

    public void xoaGhe(long room) {
        truyVan.update("DELETE FROM GHE WHERE phong_id=?", room);
    }

    public void xoaPhong(long room) {
        truyVan.update("DELETE FROM PHONG_CHIEU WHERE phong_id=?", room);
    }

    public int demGhe(long room) {
        return truyVan.queryForObject(
            "SELECT COUNT(*) FROM GHE WHERE phong_id=?",
            Integer.class,
            room
        );
    }

    public List<Seat> dsGhe(long room) {
        return truyVan.query(
            "SELECT * FROM GHE WHERE phong_id=? ORDER BY ma_ghe",
            (r, i) ->
                new Seat(
                    r.getLong("ghe_id"),
                    r.getString("ma_ghe"),
                    r.getString("loai_ghe"),
                    r.getString("trang_thai")
                ),
            room
        );
    }

    public Seat timGhe(long room, long id) {
        return dsGhe(room)
            .stream()
            .filter(s -> s.id() == id)
            .findFirst()
            .orElse(null);
    }

    public boolean gheCoVe(long id) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE ghe_id=?",
                Integer.class,
                id
            ) > 0
        );
    }

    public void themGhe(long room, String code, String type) {
        truyVan.update(
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) VALUES(?,?,?,'HOAT_DONG')",
            room,
            code,
            type
        );
    }

    public void capNhatGhe(long room, long id, SeatRequest yeuCau) {
        truyVan.update(
            "UPDATE GHE SET ma_ghe=?,loai_ghe=?,trang_thai=? WHERE phong_id=? AND ghe_id=?",
            yeuCau.code(),
            yeuCau.type(),
            yeuCau.status(),
            room,
            id
        );
    }
}

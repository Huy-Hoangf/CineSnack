package com.cinesnack.catalog.repository;

import com.cinesnack.common.support.Sql;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BookingCatalogRepository {

    public record Show(
        long maSo,
        long maPhong,
        BigDecimal gia,
        BigDecimal phuThuVip,
        LocalDateTime batDau,
        String trangThai
    ) {
        public Show(
            long maSo,
            long maPhong,
            BigDecimal gia,
            LocalDateTime batDau,
            String trangThai
        ) {
            this(maSo, maPhong, gia, BigDecimal.ZERO, batDau, trangThai);
        }
    }

    public record Seat(long maSo, long maPhong, String trangThai, String loai, String maGhe) {
        public Seat(long maSo, long maPhong, String trangThai) {
            this(maSo, maPhong, trangThai, "THUONG");
        }
        public Seat(long maSo, long maPhong, String trangThai, String loai) {
            this(maSo, maPhong, trangThai, loai, null);
        }
    }

    public record Food(
        long maSo,
        String ten,
        BigDecimal gia,
        String trangThai
    ) {}

    private final JdbcTemplate truyVan;
    private final java.time.Clock dongHo;

    public BookingCatalogRepository(JdbcTemplate truyVan) {
        this(truyVan,java.time.Clock.system(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
    }
    @org.springframework.beans.factory.annotation.Autowired
    public BookingCatalogRepository(JdbcTemplate truyVan,java.time.Clock dongHo) {
        this.truyVan=truyVan;this.dongHo=dongHo;
    }

    public Show timVaKhoaSuatChieu(long maSo) {
        var movieIds = truyVan.query(
            "SELECT phim_id FROM SUAT_CHIEU WHERE suat_chieu_id = ?",
            (dong, viTri) -> dong.getLong("phim_id"),
            maSo
        );
        if (movieIds.isEmpty()) return null;

        long movieId = movieIds.get(0);
        var activeMovies = truyVan.query(
            "SELECT phim_id FROM PHIM WITH (HOLDLOCK) WHERE phim_id = ? AND trang_thai = 'DANG_CHIEU'",
            (dong, viTri) -> dong.getLong("phim_id"),
            movieId
        );
        if (activeMovies.isEmpty()) return null;

        var cacMaPhong = truyVan.query(
            "SELECT phong_id FROM SUAT_CHIEU WHERE suat_chieu_id=? AND phim_id=?",
            (dong, viTri) -> dong.getLong("phong_id"), maSo, movieId
        );
        if (cacMaPhong.isEmpty()) return null;
        long maPhong = cacMaPhong.get(0);
        // Giữ khóa phòng đến khi đặt vé xong, cùng thứ tự với thao tác sửa sơ đồ.
        var cacPhong = truyVan.query(
            "SELECT phong_id FROM PHONG_CHIEU WITH (HOLDLOCK) WHERE phong_id=? AND trang_thai='HOAT_DONG'",
            (dong, viTri) -> dong.getLong("phong_id"), maPhong
        );
        if (cacPhong.isEmpty()) return null;
        var dsSuatChieu = truyVan.query(
            """
            SELECT suat_chieu_id, phong_id, gia_co_ban, phu_thu_vip, bat_dau, ket_thuc, trang_thai
            FROM SUAT_CHIEU WITH (UPDLOCK, HOLDLOCK)
            WHERE suat_chieu_id = ? AND phim_id = ? AND phong_id = ?
            """,
            (dong, viTri) ->
                new Show(
                    dong.getLong("suat_chieu_id"),
                    dong.getLong("phong_id"),
                    dong.getBigDecimal("gia_co_ban"),
                    dong.getBigDecimal("phu_thu_vip"),
                    Sql.docThoiGian(dong, "bat_dau"),
                    com.cinesnack.catalog.service.TrangThaiSuatChieu.hieuLuc(dong.getString("trang_thai"),
                        Sql.docThoiGian(dong,"bat_dau"),Sql.docThoiGian(dong,"ket_thuc"),LocalDateTime.now(dongHo))
                ),
            maSo,
            movieId,
            maPhong
        );
        return dsSuatChieu.isEmpty() ? null : dsSuatChieu.get(0);
    }

    public Seat timGhe(long maSo) {
        var dsGiaTri = truyVan.query(
            "SELECT ghe_id, phong_id, trang_thai, loai_ghe, ma_ghe FROM GHE WHERE ghe_id = ?",
            (dong, viTri) ->
                new Seat(
                    dong.getLong("ghe_id"),
                    dong.getLong("phong_id"),
                    dong.getString("trang_thai"),
                    dong.getString("loai_ghe"),
                    dong.getString("ma_ghe")
                ),
            maSo
        );
        return dsGiaTri.isEmpty() ? null : dsGiaTri.get(0);
    }

    public Food timSanPham(long maSo) {
        return timMatHang(
            "SELECT san_pham_id AS id, ten_san_pham AS ten, gia_ban, trang_thai FROM SAN_PHAM WHERE san_pham_id = ?",
            maSo
        );
    }

    public Food timCombo(long maSo) {
        return timMatHang(
            """
            SELECT combo_id AS id,ten_combo AS ten,gia_ban,trang_thai FROM COMBO WITH (HOLDLOCK) WHERE combo_id=?
            AND EXISTS(SELECT 1 FROM COMBO_SAN_PHAM c WHERE c.combo_id=COMBO.combo_id)
            AND NOT EXISTS(SELECT 1 FROM COMBO_SAN_PHAM c JOIN SAN_PHAM p ON p.san_pham_id=c.san_pham_id
                WHERE c.combo_id=COMBO.combo_id AND p.trang_thai<>'HOAT_DONG')
            """,
            maSo
        );
    }

    private Food timMatHang(String cauLenh, long maSo) {
        var dsGiaTri = truyVan.query(
            cauLenh,
            (dong, viTri) ->
                new Food(
                    dong.getLong("id"),
                    dong.getString("ten"),
                    dong.getBigDecimal("gia_ban"),
                    dong.getString("trang_thai")
                ),
            maSo
        );
        return dsGiaTri.isEmpty() ? null : dsGiaTri.get(0);
    }
}

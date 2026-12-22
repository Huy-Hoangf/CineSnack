package com.cinesnack.catalog.repository;

import com.cinesnack.common.support.TienIchSql;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoDanhMucDatVe {

    public record SuatChieu(
        long maSo,
        long maPhong,
        BigDecimal gia,
        BigDecimal phuThuVip,
        BigDecimal giaCouple,
        LocalDateTime batDau,
        String trangThai
    ) {
        public SuatChieu(long maSo, long maPhong, BigDecimal gia, BigDecimal vip,
            LocalDateTime batDau, String trangThai) {
            this(maSo, maPhong, gia, vip, null, batDau, trangThai);
        }

        public SuatChieu(
            long maSo,
            long maPhong,
            BigDecimal gia,
            LocalDateTime batDau,
            String trangThai
        ) {
            this(maSo, maPhong, gia, BigDecimal.ZERO, batDau, trangThai);
        }
    }

    public record Ghe(long maSo, long maPhong, String trangThai, String loai, String maGhe) {
        public Ghe(long maSo, long maPhong, String trangThai) {
            this(maSo, maPhong, trangThai, "THUONG");
        }

        public Ghe(long maSo, long maPhong, String trangThai, String loai) {
            this(maSo, maPhong, trangThai, loai, null);
        }
    }

    public record MonAn(long maSo, String ten, BigDecimal gia, String trangThai) {}

    private final JdbcTemplate truyVan;
    private final java.time.Clock dongHo;

    public KhoDanhMucDatVe(JdbcTemplate truyVan) {
        this(truyVan, java.time.Clock.system(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public KhoDanhMucDatVe(JdbcTemplate truyVan, java.time.Clock dongHo) {
        this.truyVan = truyVan;
        this.dongHo = dongHo;
    }

    public SuatChieu timVaKhoaSuatChieu(long maSo) {
        var cacMaPhim = truyVan.query(
            "SELECT phim_id FROM SUAT_CHIEU WHERE suat_chieu_id = ?",
            (dong, viTri) -> dong.getLong("phim_id"),
            maSo
        );
        if (cacMaPhim.isEmpty()) return null;

        long maPhim = cacMaPhim.get(0);
        var cacPhimHoatDong = truyVan.query(
            "SELECT phim_id FROM PHIM WITH (HOLDLOCK) WHERE phim_id = ? AND trang_thai = 'DANG_CHIEU'",
            (dong, viTri) -> dong.getLong("phim_id"),
            maPhim
        );
        if (cacPhimHoatDong.isEmpty()) return null;

        var cacMaPhong = truyVan.query(
            "SELECT phong_id FROM SUAT_CHIEU WHERE suat_chieu_id=? AND phim_id=?",
            (dong, viTri) -> dong.getLong("phong_id"),
            maSo,
            maPhim
        );
        if (cacMaPhong.isEmpty()) return null;
        long maPhong = cacMaPhong.get(0);
        // Giữ khóa phòng đến khi đặt vé xong, cùng thứ tự với thao tác sửa sơ đồ.
        var cacPhong = truyVan.query(
            "SELECT phong_id FROM PHONG_CHIEU WITH (HOLDLOCK) WHERE phong_id=? AND trang_thai='HOAT_DONG'",
            (dong, viTri) -> dong.getLong("phong_id"),
            maPhong
        );
        if (cacPhong.isEmpty()) return null;
        var dsSuatChieu = truyVan.query(
            """
            SELECT suat_chieu_id, phong_id, gia_co_ban, phu_thu_vip, gia_couple, bat_dau, ket_thuc, trang_thai
            FROM SUAT_CHIEU WITH (UPDLOCK, HOLDLOCK)
            WHERE suat_chieu_id = ? AND phim_id = ? AND phong_id = ?
            """,
            (dong, viTri) ->
                new SuatChieu(
                    dong.getLong("suat_chieu_id"),
                    dong.getLong("phong_id"),
                    dong.getBigDecimal("gia_co_ban"),
                    dong.getBigDecimal("phu_thu_vip"),
                    dong.getBigDecimal("gia_couple"),
                    TienIchSql.docThoiGian(dong, "bat_dau"),
                    com.cinesnack.catalog.service.TrangThaiSuatChieu.hieuLuc(
                        dong.getString("trang_thai"),
                        TienIchSql.docThoiGian(dong, "bat_dau"),
                        TienIchSql.docThoiGian(dong, "ket_thuc"),
                        LocalDateTime.now(dongHo)
                    )
                ),
            maSo,
            maPhim,
            maPhong
        );
        return dsSuatChieu.isEmpty() ? null : dsSuatChieu.get(0);
    }

    public Ghe timGhe(long maSo) {
        var dsGiaTri = truyVan.query(
            "SELECT ghe_id, phong_id, trang_thai, loai_ghe, ma_ghe FROM GHE WHERE ghe_id = ?",
            (dong, viTri) ->
                new Ghe(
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

    public java.util.Set<String> maGheCoupleTrongPhong(long maPhong) {
        return new java.util.HashSet<>(truyVan.queryForList(
            "SELECT ma_ghe FROM GHE WHERE phong_id=? AND loai_ghe='COUPLE'", String.class, maPhong));
    }

    public MonAn timSanPham(long maSo) {
        return timMatHang(
            "SELECT san_pham_id AS id, ten_san_pham AS ten, gia_ban, trang_thai FROM SAN_PHAM WHERE san_pham_id = ?",
            maSo
        );
    }

    public MonAn timCombo(long maSo) {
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

    private MonAn timMatHang(String cauLenh, long maSo) {
        var dsGiaTri = truyVan.query(
            cauLenh,
            (dong, viTri) ->
                new MonAn(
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

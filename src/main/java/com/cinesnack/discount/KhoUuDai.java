package com.cinesnack.discount;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class KhoUuDai {

    public record CauHinh(
        @com.fasterxml.jackson.annotation.JsonProperty("code")
        @NotNull
        @Pattern(regexp = "[A-Za-z0-9_-]{1,32}")
        String ma,
        @com.fasterxml.jackson.annotation.JsonProperty("type")
        @NotNull
        @Pattern(regexp = "PHAN_TRAM|SO_TIEN")
        String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("value")
        @NotNull
        @Positive
        @Digits(integer = 10, fraction = 2)
        BigDecimal giaTri,
        @com.fasterxml.jackson.annotation.JsonProperty("minimum")
        @NotNull
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal toiThieu,
        @com.fasterxml.jackson.annotation.JsonProperty("cap")
        @Positive
        @Digits(integer = 10, fraction = 0)
        BigDecimal mucToiDa,
        @com.fasterxml.jackson.annotation.JsonProperty("startsAt") @NotNull LocalDateTime batDau,
        @com.fasterxml.jackson.annotation.JsonProperty("endsAt") @NotNull LocalDateTime ketThuc,
        @com.fasterxml.jackson.annotation.JsonProperty("usageLimit") @Positive int gioiHanLuot,
        @Size(max = 120) String tenChuongTrinh,
        @Pattern(regexp = "CLASSIC|SILVER|GOLD|DIAMOND") String hangToiThieu,
        @Positive Integer gioiHanMoiNguoi,
        boolean guiThongBao
    ) {
        public CauHinh(
            String ma,
            String loai,
            BigDecimal giaTri,
            BigDecimal toiThieu,
            BigDecimal mucToiDa,
            LocalDateTime batDau,
            LocalDateTime ketThuc,
            int gioiHanLuot
        ) {
            this(
                ma,
                loai,
                giaTri,
                toiThieu,
                mucToiDa,
                batDau,
                ketThuc,
                gioiHanLuot,
                null,
                null,
                null,
                false
            );
        }
    }

    public record MucUuDai(
        @com.fasterxml.jackson.annotation.JsonProperty("code") String ma,
        @com.fasterxml.jackson.annotation.JsonProperty("type") String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("value") BigDecimal giaTri,
        @com.fasterxml.jackson.annotation.JsonProperty("minimum") BigDecimal toiThieu,
        @com.fasterxml.jackson.annotation.JsonProperty("cap") BigDecimal mucToiDa,
        @com.fasterxml.jackson.annotation.JsonProperty("startsAt") LocalDateTime batDau,
        @com.fasterxml.jackson.annotation.JsonProperty("endsAt") LocalDateTime ketThuc,
        @com.fasterxml.jackson.annotation.JsonProperty("usageLimit") int gioiHanLuot,
        @com.fasterxml.jackson.annotation.JsonProperty("active") boolean hoatDong,
        @com.fasterxml.jackson.annotation.JsonProperty("used") long daDung,
        String tenChuongTrinh,
        String hangToiThieu,
        Integer gioiHanMoiNguoi,
        boolean guiThongBao
    ) {
        public MucUuDai(
            String ma,
            String loai,
            BigDecimal giaTri,
            BigDecimal toiThieu,
            BigDecimal mucToiDa,
            LocalDateTime batDau,
            LocalDateTime ketThuc,
            int gioiHanLuot,
            boolean hoatDong,
            long daDung
        ) {
            this(
                ma,
                loai,
                giaTri,
                toiThieu,
                mucToiDa,
                batDau,
                ketThuc,
                gioiHanLuot,
                hoatDong,
                daDung,
                null,
                null,
                null,
                false
            );
        }

        public BigDecimal tinhSoTienGiam(BigDecimal tamTinh, LocalDateTime hienTai) {
            if (
                !hoatDong || hienTai.isBefore(batDau) || !hienTai.isBefore(ketThuc)
            ) throw loiDuLieu("Mã giảm giá chưa có hiệu lực hoặc đã ngừng.");
            if (daDung >= gioiHanLuot) throw loiDuLieu("Mã giảm giá đã hết lượt.");
            if (tamTinh.compareTo(toiThieu) < 0) throw loiDuLieu(
                "Đơn hàng chưa đạt giá trị tối thiểu của mã."
            );
            BigDecimal soTien = giaTri;
            if ("PHAN_TRAM".equals(loai)) {
                soTien = tamTinh.multiply(giaTri).movePointLeft(2).setScale(0, RoundingMode.DOWN);
                if (mucToiDa != null) soTien = soTien.min(mucToiDa);
            }
            if (soTien.signum() == 0) throw loiDuLieu("Giá trị giảm sau khi làm tròn là 0đ.");
            if (tamTinh.subtract(soTien).compareTo(BigDecimal.ONE) < 0) throw loiDuLieu(
                "Sau giảm giá, số tiền phải trả phải từ 1đ."
            );
            return soTien;
        }
    }

    private final JdbcTemplate truyVan;

    public KhoUuDai(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    private static ResponseStatusException loiDuLieu(String lyDo) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, lyDo);
    }

    public void taoMaGiamGia(CauHinh s) {
        if (
            !s.ketThuc().isAfter(s.batDau()) ||
            s.batDau().getYear() < 1 ||
            s.ketThuc().getYear() > 9999
        ) throw loiDuLieu("Khoảng thời gian áp dụng không hợp lệ.");
        if (
            "PHAN_TRAM".equals(s.loai()) && s.giaTri().compareTo(BigDecimal.valueOf(100)) > 0
        ) throw loiDuLieu("Phần trăm giảm phải từ trên 0 đến 100.");
        if (
            "SO_TIEN".equals(s.loai()) && s.giaTri().stripTrailingZeros().scale() > 0
        ) throw loiDuLieu("Số tiền giảm cố định phải là số đồng nguyên.");
        if ("SO_TIEN".equals(s.loai()) && s.mucToiDa() != null) throw loiDuLieu(
            "Mức trần chỉ áp dụng cho mã phần trăm."
        );
        if (
            s.guiThongBao() && (s.tenChuongTrinh() == null || s.tenChuongTrinh().isBlank())
        ) throw loiDuLieu("Vui lòng nhập tên chương trình khi gửi thông báo.");
        if (s.gioiHanMoiNguoi() != null && s.gioiHanMoiNguoi() > s.gioiHanLuot()) throw loiDuLieu(
            "Giới hạn mỗi người không được vượt tổng lượt sử dụng."
        );
        try {
            truyVan.update(
                """
                INSERT INTO MA_GIAM_GIA(ma,loai,gia_tri,don_toi_thieu,giam_toi_da,bat_dau,ket_thuc,gioi_han_luot,
                    ten_chuong_trinh,hang_toi_thieu,gioi_han_moi_nguoi,gui_thong_bao)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                s.ma().toUpperCase(Locale.ROOT),
                s.loai(),
                s.giaTri(),
                s.toiThieu(),
                s.mucToiDa(),
                s.batDau(),
                s.ketThuc(),
                s.gioiHanLuot(),
                s.tenChuongTrinh(),
                s.hangToiThieu(),
                s.gioiHanMoiNguoi(),
                s.guiThongBao()
            );
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã giảm giá đã tồn tại.");
        }
    }

    public void tamDungMaGiamGia(String ma) {
        if (
            truyVan.update("UPDATE MA_GIAM_GIA SET dang_hoat_dong=0 WHERE ma=?", ma) == 0
        ) throw loiDuLieu("Không tìm thấy mã giảm giá.");
    }

    private static final String TRUY_VAN_UU_DAI = """
    SELECT m.*, (SELECT COUNT_BIG(*) FROM DON_HANG d WHERE d.ma_giam_gia=m.ma
      AND (d.trang_thai='DA_THANH_TOAN' OR (d.trang_thai='CHO_THANH_TOAN' AND d.het_han_luc>?))) used_count
    FROM MA_GIAM_GIA m
    """;

    private static final org.springframework.jdbc.core.RowMapper<MucUuDai> DOC_UU_DAI = (r, i) ->
        new MucUuDai(
            r.getString("ma"),
            r.getString("loai"),
            r.getBigDecimal("gia_tri"),
            r.getBigDecimal("don_toi_thieu"),
            r.getBigDecimal("giam_toi_da"),
            r.getTimestamp("bat_dau").toLocalDateTime(),
            r.getTimestamp("ket_thuc").toLocalDateTime(),
            r.getInt("gioi_han_luot"),
            r.getBoolean("dang_hoat_dong"),
            r.getLong("used_count"),
            r.getString("ten_chuong_trinh"),
            r.getString("hang_toi_thieu"),
            r.getObject("gioi_han_moi_nguoi", Integer.class),
            r.getBoolean("gui_thong_bao")
        );

    public List<MucUuDai> danhSach(LocalDateTime hienTai) {
        return truyVan.query(TRUY_VAN_UU_DAI + " ORDER BY m.bat_dau DESC, m.ma", DOC_UU_DAI, hienTai);
    }

    public BigDecimal tinhGiam(
        String ma,
        BigDecimal tamTinh,
        LocalDateTime hienTai,
        boolean giuUuDai
    ) {
        return tinhGiamGia(ma, tamTinh, hienTai, giuUuDai, null, null);
    }

    public BigDecimal tinhGiamGia(
        String ma,
        BigDecimal tongTien,
        LocalDateTime hienTai,
        boolean khoaLuot,
        Long maNguoiDung,
        BigDecimal tongChiTieu
    ) {
        if (khoaLuot) {
            truyVan.queryForList(
                "SELECT ma FROM MA_GIAM_GIA WITH (UPDLOCK,HOLDLOCK) WHERE ma=?",
                String.class,
                ma
            );
        }
        var dsMa = truyVan.query(TRUY_VAN_UU_DAI + " WHERE m.ma=?", DOC_UU_DAI, hienTai, ma);
        if (dsMa.isEmpty()) throw loiDuLieu("Không tìm thấy mã giảm giá.");
        var uuDai = dsMa.get(0);
        if (uuDai.hangToiThieu() != null) {
            BigDecimal nguong = truyVan.queryForObject(
                "SELECT chi_tieu_toi_thieu FROM HANG_THANH_VIEN WHERE ma_hang=?",
                BigDecimal.class,
                uuDai.hangToiThieu()
            );
            if (
                maNguoiDung == null || tongChiTieu == null || tongChiTieu.compareTo(nguong) < 0
            ) throw loiDuLieu("Bạn chưa đủ hạng thành viên để sử dụng mã này.");
        }
        if (uuDai.gioiHanMoiNguoi() != null) {
            if (maNguoiDung == null) throw loiDuLieu("Vui lòng đăng nhập để sử dụng mã này.");
            Long daDung = truyVan.queryForObject(
                """
                SELECT COUNT_BIG(*) FROM DON_HANG WHERE ma_giam_gia=? AND nguoi_dung_id=?
                  AND (trang_thai='DA_THANH_TOAN' OR (trang_thai='CHO_THANH_TOAN' AND het_han_luc>?))
                """,
                Long.class,
                ma,
                maNguoiDung,
                hienTai
            );
            if (daDung >= uuDai.gioiHanMoiNguoi()) throw loiDuLieu(
                "Bạn đã hết lượt sử dụng mã này."
            );
        }
        return uuDai.tinhSoTienGiam(tongTien, hienTai);
    }
}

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
public class DiscountRepository {
    public record Settings(
        @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,32}") String code,
        @NotNull @Pattern(regexp = "PHAN_TRAM|SO_TIEN") String type,
        @NotNull @Positive @Digits(integer=10, fraction=2) BigDecimal value,
        @NotNull @PositiveOrZero @Digits(integer=10, fraction=2) BigDecimal minimum,
        @Positive @Digits(integer=10, fraction=0) BigDecimal cap,
        @NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt,
        @Positive int usageLimit,
        @Size(max=120) String tenChuongTrinh,
        @Pattern(regexp="CLASSIC|SILVER|GOLD|DIAMOND") String hangToiThieu,
        @Positive Integer gioiHanMoiNguoi,
        boolean guiThongBao
    ) {
        public Settings(String code, String type, BigDecimal value, BigDecimal minimum,
            BigDecimal cap, LocalDateTime startsAt, LocalDateTime endsAt, int usageLimit) {
            this(code,type,value,minimum,cap,startsAt,endsAt,usageLimit,null,null,null,false);
        }
    }

    public record Entry(String code, String type, BigDecimal value, BigDecimal minimum,
        BigDecimal cap, LocalDateTime startsAt, LocalDateTime endsAt, int usageLimit,
        boolean active, long used, String tenChuongTrinh, String hangToiThieu,
        Integer gioiHanMoiNguoi, boolean guiThongBao) {
        public Entry(String code, String type, BigDecimal value, BigDecimal minimum,
            BigDecimal cap, LocalDateTime startsAt, LocalDateTime endsAt, int usageLimit,
            boolean active, long used) {
            this(code,type,value,minimum,cap,startsAt,endsAt,usageLimit,active,used,null,null,null,false);
        }

        public BigDecimal tinhSoTienGiam(BigDecimal subtotal, LocalDateTime now) {
            if (!active || now.isBefore(startsAt) || !now.isBefore(endsAt))
                throw loiDuLieu("Mã giảm giá chưa có hiệu lực hoặc đã ngừng.");
            if (used >= usageLimit) throw loiDuLieu("Mã giảm giá đã hết lượt.");
            if (subtotal.compareTo(minimum) < 0) throw loiDuLieu("Đơn hàng chưa đạt giá trị tối thiểu của mã.");
            BigDecimal amount = value;
            if ("PHAN_TRAM".equals(type)) {
                amount = subtotal.multiply(value).movePointLeft(2).setScale(0, RoundingMode.DOWN);
                if (cap != null) amount = amount.min(cap);
            }
            if (amount.signum() == 0) throw loiDuLieu("Giá trị giảm sau khi làm tròn là 0đ.");
            if (subtotal.subtract(amount).compareTo(BigDecimal.ONE) < 0)
                throw loiDuLieu("Sau giảm giá, số tiền phải trả phải từ 1đ.");
            return amount;
        }
    }

    private final JdbcTemplate truyVan;
    public DiscountRepository(JdbcTemplate truyVan) { this.truyVan = truyVan; }

    private static ResponseStatusException loiDuLieu(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    public void taoMaGiamGia(Settings s) {
        if (!s.endsAt().isAfter(s.startsAt()) || s.startsAt().getYear() < 1 || s.endsAt().getYear() > 9999)
            throw loiDuLieu("Khoảng thời gian áp dụng không hợp lệ.");
        if ("PHAN_TRAM".equals(s.type()) && s.value().compareTo(BigDecimal.valueOf(100)) > 0)
            throw loiDuLieu("Phần trăm giảm phải từ trên 0 đến 100.");
        if ("SO_TIEN".equals(s.type()) && s.value().stripTrailingZeros().scale() > 0)
            throw loiDuLieu("Số tiền giảm cố định phải là số đồng nguyên.");
        if ("SO_TIEN".equals(s.type()) && s.cap() != null)
            throw loiDuLieu("Mức trần chỉ áp dụng cho mã phần trăm.");
        if (s.guiThongBao() && (s.tenChuongTrinh() == null || s.tenChuongTrinh().isBlank()))
            throw loiDuLieu("Vui lòng nhập tên chương trình khi gửi thông báo.");
        if (s.gioiHanMoiNguoi() != null && s.gioiHanMoiNguoi() > s.usageLimit())
            throw loiDuLieu("Giới hạn mỗi người không được vượt tổng lượt sử dụng.");
        try {
            truyVan.update("""
                INSERT INTO MA_GIAM_GIA(ma,loai,gia_tri,don_toi_thieu,giam_toi_da,bat_dau,ket_thuc,gioi_han_luot,
                    ten_chuong_trinh,hang_toi_thieu,gioi_han_moi_nguoi,gui_thong_bao)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
                """, s.code().toUpperCase(Locale.ROOT), s.type(), s.value(), s.minimum(), s.cap(),
                s.startsAt(), s.endsAt(), s.usageLimit(), s.tenChuongTrinh(), s.hangToiThieu(),
                s.gioiHanMoiNguoi(), s.guiThongBao());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã giảm giá đã tồn tại.");
        }
    }

    public void tamDungMaGiamGia(String code) {
        if (truyVan.update("UPDATE MA_GIAM_GIA SET dang_hoat_dong=0 WHERE ma=?", code) == 0)
            throw loiDuLieu("Không tìm thấy mã giảm giá.");
    }

    private static final String SELECT = """
        SELECT m.*, (SELECT COUNT_BIG(*) FROM DON_HANG d WHERE d.ma_giam_gia=m.ma
          AND (d.trang_thai='DA_THANH_TOAN' OR (d.trang_thai='CHO_THANH_TOAN' AND d.het_han_luc>?))) used_count
        FROM MA_GIAM_GIA m
        """;

    private static final org.springframework.jdbc.core.RowMapper<Entry> ROW = (r, i) -> new Entry(
        r.getString("ma"), r.getString("loai"), r.getBigDecimal("gia_tri"), r.getBigDecimal("don_toi_thieu"),
        r.getBigDecimal("giam_toi_da"), r.getTimestamp("bat_dau").toLocalDateTime(),
        r.getTimestamp("ket_thuc").toLocalDateTime(), r.getInt("gioi_han_luot"), r.getBoolean("dang_hoat_dong"),
        r.getLong("used_count"), r.getString("ten_chuong_trinh"), r.getString("hang_toi_thieu"),
        r.getObject("gioi_han_moi_nguoi", Integer.class), r.getBoolean("gui_thong_bao"));

    public List<Entry> danhSach(LocalDateTime now) {
        return truyVan.query(SELECT + " ORDER BY m.bat_dau DESC, m.ma", ROW, now);
    }

    public BigDecimal tinhGiam(String code, BigDecimal subtotal, LocalDateTime now, boolean reserve) {
        return tinhGiamGia(code, subtotal, now, reserve, null, null);
    }

    public BigDecimal tinhGiamGia(String ma, BigDecimal tongTien, LocalDateTime hienTai,
        boolean khoaLuot, Long maNguoiDung, BigDecimal tongChiTieu) {
        if (khoaLuot) {
            truyVan.queryForList("SELECT ma FROM MA_GIAM_GIA WITH (UPDLOCK,HOLDLOCK) WHERE ma=?", String.class, ma);
        }
        var dsMa = truyVan.query(SELECT + " WHERE m.ma=?", ROW, hienTai, ma);
        if (dsMa.isEmpty()) throw loiDuLieu("Không tìm thấy mã giảm giá.");
        var uuDai = dsMa.get(0);
        if (uuDai.hangToiThieu() != null) {
            BigDecimal nguong = truyVan.queryForObject("SELECT chi_tieu_toi_thieu FROM HANG_THANH_VIEN WHERE ma_hang=?",
                BigDecimal.class, uuDai.hangToiThieu());
            if (maNguoiDung == null || tongChiTieu == null || tongChiTieu.compareTo(nguong) < 0)
                throw loiDuLieu("Bạn chưa đủ hạng thành viên để sử dụng mã này.");
        }
        if (uuDai.gioiHanMoiNguoi() != null) {
            if (maNguoiDung == null) throw loiDuLieu("Vui lòng đăng nhập để sử dụng mã này.");
            Long daDung = truyVan.queryForObject("""
                SELECT COUNT_BIG(*) FROM DON_HANG WHERE ma_giam_gia=? AND nguoi_dung_id=?
                  AND (trang_thai='DA_THANH_TOAN' OR (trang_thai='CHO_THANH_TOAN' AND het_han_luc>?))
                """, Long.class, ma, maNguoiDung, hienTai);
            if (daDung >= uuDai.gioiHanMoiNguoi()) throw loiDuLieu("Bạn đã hết lượt sử dụng mã này.");
        }
        return uuDai.tinhSoTienGiam(tongTien, hienTai);
    }
}

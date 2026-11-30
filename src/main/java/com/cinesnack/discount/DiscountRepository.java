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
        @Positive int usageLimit
    ) {}

    public record Entry(String code, String type, BigDecimal value, BigDecimal minimum,
        BigDecimal cap, LocalDateTime startsAt, LocalDateTime endsAt, int usageLimit,
        boolean active, long used) {

        public BigDecimal discount(BigDecimal subtotal, LocalDateTime now) {
            if (!active || now.isBefore(startsAt) || !now.isBefore(endsAt))
                throw invalid("Mã giảm giá chưa có hiệu lực hoặc đã ngừng.");
            if (used >= usageLimit) throw invalid("Mã giảm giá đã hết lượt.");
            if (subtotal.compareTo(minimum) < 0) throw invalid("Đơn hàng chưa đạt giá trị tối thiểu của mã.");
            BigDecimal amount = value;
            if ("PHAN_TRAM".equals(type)) {
                amount = subtotal.multiply(value).movePointLeft(2).setScale(0, RoundingMode.DOWN);
                if (cap != null) amount = amount.min(cap);
            }
            if (amount.signum() == 0) throw invalid("Giá trị giảm sau khi làm tròn là 0đ.");
            if (subtotal.subtract(amount).compareTo(BigDecimal.ONE) < 0)
                throw invalid("Sau giảm giá, số tiền phải trả phải từ 1đ.");
            return amount;
        }
    }

    private final JdbcTemplate db;
    public DiscountRepository(JdbcTemplate db) { this.db = db; }

    private static ResponseStatusException invalid(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    public void create(Settings s) {
        if (!s.endsAt().isAfter(s.startsAt()) || s.startsAt().getYear() < 1 || s.endsAt().getYear() > 9999)
            throw invalid("Khoảng thời gian áp dụng không hợp lệ.");
        if ("PHAN_TRAM".equals(s.type()) && s.value().compareTo(BigDecimal.valueOf(100)) > 0)
            throw invalid("Phần trăm giảm phải từ trên 0 đến 100.");
        if ("SO_TIEN".equals(s.type()) && s.value().stripTrailingZeros().scale() > 0)
            throw invalid("Số tiền giảm cố định phải là số đồng nguyên.");
        if ("SO_TIEN".equals(s.type()) && s.cap() != null)
            throw invalid("Mức trần chỉ áp dụng cho mã phần trăm.");
        try {
            db.update("""
                INSERT INTO MA_GIAM_GIA(ma,loai,gia_tri,don_toi_thieu,giam_toi_da,bat_dau,ket_thuc,gioi_han_luot)
                VALUES(?,?,?,?,?,?,?,?)
                """, s.code().toUpperCase(Locale.ROOT), s.type(), s.value(), s.minimum(), s.cap(),
                s.startsAt(), s.endsAt(), s.usageLimit());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã giảm giá đã tồn tại.");
        }
    }

    public void pause(String code) {
        if (db.update("UPDATE MA_GIAM_GIA SET dang_hoat_dong=0 WHERE ma=?", code) == 0)
            throw invalid("Không tìm thấy mã giảm giá.");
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
        r.getLong("used_count"));

    public List<Entry> list(LocalDateTime now) {
        return db.query(SELECT + " ORDER BY m.bat_dau DESC, m.ma", ROW, now);
    }

    public BigDecimal calculate(String code, BigDecimal subtotal, LocalDateTime now, boolean reserve) {
        if (reserve) {
            // Serialize creators before reading usage, including under READ_COMMITTED_SNAPSHOT.
            db.queryForList("SELECT ma FROM MA_GIAM_GIA WITH (UPDLOCK,HOLDLOCK) WHERE ma=?", String.class, code);
        }
        var rows = db.query(SELECT + " WHERE m.ma=?", ROW, now, code);
        if (rows.isEmpty()) throw invalid("Không tìm thấy mã giảm giá.");
        return rows.get(0).discount(subtotal, now);
    }
}

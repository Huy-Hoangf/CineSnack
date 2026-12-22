package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ChinhSachRap {

    private ChinhSachRap() {}

    public record BangGiaPhong(
        @com.fasterxml.jackson.annotation.JsonProperty("weekdayRegular")
        @NotNull
        @DecimalMin(value = "1", message = "Giá vé phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal giaThuongTrongTuan,
        @com.fasterxml.jackson.annotation.JsonProperty("weekdayVip")
        @NotNull
        @DecimalMin(value = "1", message = "Giá vé phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal giaVipTrongTuan,
        @com.fasterxml.jackson.annotation.JsonProperty("weekendRegular")
        @NotNull
        @DecimalMin(value = "1", message = "Giá vé phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal giaThuongCuoiTuan,
        @com.fasterxml.jackson.annotation.JsonProperty("weekendVip")
        @NotNull
        @DecimalMin(value = "1", message = "Giá vé phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal giaVipCuoiTuan,
        @JsonProperty("weekdayCouple") @NotNull @DecimalMin("2") @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0) BigDecimal giaCoupleTrongTuan,
        @JsonProperty("weekendCouple") @NotNull @DecimalMin("2") @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0) BigDecimal giaCoupleCuoiTuan
    ) {
        public BangGiaPhong(BigDecimal thuong, BigDecimal vip, BigDecimal thuongCuoiTuan, BigDecimal vipCuoiTuan) {
            this(thuong, vip, thuongCuoiTuan, vipCuoiTuan, null, null);
        }

        @JsonIgnore
        @AssertTrue(message = "Giá VIP phải lớn hơn hoặc bằng giá thường cùng loại ngày.")
        public boolean isVipPriceValid() {
            return (
                (giaThuongTrongTuan == null ||
                    giaVipTrongTuan == null ||
                    giaVipTrongTuan.compareTo(giaThuongTrongTuan) >= 0) &&
                (giaThuongCuoiTuan == null ||
                    giaVipCuoiTuan == null ||
                    giaVipCuoiTuan.compareTo(giaThuongCuoiTuan) >= 0)
            );
        }
    }

    public record CauHinh(
        @com.fasterxml.jackson.annotation.JsonProperty("lateCheckInMinutes")
        @Min(0)
        @Max(600)
        Integer soPhutSoatTre
    ) {
        // Integer's default JSON coercion truncates fractions; minutes must be exact.
        @JsonCreator
        public static CauHinh tuJson(@JsonProperty("lateCheckInMinutes") BigDecimal minutes) {
            return new CauHinh(minutes == null ? null : minutes.intValueExact());
        }
    }

    public record GiaSuatChieu(
        @com.fasterxml.jackson.annotation.JsonProperty("regular") BigDecimal giaThuong,
        @JsonProperty("vip") BigDecimal giaVip,
        @JsonProperty("couple") BigDecimal giaCouple
    ) {
        public GiaSuatChieu(BigDecimal giaThuong, BigDecimal giaVip) {
            this(giaThuong, giaVip, null);
        }
    }
}

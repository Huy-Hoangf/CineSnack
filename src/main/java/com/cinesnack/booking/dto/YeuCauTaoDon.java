package com.cinesnack.booking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record YeuCauTaoDon(
    @JsonProperty("email") @Email @Size(max = 150) String thuDienTu,
    @JsonProperty("showTimeId") @Positive Long maSuatChieu,
    @JsonProperty("seatIds") @NotNull @Size(max = 10) List<@NotNull @Positive Long> dsMaGhe,
    @JsonProperty("snacks") @NotNull @Size(max = 20) List<@NotNull @Valid LuaChonSanPham> dsBapNuoc,
    @JsonProperty("combos") @NotNull @Size(max = 20) List<@NotNull @Valid LuaChonCombo> dsCombo,
    @JsonProperty("discountCode") @Pattern(regexp = "[A-Za-z0-9_-]{1,32}") String maGiamGia,
    @JsonProperty("requestId")
    @NotBlank(groups = KhiTaoDon.class, message = "Mã yêu cầu checkout là bắt buộc.")
    @Pattern(regexp = "[A-Za-z0-9_-]{1,64}")
    String maYeuCau,
    @JsonProperty("memberId") @Positive Long maThanhVien
) {
    public interface KhiTaoDon {}

    public YeuCauTaoDon(
        String thuDienTu, Long suatChieu, List<Long> dsGhe,
        List<LuaChonSanPham> cacBapNuoc, List<LuaChonCombo> cacCombo,
        String discountCode, String maYeuCau
    ) {
        this(thuDienTu, suatChieu, dsGhe, cacBapNuoc, cacCombo, discountCode, maYeuCau, null);
    }

    public YeuCauTaoDon(
        String thuDienTu,
        Long suatChieu,
        List<Long> dsGhe,
        List<LuaChonSanPham> cacBapNuoc,
        List<LuaChonCombo> cacCombo,
        String discountCode
    ) {
        this(thuDienTu, suatChieu, dsGhe, cacBapNuoc, cacCombo, discountCode, null);
    }

    public YeuCauTaoDon(
        String thuDienTu,
        Long suatChieu,
        List<Long> dsGhe,
        List<LuaChonSanPham> cacBapNuoc,
        List<LuaChonCombo> cacCombo
    ) {
        this(thuDienTu, suatChieu, dsGhe, cacBapNuoc, cacCombo, null);
    }

    public record LuaChonSanPham(
        @JsonProperty("productId") @NotNull @Positive Long maSanPham,
        @JsonProperty("quantity") @Min(1) @Max(10) int soLuong
    ) {}

    public record LuaChonCombo(
        @JsonProperty("comboId") @NotNull @Positive Long maCombo,
        @JsonProperty("quantity") @Min(1) @Max(10) int soLuong
    ) {}
}

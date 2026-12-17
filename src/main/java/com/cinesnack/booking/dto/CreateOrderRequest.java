package com.cinesnack.booking.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CreateOrderRequest(
    @JsonProperty("email") @Email @Size(max = 150) String thuDienTu,
    @JsonProperty("showTimeId") @Positive Long maSuatChieu,
    @JsonProperty("seatIds")
    @NotNull
    @Size(max = 10)
    List<@NotNull @Positive Long> dsMaGhe,
    @JsonProperty("snacks")
    @NotNull
    @Size(max = 20)
    List<@NotNull @Valid SnackChoice> dsBapNuoc,
    @JsonProperty("combos")
    @NotNull
    @Size(max = 20)
    List<@NotNull @Valid ComboChoice> dsCombo,
    @JsonProperty("discountCode") @Pattern(regexp = "[A-Za-z0-9_-]{1,32}") String maGiamGia,
    @JsonProperty("requestId") @NotBlank(groups=KhiTaoDon.class,message="Mã yêu cầu checkout là bắt buộc.")
    @Pattern(regexp = "[A-Za-z0-9_-]{1,64}") String maYeuCau
) {
    public interface KhiTaoDon {}
    public CreateOrderRequest(String email, Long show, List<Long> dsGhe,
        List<SnackChoice> snacks, List<ComboChoice> combos, String discountCode) {
        this(email, show, dsGhe, snacks, combos, discountCode, null);
    }
    public CreateOrderRequest(String email, Long show, List<Long> dsGhe,
        List<SnackChoice> snacks, List<ComboChoice> combos) {
        this(email, show, dsGhe, snacks, combos, null);
    }

    public record SnackChoice(
        @JsonProperty("productId") @NotNull @Positive Long maSanPham,
        @JsonProperty("quantity") @Min(1) @Max(10) int soLuong
    ) {}

    public record ComboChoice(
        @JsonProperty("comboId") @NotNull @Positive Long maCombo,
        @JsonProperty("quantity") @Min(1) @Max(10) int soLuong
    ) {}
}

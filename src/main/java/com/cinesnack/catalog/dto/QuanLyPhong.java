package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public final class QuanLyPhong {

    private QuanLyPhong() {}

    public static String maGheGhepCap(String ma) {
        if (ma == null || !ma.matches("[A-Z](?:[1-9]|[12][0-9]|30)")) return null;
        int column = Integer.parseInt(ma.substring(1));
        return ma.substring(0, 1) + (column % 2 == 0 ? column - 1 : column + 1);
    }

    public record Phong(
        @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("type") String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
        @JsonProperty("seatCount") int demGhe
    ) {}

    public record Ghe(
        @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("code") String ma,
        @com.fasterxml.jackson.annotation.JsonProperty("type") String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai
    ) {}

    public record YeuCauPhong(
        @com.fasterxml.jackson.annotation.JsonProperty("name") @NotBlank @Size(max = 50) String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("type")
        @NotNull
        @Pattern(regexp = "2D|3D")
        String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotNull
        @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG")
        String trangThai
    ) {}

    public record YeuCauSoDo(
        @com.fasterxml.jackson.annotation.JsonProperty("rows") @Min(1) @Max(26) int cacDong,
        @com.fasterxml.jackson.annotation.JsonProperty("columns") @Min(1) @Max(30) int soCot,
        @com.fasterxml.jackson.annotation.JsonProperty("type")
        @NotNull
        @Pattern(regexp = "THUONG|VIP|COUPLE")
        String loai
    ) {}

    public record YeuCauGhe(
        @com.fasterxml.jackson.annotation.JsonProperty("code")
        @NotNull
        @Pattern(regexp = "[A-Z](?:[1-9]|[12][0-9]|30)")
        String ma,
        @com.fasterxml.jackson.annotation.JsonProperty("type")
        @NotNull
        @Pattern(regexp = "THUONG|VIP|COUPLE")
        String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotNull
        @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG")
        String trangThai
    ) {}
}

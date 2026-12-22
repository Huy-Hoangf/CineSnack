package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public final class QuanLyPhong {

    private QuanLyPhong() {}

    public static String maGheGhepCap(String ma, java.util.Set<String> cacGheCouple) {
        if (ma == null || !ma.matches("[A-Z](?:[1-9]|[12][0-9]|30)") || !cacGheCouple.contains(ma)) return null;
        int cotGhe = Integer.parseInt(ma.substring(1));
        String hang = ma.substring(0, 1);
        int dau = cotGhe, cuoi = cotGhe;
        while (dau > 1 && cacGheCouple.contains(hang + (dau - 1))) dau--;
        while (cuoi < 30 && cacGheCouple.contains(hang + (cuoi + 1))) cuoi++;
        if ((cuoi - dau + 1) % 2 != 0) return null;
        return hang + ((cotGhe - dau) % 2 == 0 ? cotGhe + 1 : cotGhe - 1);
    }

    // Hai vé phải cộng đúng giá cặp, kể cả khi giá lẻ một đồng.
    public static java.math.BigDecimal giaMotCho(String ma, String loai, java.math.BigDecimal gia,
        java.math.BigDecimal phuThu, java.math.BigDecimal giaCap) {
        if ("COUPLE".equals(loai) && giaCap != null && ma != null && ma.matches("[A-Z](?:[1-9]|[12][0-9]|30)")) {
            var nua = giaCap.divide(java.math.BigDecimal.valueOf(2), 0, java.math.RoundingMode.DOWN);
            return Integer.parseInt(ma.substring(1)) % 2 == 1 ? nua : giaCap.subtract(nua);
        }
        return "VIP".equals(loai) || "COUPLE".equals(loai) ? gia.add(phuThu) : gia;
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
        @Pattern(regexp = "THUONG|VIP|COUPLE")
        String loai,
        @JsonProperty("layout") java.util.List<java.util.List<String>> soDo
    ) {
        public YeuCauSoDo(int cacDong, int soCot, String loai) {
            this(cacDong, soCot, loai, null);
        }

        @jakarta.validation.constraints.AssertTrue(message = "Chọn loại ghế hoặc gửi sơ đồ ghế.")
        @com.fasterxml.jackson.annotation.JsonIgnore
        public boolean isNguonHopLe() {
            return (loai == null) != (soDo == null);
        }
    }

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

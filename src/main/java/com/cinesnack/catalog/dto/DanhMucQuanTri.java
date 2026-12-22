package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.OffsetDateTime;

public final class DanhMucQuanTri {

    private DanhMucQuanTri() {}

    public record YeuCauPhim(
        @com.fasterxml.jackson.annotation.JsonProperty("name")
        @NotBlank
        @Size(max = 200)
        String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("genre")
        @NotBlank
        @Size(max = 100)
        String theLoai,
        @com.fasterxml.jackson.annotation.JsonProperty("description") @Size(max = 2000) String moTa,
        @com.fasterxml.jackson.annotation.JsonProperty("actors") @Size(max = 500) String dienVien,
        @com.fasterxml.jackson.annotation.JsonProperty("duration") @Min(1) @Max(600) int thoiLuong,
        @com.fasterxml.jackson.annotation.JsonProperty("ageRating")
        @NotBlank
        @Pattern(regexp = "P|K|T13|T16|T18|C")
        String phanLoaiDoTuoi,
        @com.fasterxml.jackson.annotation.JsonProperty("posterUrl")
        @Size(max = 500)
        @Pattern(regexp = "^(?:$|https?://[^\\s]+|/(?!/)[^\\s]*)$")
        String duongDanAnh,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotNull
        @Pattern(regexp = "DANG_CHIEU|SAP_CHIEU|NGUNG_CHIEU")
        String trangThai,
        @com.fasterxml.jackson.annotation.JsonProperty("director") @Size(max = 200) String daoDien,
        @com.fasterxml.jackson.annotation.JsonProperty("trailerUrl")
        @Size(max = 500)
        String duongDanTrailer,
        @com.fasterxml.jackson.annotation.JsonProperty("format")
        @Pattern(regexp = "2D|3D")
        String dinhDang
    ) {
        public YeuCauPhim(
            String ten,
            String theLoai,
            String moTa,
            String dienVien,
            int thoiLuong,
            String phanLoaiDoTuoi,
            String duongDanAnh,
            String trangThai
        ) {
            this(
                ten,
                theLoai,
                moTa,
                dienVien,
                thoiLuong,
                phanLoaiDoTuoi,
                duongDanAnh,
                trangThai,
                null,
                null,
                null
            );
        }

        public YeuCauPhim(
            String ten,
            String theLoai,
            String moTa,
            String dienVien,
            int thoiLuong,
            String phanLoaiDoTuoi,
            String duongDanAnh,
            String trangThai,
            String daoDien,
            String duongDanTrailer
        ) {
            this(
                ten,
                theLoai,
                moTa,
                dienVien,
                thoiLuong,
                phanLoaiDoTuoi,
                duongDanAnh,
                trangThai,
                daoDien,
                duongDanTrailer,
                null
            );
        }

        @AssertTrue(message = "Trailer phải là URL HTTPS có máy chủ và không chứa tài khoản.")
        @JsonIgnore
        public boolean isDuongDanTrailerHopLe() {
            if (duongDanTrailer == null || duongDanTrailer.isEmpty()) return true;
            try {
                URI uri = URI.create(duongDanTrailer);
                return (
                    "https".equalsIgnoreCase(uri.getScheme()) &&
                    uri.getHost() != null &&
                    uri.getRawUserInfo() == null
                );
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
    }

    public record YeuCauSuatChieu(
        @com.fasterxml.jackson.annotation.JsonProperty("movieId") @NotNull @Positive Long maPhim,
        @com.fasterxml.jackson.annotation.JsonProperty("roomId") @NotNull @Positive Long maPhong,
        @com.fasterxml.jackson.annotation.JsonProperty("startsAt") @NotNull OffsetDateTime batDau,
        @com.fasterxml.jackson.annotation.JsonProperty("price")
        @DecimalMin(value = "1", message = "Giá vé phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal gia,
        @com.fasterxml.jackson.annotation.JsonProperty("vipSurcharge")
        @DecimalMin("0")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal phuThuVip,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotNull
        @Pattern(
            regexp = "SAP_CHIEU",
            message = "Trạng thái được tính theo giờ chiếu. Để hủy, hãy dùng chức năng hủy suất."
        )
        String trangThai,
        @com.fasterxml.jackson.annotation.JsonProperty("pricingMode")
        @Pattern(regexp = "MANUAL|POLICY")
        String cheDoGia,
        @com.fasterxml.jackson.annotation.JsonProperty("couplePrice")
        @DecimalMin("2") @DecimalMax("9999999999") @Digits(integer = 10, fraction = 0)
        BigDecimal giaCouple
    ) {
        public YeuCauSuatChieu(Long phim, Long phong, OffsetDateTime luc, BigDecimal gia,
            BigDecimal vip, String trangThai, String cheDo) {
            this(phim, phong, luc, gia, vip, trangThai, cheDo, null);
        }

        public YeuCauSuatChieu {
            cheDoGia = cheDoGia == null ? "MANUAL" : cheDoGia;
        }

        public YeuCauSuatChieu(
            Long maPhim,
            Long maPhong,
            OffsetDateTime batDau,
            BigDecimal gia,
            BigDecimal phuThuVip,
            String trangThai
        ) {
            this(maPhim, maPhong, batDau, gia, phuThuVip, trangThai, "MANUAL");
        }

        @AssertTrue(message = "Chế độ nhập tay cần giá cơ bản.")
        @JsonIgnore
        public boolean isGiaNhapTayHopLe() {
            return !"MANUAL".equals(cheDoGia) || gia != null;
        }

        public YeuCauSuatChieu(
            Long maPhim,
            Long maPhong,
            OffsetDateTime batDau,
            BigDecimal gia,
            String trangThai
        ) {
            this(maPhim, maPhong, batDau, gia, BigDecimal.ZERO, trangThai);
        }

        public BigDecimal phuThuVip() {
            return phuThuVip == null ? BigDecimal.ZERO : phuThuVip;
        }
    }

    public record YeuCauLoatSuatChieu(
        @NotEmpty @Size(max = 30) java.util.List<@NotNull @Valid YeuCauSuatChieu> dsSuat
    ) {}

    public record KhungGioTrong(String somNhat, String muonNhat) {}

    public record Phong(
        @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("type") String loai
    ) {}
}

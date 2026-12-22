package com.cinesnack.catalog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class DanhMuc {

    private DanhMuc() {}

    public record Phim(
        @JsonProperty("id") long maSo,
        @JsonProperty("name") String ten,
        @JsonProperty("genre") String theLoai,
        @JsonProperty("description") String moTa,
        @JsonProperty("actors") String dienVien,
        @JsonProperty("duration") int soPhut,
        @JsonProperty("ageRating") String doTuoi,
        @JsonProperty("posterUrl") String poster,
        @JsonProperty("status") String trangThai,
        @JsonProperty("director") String daoDien,
        @JsonProperty("trailerUrl") String duongDanTrailer,
        @JsonProperty("format") String dinhDang
    ) {
        public Phim(
            long maSo,
            String ten,
            String theLoai,
            String moTa,
            String dienVien,
            int soPhut,
            String doTuoi,
            String poster,
            String trangThai
        ) {
            this(
                maSo,
                ten,
                theLoai,
                moTa,
                dienVien,
                soPhut,
                doTuoi,
                poster,
                trangThai,
                null,
                null,
                null
            );
        }
    }

    public record SuatChieu(
        @JsonProperty("id") long maSo,
        @JsonProperty("movieId") long maPhim,
        @JsonProperty("movieName") String tenPhim,
        @JsonProperty("roomId") long maPhong,
        @JsonProperty("roomName") String tenPhong,
        @JsonProperty("startsAt") OffsetDateTime batDau,
        @JsonProperty("endsAt") OffsetDateTime ketThuc,
        @JsonProperty("price") BigDecimal gia,
        @JsonProperty("vipSurcharge") BigDecimal phuThuVip,
        @JsonProperty("status") String trangThai,
        @JsonProperty("pricingMode") String cheDoGia,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("movieFormat") String dinhDangPhim,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("soldTickets") Long soVeDaBan,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("couplePrice") BigDecimal giaCouple
    ) {
        public SuatChieu(long maSo,long maPhim,String tenPhim,long maPhong,String tenPhong,OffsetDateTime batDau,
            OffsetDateTime ketThuc,BigDecimal gia,BigDecimal phuThuVip,String trangThai,String cheDoGia,String dinhDangPhim) {
            this(maSo,maPhim,tenPhim,maPhong,tenPhong,batDau,ketThuc,gia,phuThuVip,trangThai,cheDoGia,dinhDangPhim,null,null);
        }
        public SuatChieu(
            long maSo,
            long maPhim,
            String tenPhim,
            long maPhong,
            String tenPhong,
            OffsetDateTime batDau,
            OffsetDateTime ketThuc,
            BigDecimal gia,
            BigDecimal phuThuVip,
            String trangThai,
            String cheDoGia
        ) {
            this(
                maSo,
                maPhim,
                tenPhim,
                maPhong,
                tenPhong,
                batDau,
                ketThuc,
                gia,
                phuThuVip,
                trangThai,
                cheDoGia,
                null
            );
        }

        public SuatChieu(
            long maSo,
            long maPhim,
            String tenPhim,
            long maPhong,
            String tenPhong,
            OffsetDateTime batDau,
            OffsetDateTime ketThuc,
            BigDecimal gia,
            BigDecimal phuThuVip,
            String trangThai
        ) {
            this(
                maSo,
                maPhim,
                tenPhim,
                maPhong,
                tenPhong,
                batDau,
                ketThuc,
                gia,
                phuThuVip,
                trangThai,
                "MANUAL"
            );
        }

        public SuatChieu(
            long maSo,
            long maPhim,
            String tenPhim,
            long maPhong,
            String tenPhong,
            OffsetDateTime batDau,
            OffsetDateTime ketThuc,
            BigDecimal gia,
            String trangThai
        ) {
            this(
                maSo,
                maPhim,
                tenPhim,
                maPhong,
                tenPhong,
                batDau,
                ketThuc,
                gia,
                BigDecimal.ZERO,
                trangThai
            );
        }
    }

    public record Ghe(
        @JsonProperty("id") long maSo,
        @JsonProperty("code") String ma,
        @JsonProperty("type") String loai,
        @JsonProperty("available") boolean conTrong,
        @JsonProperty("price") BigDecimal gia,
        @JsonProperty("partnerId") Long maGheCap
    ) {
        public Ghe(long maSo, String ma, String loai, boolean conTrong, BigDecimal gia) {
            this(maSo, ma, loai, conTrong, gia, null);
        }
    }

    public record MonAn(
        @JsonProperty("id") long maSo,
        @JsonProperty("name") String ten,
        @JsonProperty("price") BigDecimal gia,
        @JsonProperty("components")
        List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> thanhPhan
    ) {
        public MonAn(long maSo, String ten, BigDecimal gia) {
            this(maSo, ten, gia, List.of());
        }
    }

    public record BapNuoc(
        @JsonProperty("products") List<MonAn> sanPham,
        @JsonProperty("combos") List<MonAn> combo
    ) {}
}

package com.cinesnack.booking.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DonHang(
    @JsonProperty("id") long maSo,
    @JsonProperty("userId") Long maNguoiDung,
    @JsonProperty("code") String ma,
    @JsonProperty("email") String thuDienTu,
    @JsonProperty("total") BigDecimal tongTien,
    @JsonProperty("status") String trangThai,
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'+07:00'")
    @JsonProperty("expiresAt")
    LocalDateTime hetHanLuc,
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'+07:00'")
    @JsonProperty("createdAt")
    LocalDateTime taoLuc,
    @JsonProperty("discountCode") String maGiamGia,
    @JsonProperty("discount") BigDecimal tienGiam
) {
    public DonHang(
        long maSo,
        Long maNguoiDung,
        String ma,
        String thuDienTu,
        BigDecimal tongTien,
        String trangThai,
        LocalDateTime hetHan,
        LocalDateTime taoLuc
    ) {
        this(
            maSo,
            maNguoiDung,
            ma,
            thuDienTu,
            tongTien,
            trangThai,
            hetHan,
            taoLuc,
            null,
            BigDecimal.ZERO
        );
    }
}

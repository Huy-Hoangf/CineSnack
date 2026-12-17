package com.cinesnack.payment.service;

import java.math.BigDecimal;

public record ThanhToanDaXacNhan(
    @com.fasterxml.jackson.annotation.JsonProperty("orderCode") String maDonHang,
    @com.fasterxml.jackson.annotation.JsonProperty("recipient") String nguoiNhan,
    @com.fasterxml.jackson.annotation.JsonProperty("total") BigDecimal tongTien,
    @com.fasterxml.jackson.annotation.JsonProperty("guestAccessToken") String tokenTruyCapDonKhach
) {
    public ThanhToanDaXacNhan(String maDonHang, String nguoiNhan, BigDecimal tongTien) {
        this(maDonHang, nguoiNhan, tongTien, null);
    }
}

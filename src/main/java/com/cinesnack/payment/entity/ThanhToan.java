package com.cinesnack.payment.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ThanhToan(
    @JsonProperty("id") long maSo,
    @JsonProperty("orderId") long maDonHang,
    @JsonProperty("transactionCode") String maGiaoDich,
    @JsonProperty("method") String phuongThuc,
    @JsonProperty("amount") BigDecimal soTien,
    @JsonProperty("status") String trangThai,
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'+07:00'")
    @JsonProperty("paidAt")
    LocalDateTime thanhToanLuc,
    @JsonProperty("cashierId") Long nhanVienThanhToanId,
    @JsonProperty("amountReceived") BigDecimal tienKhachDua,
    @JsonProperty("change") BigDecimal tienThua
) {
    public ThanhToan(
        long maSo,
        long maDonHang,
        String maGiaoDich,
        String phuongThuc,
        BigDecimal soTien,
        String trangThai,
        LocalDateTime thanhToanLuc
    ) {
        this(
            maSo,
            maDonHang,
            maGiaoDich,
            phuongThuc,
            soTien,
            trangThai,
            thanhToanLuc,
            null,
            null,
            null
        );
    }
}

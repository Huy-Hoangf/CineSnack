package com.cinesnack.booking.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record MatHangTrongDon(
    @JsonProperty("id") long maSo,
    @JsonProperty("productId") Long maSanPham,
    @JsonProperty("comboId") Long maCombo,
    @JsonProperty("name") String ten,
    @JsonProperty("quantity") int soLuong,
    @JsonProperty("unitPrice") BigDecimal donGia,
    @JsonProperty("status") String trangThai,
    @JsonProperty("componentsSnapshot") String thanhPhanLucMua
) {
    public MatHangTrongDon(
        long maSo,
        Long maSanPham,
        Long maCombo,
        String ten,
        int soLuong,
        BigDecimal donGia,
        String trangThai
    ) {
        this(maSo, maSanPham, maCombo, ten, soLuong, donGia, trangThai, null);
    }
}

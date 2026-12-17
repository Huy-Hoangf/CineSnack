package com.cinesnack.catalog.dto;

import java.math.BigDecimal;

public record MatHangQuanTri(
    @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
    String kind,
    @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
    @com.fasterxml.jackson.annotation.JsonProperty("price") BigDecimal gia,
    @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
    @com.fasterxml.jackson.annotation.JsonProperty("productType") String loaiSanPham
) {}

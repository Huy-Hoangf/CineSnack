package com.cinesnack.account.dto;

public record TaiKhoanNhanVien(
    @com.fasterxml.jackson.annotation.JsonProperty("id") long maSo,
    @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
    @com.fasterxml.jackson.annotation.JsonProperty("email") String thuDienTu,
    @com.fasterxml.jackson.annotation.JsonProperty("role") String vaiTro,
    @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai
) {}

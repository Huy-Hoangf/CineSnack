package com.cinesnack.account.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record YeuCauDangKy(
    @NotBlank @Size(max = 100) String hoTen,
    @com.fasterxml.jackson.annotation.JsonProperty("email")
    @NotBlank
    @Email
    @Size(max = 150)
    String thuDienTu,
    @NotBlank @Size(min = 8, max = 72) String matKhau
) {}

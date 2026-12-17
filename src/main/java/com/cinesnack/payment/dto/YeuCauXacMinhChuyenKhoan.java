package com.cinesnack.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record YeuCauXacMinhChuyenKhoan(
    @JsonProperty("transactionCode")
    @NotBlank
    @Pattern(regexp = "[A-Za-z0-9_-]{4,100}")
    String maGiaoDich,
    @JsonProperty("amountReceived")
    @NotNull
    @DecimalMin("1")
    @Digits(integer = 10, fraction = 0)
    BigDecimal soTien,
    @JsonProperty("accountNumber") @NotBlank @Size(max = 100) String taiKhoanNhan,
    @JsonProperty("transactionDate") @NotNull LocalDateTime giaoDichLuc,
    @JsonProperty("evidenceId") @NotBlank @Pattern(regexp = "[a-f0-9-]{36}") String maChungTu,
    @JsonProperty("note") @NotBlank @Size(min = 10, max = 500) String ghiChu,
    @JsonProperty("confirmed") @AssertTrue boolean daXacMinh
) {}

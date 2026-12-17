package com.cinesnack.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record YeuCauThanhToanTienMat(
    @JsonProperty("amountReceived")
    @NotNull
    @DecimalMin("0")
    @Digits(integer = 12, fraction = 0)
    BigDecimal tienKhachDua
) {}

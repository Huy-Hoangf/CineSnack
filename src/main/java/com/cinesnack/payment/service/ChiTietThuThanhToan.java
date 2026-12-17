package com.cinesnack.payment.service;

import com.cinesnack.booking.entity.Ve;
import com.cinesnack.invoice.entity.HoaDon;
import java.util.List;

public record ChiTietThuThanhToan(
    @com.fasterxml.jackson.annotation.JsonProperty("invoices") List<HoaDon> cacHoaDon,
    @com.fasterxml.jackson.annotation.JsonProperty("tickets") List<Ve> cacVe,
    @com.fasterxml.jackson.annotation.JsonProperty("accountOrder") boolean donCoTaiKhoan
) {}

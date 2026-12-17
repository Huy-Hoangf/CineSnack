package com.cinesnack.invoice.controller;

import com.cinesnack.invoice.entity.HoaDon;
import com.cinesnack.invoice.service.DichVuHoaDon;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
public class DieuKhienHoaDon {

    private final DichVuHoaDon dichVuHoaDon;

    public DieuKhienHoaDon(DichVuHoaDon dichVuHoaDon) {
        this.dichVuHoaDon = dichVuHoaDon;
    }

    @GetMapping("/api/orders/{code}/invoices")
    public java.util.List<HoaDon> layHoaDon(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        Principal nguoiDung
    ) {
        return dichVuHoaDon.layHoaDon(maDonHang, nguoiDung.getName());
    }
}

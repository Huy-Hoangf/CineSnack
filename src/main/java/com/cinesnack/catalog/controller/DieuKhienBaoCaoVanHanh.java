package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.service.DichVuBaoCaoVanHanh;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports/operations")
public class DieuKhienBaoCaoVanHanh {

    private final DichVuBaoCaoVanHanh dichVu;

    public DieuKhienBaoCaoVanHanh(DichVuBaoCaoVanHanh dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping
    public DichVuBaoCaoVanHanh.BaoCao xem(
        @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tu,
        @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate den,
        Principal principal
    ) {
        return dichVu.xem(tu, den, principal.getName());
    }
}

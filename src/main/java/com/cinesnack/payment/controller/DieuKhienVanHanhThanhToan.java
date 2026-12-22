package com.cinesnack.payment.controller;

import com.cinesnack.payment.repository.KhoThanhToan.DoiSoatSePay;
import com.cinesnack.payment.repository.KhoThanhToan.LanGuiThu;
import com.cinesnack.payment.service.DichVuGuiHoaDon;
import com.cinesnack.payment.service.DichVuThanhToan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@Validated
public class DieuKhienVanHanhThanhToan {

    private final DichVuThanhToan cacThanhToan;
    private final DichVuGuiHoaDon dichVuGui;

    public DieuKhienVanHanhThanhToan(DichVuThanhToan cacThanhToan, DichVuGuiHoaDon dichVuGui) {
        this.cacThanhToan = cacThanhToan;
        this.dichVuGui = dichVuGui;
    }

    @GetMapping("/sepay-review")
    public List<DoiSoatSePay> doiSoat(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        @RequestParam(defaultValue = "") @Size(max = 100) String q,
        Principal nguoiDung
    ) {
        return cacThanhToan.layDoiSoat(trang, kichThuoc, q, nguoiDung.getName());
    }

    @GetMapping("/{code}/invoice-email")
    public List<LanGuiThu> lichSu(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        Principal nguoiDung
    ) {
        return dichVuGui.lichSu(ma, nguoiDung.getName());
    }

    public record YeuCauGuiLai(@Positive @com.fasterxml.jackson.annotation.JsonProperty("attemptId") long maLanGui) {}

    @PostMapping("/{code}/invoice-email/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guiLai(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        @Valid @RequestBody YeuCauGuiLai yeuCau,
        Principal nguoiDung
    ) {
        dichVuGui.guiLai(ma, yeuCau.maLanGui(), nguoiDung.getName());
    }
}

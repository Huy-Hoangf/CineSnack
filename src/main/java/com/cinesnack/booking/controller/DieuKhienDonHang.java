package com.cinesnack.booking.controller;

import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.booking.service.DichVuHetHanDon;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Validated
public class DieuKhienDonHang {

    private final DichVuDonHang dichVuDonHang;
    private final DichVuHetHanDon hetHan;

    public DieuKhienDonHang(DichVuDonHang dichVuDonHang, DichVuHetHanDon hetHan) {
        this.dichVuDonHang = dichVuDonHang;
        this.hetHan = hetHan;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonHang taoDonHang(
        @Validated({
            jakarta.validation.groups.Default.class,
            YeuCauTaoDon.KhiTaoDon.class,
        }) @RequestBody YeuCauTaoDon yeuCau,
        Principal nguoiDung
    ) {
        hetHan.xuLyHetHan();
        return dichVuDonHang.taoDonHang(yeuCau, nguoiDung.getName());
    }

    @GetMapping
    public List<DonHang> layDanhSach(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        Principal nguoiDung
    ) {
        return dichVuDonHang.layDanhSach(nguoiDung.getName(), trang, kichThuoc);
    }

    @GetMapping("/{code}")
    public DichVuDonHang.ChiTiet layChiTiet(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        Principal nguoiDung
    ) {
        return dichVuDonHang.layChiTiet(maDonHang, nguoiDung.getName());
    }

    @PostMapping("/{code}/cancel")
    public DonHang huyDonHang(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        Principal nguoiDung
    ) {
        return dichVuDonHang.huyDonHang(maDonHang, nguoiDung.getName());
    }
}

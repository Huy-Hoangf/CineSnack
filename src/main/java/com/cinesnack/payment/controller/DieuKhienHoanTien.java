package com.cinesnack.payment.controller;

import com.cinesnack.payment.repository.KhoHoanTien.*;
import com.cinesnack.payment.service.DichVuHoanTien;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/refunds")
@Validated
public class DieuKhienHoanTien {

    private final DichVuHoanTien dichVu;

    public DieuKhienHoanTien(DichVuHoanTien dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping
    public List<YeuCau> danhSach(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        @RequestParam(defaultValue = "") @Size(max = 100) String q,
        @RequestParam(name = "status", defaultValue = "") @Pattern(
            regexp = "|CHO_XU_LY|DA_HOAN_TIEN|KHONG_CAN_HOAN"
        ) String trangThai,
        Principal nguoiDung
    ) {
        return dichVu.danhSach(trang, kichThuoc, q, trangThai, nguoiDung.getName());
    }

    @GetMapping("/{id}")
    public ChiTietYeuCau chiTiet(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        return dichVu.chiTiet(maSo, nguoiDung.getName());
    }

    @PostMapping("/{id}/prepare")
    public ChiTietYeuCau chuanBi(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        return dichVu.chuanBi(maSo, nguoiDung.getName());
    }

    @PostMapping("/{id}/confirm-cash")
    public ChiTietYeuCau xacNhanTienMat(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody DichVuHoanTien.XacNhanTienMat yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.xacNhanTienMat(
            maSo,
            yeuCau,
            nguoiDung.getName()
        );
    }

    @PostMapping("/{id}/confirm")
    public ChiTietYeuCau xacNhan(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody DichVuHoanTien.XacNhan yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.xacNhan(maSo, yeuCau, nguoiDung.getName());
    }
}

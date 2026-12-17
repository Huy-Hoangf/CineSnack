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
    public DieuKhienHoanTien(DichVuHoanTien dichVu) { this.dichVu=dichVu; }
    @GetMapping
    public List<YeuCau> danhSach(@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue="20") @Min(1) @Max(100) int size,@RequestParam(defaultValue="") @Size(max=100) String q,
        @RequestParam(defaultValue="") @Pattern(regexp="|CHO_XU_LY|DA_HOAN_TIEN|KHONG_CAN_HOAN") String status,Principal nguoiDung) {
        return dichVu.danhSach(page,size,q,status,nguoiDung.getName());
    }
    @GetMapping("/{id}") public ChiTietYeuCau chiTiet(@PathVariable @Positive long id,Principal nguoiDung) {
        return dichVu.chiTiet(id,nguoiDung.getName());
    }
    @PostMapping("/{id}/prepare") public ChiTietYeuCau chuanBi(@PathVariable @Positive long id,Principal nguoiDung) {
        return dichVu.chuanBi(id,nguoiDung.getName());
    }
    @PostMapping("/{id}/confirm") public ChiTietYeuCau xacNhan(@PathVariable @Positive long id,
        @Valid @RequestBody DichVuHoanTien.XacNhan yeuCau,Principal nguoiDung) {
        return dichVu.xacNhan(id,yeuCau,nguoiDung.getName());
    }
}

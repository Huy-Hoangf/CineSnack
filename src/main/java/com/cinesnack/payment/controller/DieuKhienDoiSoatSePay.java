package com.cinesnack.payment.controller;

import com.cinesnack.payment.repository.KhoDoiSoatSePay;
import com.cinesnack.payment.service.DichVuDoiSoatSePay;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/sepay-review")
@Validated
public class DieuKhienDoiSoatSePay {

    private final DichVuDoiSoatSePay dichVu;

    public DieuKhienDoiSoatSePay(DichVuDoiSoatSePay dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping
    public List<KhoDoiSoatSePay.DongDoiSoat> danhSach(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        @RequestParam(defaultValue = "") @Size(max = 100) String q,
        @RequestParam(name = "status", defaultValue = "") @Size(max = 20) String trangThai,
        @RequestParam(name = "reason", defaultValue = "") @Size(max = 30) String lyDo,
        Principal nguoiDung
    ) {
        return dichVu.danhSach(trang, kichThuoc, q, trangThai, lyDo, nguoiDung.getName());
    }

    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xuLy(
        @PathVariable("id") @Positive long maSo,
        @RequestBody DichVuDoiSoatSePay.KetQua ketQua,
        Principal nguoiDung
    ) {
        dichVu.xuLy(maSo, ketQua, nguoiDung.getName());
    }

    @GetMapping("/{id}")
    public KhoDoiSoatSePay.ChiTiet chiTiet(
        @PathVariable("id") @Positive long maSo,
        Principal nguoiDung
    ) {
        return dichVu.chiTiet(maSo, nguoiDung.getName());
    }
}

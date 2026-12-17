package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.ChinhSachRap;
import com.cinesnack.catalog.service.DichVuChinhSachRap;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin")
public class DieuKhienChinhSachRap {

    private final DichVuChinhSachRap dichVu;

    public DieuKhienChinhSachRap(DichVuChinhSachRap dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping("/rooms/{id}/pricing")
    public ChinhSachRap.BangGiaPhong bangGia(
        @PathVariable("id") @Positive long maSo,
        Principal nguoiDung
    ) {
        return dichVu.bangGia(maSo, nguoiDung.getName());
    }

    @PutMapping("/rooms/{id}/pricing")
    public ChinhSachRap.BangGiaPhong luuBangGia(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody ChinhSachRap.BangGiaPhong yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.luuBangGia(maSo, yeuCau, nguoiDung.getName());
    }

    @GetMapping("/theater-policy")
    public ChinhSachRap.CauHinh chinhSach(Principal nguoiDung) {
        return dichVu.chinhSach(nguoiDung.getName());
    }

    @PutMapping("/theater-policy")
    public ChinhSachRap.CauHinh luuChinhSach(
        @Valid @RequestBody ChinhSachRap.CauHinh yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.luuChinhSach(yeuCau, nguoiDung.getName());
    }
}

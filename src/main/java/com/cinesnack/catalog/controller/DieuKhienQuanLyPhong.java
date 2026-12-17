package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.QuanLyPhong.*;
import com.cinesnack.catalog.service.DichVuQuanLyPhong;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin/rooms")
public class DieuKhienQuanLyPhong {

    private final DichVuQuanLyPhong dichVu;

    public DieuKhienQuanLyPhong(DichVuQuanLyPhong dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping("/management")
    public List<Phong> dsPhong(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        Principal nguoiDung
    ) {
        return dichVu.dsPhong(trang, kichThuoc, nguoiDung.getName());
    }

    @GetMapping("/archived")
    public List<Phong> phongDaLuuTru(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        Principal nguoiDung
    ) {
        return dichVu.phongDaLuuTru(trang, kichThuoc, nguoiDung.getName());
    }

    @PostMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void khoiPhucPhong(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        dichVu.khoiPhucPhong(maSo, nguoiDung.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> taoPhong(@Valid @RequestBody YeuCauPhong yeuCau, Principal nguoiDung) {
        return Map.of("id", dichVu.luuPhong(null, yeuCau, nguoiDung.getName()));
    }

    @PutMapping("/{id}")
    public Map<String, Long> capNhatPhong(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody YeuCauPhong yeuCau,
        Principal nguoiDung
    ) {
        return Map.of("id", dichVu.luuPhong(maSo, yeuCau, nguoiDung.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaPhong(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        dichVu.xoaPhong(maSo, nguoiDung.getName());
    }

    @GetMapping("/{id}/seats")
    public List<Ghe> dsGhe(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        return dichVu.dsGhe(maSo, nguoiDung.getName());
    }

    @PostMapping("/{id}/seats/setup")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Ghe> taoSoDoGhe(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody YeuCauSoDo yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.taoSoDoGhe(maSo, yeuCau, nguoiDung.getName());
    }

    @PutMapping("/{room}/seats/{seat}")
    public Ghe capNhatGhe(
        @PathVariable("room") @Positive long phong,
        @PathVariable("seat") @Positive long ghe,
        @Valid @RequestBody YeuCauGhe yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.luuGhe(phong, ghe, yeuCau, nguoiDung.getName());
    }
}

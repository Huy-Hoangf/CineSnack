package com.cinesnack.catalog.controller;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.MatHangQuanTri;
import com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan;
import com.cinesnack.catalog.service.DichVuQuanLyBapNuoc;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Validated
@RequestMapping("/api/admin/snacks")
public class DieuKhienQuanLyBapNuoc {

    private final DichVuQuanLyBapNuoc cacBapNuoc;
    private final DichVuNguoiDung dichVuNguoiDung;

    public DieuKhienQuanLyBapNuoc(DichVuQuanLyBapNuoc cacBapNuoc, DichVuNguoiDung dichVuNguoiDung) {
        this.cacBapNuoc = cacBapNuoc;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    public record YeuCauCapNhat(
        @com.fasterxml.jackson.annotation.JsonProperty("name") @Size(max = 100) String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("productType")
        @Pattern(regexp = "BAP|NUOC|KHAC")
        String loaiSanPham,
        @com.fasterxml.jackson.annotation.JsonProperty("price")
        @NotNull
        @DecimalMin(value = "1", message = "Giá bán phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal gia,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotBlank
        @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG")
        String trangThai
    ) {}

    public record YeuCauTao(
        @com.fasterxml.jackson.annotation.JsonProperty("name")
        @NotBlank
        @Size(max = 100)
        String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("productType")
        @Pattern(regexp = "BAP|NUOC|KHAC")
        String loaiSanPham,
        @com.fasterxml.jackson.annotation.JsonProperty("price")
        @NotNull
        @DecimalMin(value = "1", message = "Giá bán phải lớn hơn 0 đồng.")
        @DecimalMax("9999999999")
        @Digits(integer = 10, fraction = 0)
        BigDecimal gia,
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotBlank
        @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG")
        String trangThai
    ) {}

    private void yeuCauQuanTri(Principal principal) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName()).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được sửa danh mục bắp nước"
        );
    }

    @GetMapping
    public List<MatHangQuanTri> danhSach(Principal principal) {
        yeuCauQuanTri(principal);
        return cacBapNuoc.danhSach();
    }

    @GetMapping("/combos/{id}/components")
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> thanhPhan(
        @PathVariable("id") @Positive long maSo,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return cacBapNuoc.thanhPhan(maSo);
    }

    @PutMapping("/combos/{id}/components")
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> luuThanhPhan(
        @PathVariable("id") @Positive long maSo,
        @RequestBody @NotEmpty @Size(max = 100) List<@Valid ThanhPhan> cacPhan,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return cacBapNuoc.luuThanhPhan(maSo, cacPhan);
    }

    @PostMapping("/{kind}")
    @ResponseStatus(HttpStatus.CREATED)
    public MatHangQuanTri taoMatHang(
        @PathVariable("kind") @Pattern(regexp = "products|combos") String loaiMatHang,
        @Valid @RequestBody YeuCauTao yeuCau,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return cacBapNuoc.taoMatHang(
            "products".equals(loaiMatHang),
            yeuCau.ten(),
            yeuCau.loaiSanPham(),
            yeuCau.gia(),
            yeuCau.trangThai()
        );
    }

    @PutMapping("/{kind}/{id}")
    public MatHangQuanTri capNhatMatHang(
        @PathVariable("kind") @Pattern(regexp = "products|combos") String loaiMatHang,
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody YeuCauCapNhat tienThua,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return cacBapNuoc.capNhatMatHang(
            "products".equals(loaiMatHang),
            maSo,
            tienThua.ten(),
            tienThua.loaiSanPham(),
            tienThua.gia(),
            tienThua.trangThai()
        );
    }

    @DeleteMapping("/{kind}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaMatHang(
        @PathVariable("kind") @Pattern(regexp = "products|combos") String loaiMatHang,
        @PathVariable("id") @Positive long maSo,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        cacBapNuoc.xoaMatHang("products".equals(loaiMatHang), maSo);
    }
}

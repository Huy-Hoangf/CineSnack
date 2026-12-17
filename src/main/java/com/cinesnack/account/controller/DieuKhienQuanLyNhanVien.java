package com.cinesnack.account.controller;

import com.cinesnack.account.dto.TaiKhoanNhanVien;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoQuanLyNhanVien;
import com.cinesnack.account.service.DichVuNguoiDung;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/staff")
@org.springframework.validation.annotation.Validated
public class DieuKhienQuanLyNhanVien {

    private final KhoQuanLyNhanVien khoDuLieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final com.cinesnack.account.service.DichVuQuanLyNhanVien dichVuQuanLy;

    public DieuKhienQuanLyNhanVien(
        KhoQuanLyNhanVien khoDuLieu,
        DichVuNguoiDung dichVuNguoiDung,
        com.cinesnack.account.service.DichVuQuanLyNhanVien dichVuQuanLy
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dichVuQuanLy = dichVuQuanLy;
    }

    public record YeuCauTao(
        @com.fasterxml.jackson.annotation.JsonProperty("name")
        @NotBlank
        @Size(max = 100)
        String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("email")
        @NotBlank
        @Email
        @Size(max = 150)
        String thuDienTu,
        @com.fasterxml.jackson.annotation.JsonProperty("password")
        @NotBlank
        @Size(min = 8, max = 100)
        String matKhau,
        @com.fasterxml.jackson.annotation.JsonProperty("role")
        @NotNull
        @Pattern(regexp = "NHAN_VIEN|QUAN_TRI")
        String vaiTro
    ) {}

    public record TrangThai(
        @com.fasterxml.jackson.annotation.JsonProperty("status")
        @NotNull
        @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG")
        String trangThai
    ) {}

    private NguoiDung yeuCauQuanTri(Principal principal) {
        var quanTri = dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName());
        if (!"QUAN_TRI".equals(quanTri.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý nhân viên"
        );
        return quanTri;
    }

    @GetMapping
    public List<TaiKhoanNhanVien> danhSach(
        @RequestParam(defaultValue = "") @Size(max = 100) String q,
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return khoDuLieu.danhSach(q.trim(), trang, kichThuoc);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaiKhoanNhanVien taoNhanVien(@Valid @RequestBody YeuCauTao yeuCau, Principal principal) {
        return dichVuQuanLy.tao(yeuCau.ten(),yeuCau.thuDienTu(),yeuCau.matKhau(),yeuCau.vaiTro(),principal.getName());
    }

    @PutMapping("/{id}/status")
    public TaiKhoanNhanVien doiTrangThai(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody TrangThai yeuCau,
        Principal principal
    ) {
        var quanTri = yeuCauQuanTri(principal);
        if (
            khoDuLieu.doiTrangThaiCoNhatKy(maSo, yeuCau.trangThai(), quanTri.maSo()) != 1
        ) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên");
        return khoDuLieu.timTheoMa(maSo);
    }

    public record Ten(
        @com.fasterxml.jackson.annotation.JsonProperty("name") @NotBlank @Size(max = 100) String ten
    ) {}

    @PutMapping("/{id}/name")
    public TaiKhoanNhanVien doiHoTen(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody Ten yeuCau,
        Principal principal
    ) {
        var quanTri = yeuCauQuanTri(principal);
        if (
            khoDuLieu.doiHoTen(maSo, yeuCau.ten().trim(), quanTri.maSo()) != 1
        ) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên");
        return khoDuLieu.timTheoMa(maSo);
    }

    @GetMapping("/{id}/history")
    public List<KhoQuanLyNhanVien.NhatKy> lichSu(
        @PathVariable("id") @Positive long maSo,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return khoDuLieu.lichSu(maSo);
    }
}

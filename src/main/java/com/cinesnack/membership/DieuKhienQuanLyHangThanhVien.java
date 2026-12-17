package com.cinesnack.membership;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/membership-tiers")
@Validated
public class DieuKhienQuanLyHangThanhVien {
    private final DichVuQuanLyHangThanhVien dichVu;
    public DieuKhienQuanLyHangThanhVien(DichVuQuanLyHangThanhVien dichVu) { this.dichVu=dichVu; }
    @GetMapping public List<KhoHangThanhVien.Hang> danhSach(Principal nguoiDung) { return dichVu.danhSach(nguoiDung.getName()); }
    @PutMapping("/{code}") public void capNhat(@PathVariable("code") @Pattern(regexp="[A-Z0-9_]{1,16}") String maHang,
        @RequestBody @Valid KhoHangThanhVien.CauHinh cauHinh,Principal nguoiDung) { dichVu.capNhat(maHang,cauHinh,nguoiDung.getName()); }
}

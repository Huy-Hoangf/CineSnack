package com.cinesnack.common.controller;

import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.common.service.DichVuTraCuuNhatKy;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin/audit-log")
public class DieuKhienNhatKyQuanTri {
    private final DichVuTraCuuNhatKy dichVu;
    public DieuKhienNhatKyQuanTri(DichVuTraCuuNhatKy dichVu) { this.dichVu=dichVu; }
    @GetMapping
    public List<KhoNhatKyQuanTri.DongNhatKy> danhSach(@RequestParam(name="page",defaultValue="0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name="size",defaultValue="20") @Min(1) @Max(100) int kichThuoc,
        @RequestParam(name="q",defaultValue="") @Size(max=100) String tim,
        @RequestParam(name="action",defaultValue="") @Pattern(regexp="[A-Z_]{0,60}") String hanhDong,Principal nguoiDung) {
        return dichVu.danhSach(trang,kichThuoc,tim,hanhDong,nguoiDung.getName());
    }
}

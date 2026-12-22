package com.cinesnack.catalog.controller;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.repository.KhoBaoCao;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/reports")
public class DieuKhienBaoCao {

    private final KhoBaoCao khoDuLieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;

    public DieuKhienBaoCao(KhoBaoCao khoDuLieu, DichVuNguoiDung dichVuNguoiDung, Clock dongHo) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
    }

    @GetMapping("/daily")
    public KhoBaoCao.BaoCaoNgay baoCaoNgay(
        @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngay,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return khoDuLieu.baoCaoNgay(ngay);
    }

    @GetMapping("/upcoming")
    public java.util.List<KhoBaoCao.BaoCaoNgay> baoCaoSapToi(Principal principal) {
        yeuCauQuanTri(principal);
        LocalDate homNay = LocalDate.now(dongHo);
        return khoDuLieu.khoangNgay(homNay.plusDays(1), homNay.plusDays(7), true);
    }

    @GetMapping("/range")
    public java.util.List<KhoBaoCao.BaoCaoNgay> khoangNgay(
        @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tu,
        @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate den,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        if (
            tu.isAfter(den) ||
            java.time.temporal.ChronoUnit.DAYS.between(tu, den) > 365 ||
            tu.isBefore(LocalDate.of(1, 1, 1)) ||
            den.isAfter(LocalDate.of(9998, 12, 31))
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Chọn khoảng từ 1 đến 366 ngày hợp lệ"
            );
        }
        return khoDuLieu.khoangNgay(tu, den);
    }

    private void yeuCauQuanTri(Principal principal) {
        if (!"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName()).vaiTro())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ quản trị được xem báo cáo"
            );
        }
    }
}

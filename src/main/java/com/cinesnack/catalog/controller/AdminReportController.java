package com.cinesnack.catalog.controller;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.repository.AdminReportRepository;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final AdminReportRepository khoDuLieu;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;

    public AdminReportController(
        AdminReportRepository khoDuLieu,
        UserService dichVuNguoiDung,
        Clock dongHo
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
    }

    @GetMapping("/daily")
    public AdminReportRepository.Daily baoCaoNgay(
        @RequestParam @DateTimeFormat(
            iso = DateTimeFormat.ISO.DATE
        ) LocalDate date,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return khoDuLieu.baoCaoNgay(date);
    }

    @GetMapping("/upcoming")
    public java.util.List<AdminReportRepository.Daily> baoCaoSapToi(Principal principal) {
        yeuCauQuanTri(principal);
        LocalDate today = LocalDate.now(dongHo);
        return khoDuLieu.khoangNgay(today.plusDays(1), today.plusDays(7), true);
    }

    @GetMapping("/range")
    public java.util.List<AdminReportRepository.Daily> khoangNgay(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        if (from.isAfter(to) || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 365
            || from.isBefore(LocalDate.of(1, 1, 1)) || to.isAfter(LocalDate.of(9998, 12, 31))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chọn khoảng từ 1 đến 366 ngày hợp lệ");
        }
        return khoDuLieu.khoangNgay(from, to);
    }

    private void yeuCauQuanTri(Principal principal) {
        if (!"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName()).vaiTro())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ quản trị được xem báo cáo");
        }
    }
}

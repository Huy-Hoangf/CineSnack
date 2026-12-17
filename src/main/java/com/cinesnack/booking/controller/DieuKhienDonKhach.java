package com.cinesnack.booking.controller;

import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import com.cinesnack.booking.security.QuyenTruyCapDonKhach;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.booking.service.DichVuHetHanDon;
import com.cinesnack.invoice.entity.HoaDon;
import com.cinesnack.invoice.service.DichVuHoaDon;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/guest/orders")
@Validated
public class DieuKhienDonKhach {

    private final DichVuDonHang donHang;
    private final DichVuHoaDon hoaDon;
    private final DichVuHetHanDon hetHan;
    private final QuyenTruyCapDonKhach quyenKhach;
    private final DichVuTokenDonKhach tokenDonKhach;

    public DieuKhienDonKhach(
        DichVuDonHang donHang,
        DichVuHoaDon hoaDon,
        DichVuHetHanDon hetHan,
        QuyenTruyCapDonKhach quyenKhach,
        DichVuTokenDonKhach tokenDonKhach
    ) {
        this.donHang = donHang;
        this.hoaDon = hoaDon;
        this.hetHan = hetHan;
        this.quyenKhach = quyenKhach;
        this.tokenDonKhach = tokenDonKhach;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonHang taoDonHang(
        @Validated({
            jakarta.validation.groups.Default.class,
            YeuCauTaoDon.KhiTaoDon.class,
        }) @RequestBody YeuCauTaoDon yeuCau,
        HttpSession session
    ) {
        hetHan.xuLyHetHan();
        DonHang don = donHang.taoDonKhach(yeuCau, DichVuDonHang.bamSha256(session.getId()), quyenKhach.layMaDon(session));
        quyenKhach.ghiNhanDonDaTao(session, don);
        return don;
    }

    @GetMapping
    public List<DonHang> layDanhSach(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int kichThuoc,
        HttpSession session
    ) {
        return donHang.layDanhSachKhach(quyenKhach.layMaDon(session), trang, kichThuoc);
    }

    @GetMapping("/{code}")
    public DichVuDonHang.ChiTiet layChiTiet(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        @RequestHeader(name = "X-Guest-Access-Token", required = false) String token,
        HttpSession session
    ) {
        return donHang.layChiTietKhach(ma, duocPhepDoc(ma, token, session));
    }

    @PostMapping("/{code}/cancel")
    public DonHang huyDonHang(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        HttpSession session
    ) {
        return donHang.huyDonKhach(ma, quyenKhach.layMaDon(session));
    }

    @GetMapping("/{code}/invoices")
    public List<HoaDon> layHoaDon(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        @RequestHeader(name = "X-Guest-Access-Token", required = false) String token,
        HttpSession session
    ) {
        return hoaDon.layHoaDonKhach(ma, duocPhepDoc(ma, token, session));
    }

    private java.util.Set<String> duocPhepDoc(String ma, String token, HttpSession session) {
        var trongPhien = quyenKhach.layMaDon(session);
        return trongPhien.contains(ma) || tokenDonKhach.hopLe(ma, token)
            ? java.util.Set.of(ma)
            : java.util.Set.of();
    }
}

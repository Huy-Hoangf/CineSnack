package com.cinesnack.booking.controller;

import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.booking.service.DichVuHetHanDon;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin/orders")
public class DieuKhienDonTaiQuay {

    private final DichVuDonHang donHang;
    private final DichVuHetHanDon hetHan;

    public DieuKhienDonTaiQuay(DichVuDonHang donHang, DichVuHetHanDon hetHan) {
        this.donHang = donHang;
        this.hetHan = hetHan;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonHang taoDonTaiQuay(
        @Validated({
            jakarta.validation.groups.Default.class,
            YeuCauTaoDon.KhiTaoDon.class,
        }) @RequestBody YeuCauTaoDon yeuCau,
        Principal nguoiDung
    ) {
        hetHan.xuLyHetHan();
        return donHang.taoDonTaiQuay(yeuCau, nguoiDung.getName());
    }

    @PostMapping("/member-preview")
    public DichVuDonHang.BaoGiaThanhVienTaiQuay xemTruocThanhVien(
        @Valid @RequestBody YeuCauTaoDon yeuCau, Principal nguoiDung
    ) {
        return donHang.xemTruocThanhVienTaiQuay(yeuCau, nguoiDung.getName());
    }

    @GetMapping
    public List<DonHang> layDanhSach(
        @RequestParam(name = "q", defaultValue = "") @Size(max = 100) String tuTim,
        @RequestParam(name = "status", defaultValue = "") @Pattern(
            regexp = "|CHO_THANH_TOAN|DA_THANH_TOAN|HUY"
        ) String trangThai,
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int soLuong,
        Principal nguoiDung
    ) {
        return donHang.layDanhSachQuanTri(nguoiDung.getName(), tuTim, trangThai, trang, soLuong);
    }

    @GetMapping("/snack-pickups")
    public List<KhoDonHang.MonChoNhan> choNhanBapNuoc(Principal nguoiDung) {
        return donHang.choNhanBapNuoc(nguoiDung.getName());
    }

    public record YeuCauQuetBapNuoc(
        @com.fasterxml.jackson.annotation.JsonProperty("code")
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9]{1,100}")
        String ma
    ) {}

    public record KetQuaQuetBapNuoc(@com.fasterxml.jackson.annotation.JsonProperty("deliveredLines") int soDongDaGiao) {}

    @PostMapping("/snack-pickups/scan")
    public KetQuaQuetBapNuoc quetMaBapNuoc(
        @Valid @RequestBody YeuCauQuetBapNuoc yeuCau,
        Principal nguoiDung
    ) {
        return new KetQuaQuetBapNuoc(donHang.giaoTheoHoaDon(yeuCau.ma(), nguoiDung.getName()));
    }

    @PostMapping("/{code}/snacks/{itemId}/deliver")
    public DichVuDonHang.ChiTiet giaoBapNuoc(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        @PathVariable("itemId") @Min(1) long maMatHang,
        Principal nguoiDung
    ) {
        return donHang.giaoBapNuoc(ma, maMatHang, nguoiDung.getName());
    }
}

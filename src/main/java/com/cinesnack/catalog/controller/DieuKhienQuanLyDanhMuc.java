package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin")
public class DieuKhienQuanLyDanhMuc {

    private final DichVuQuanLyDanhMuc dichVu;

    public DieuKhienQuanLyDanhMuc(DichVuQuanLyDanhMuc dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping("/movies")
    public List<DanhMuc.Phim> dsPhim(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "100") @Min(1) @Max(100) int kichThuoc,
        Principal principal
    ) {
        return dichVu.dsPhim(principal.getName(), trang, kichThuoc);
    }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public DanhMuc.Phim taoPhim(
        @Valid @RequestBody DanhMucQuanTri.YeuCauPhim yeuCau,
        Principal principal
    ) {
        return dichVu.luuPhim(null, yeuCau, principal.getName());
    }

    @PutMapping("/movies/{id}")
    public DanhMuc.Phim capNhatPhim(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody DanhMucQuanTri.YeuCauPhim yeuCau,
        Principal principal
    ) {
        return dichVu.luuPhim(maSo, yeuCau, principal.getName());
    }

    @DeleteMapping("/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaPhim(@PathVariable("id") @Positive long maSo, Principal principal) {
        dichVu.xoaPhim(maSo, principal.getName());
    }

    @GetMapping("/showtimes")
    public List<DanhMuc.SuatChieu> dsSuatChieu(
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "100") @Min(1) @Max(100) int kichThuoc,
        Principal principal
    ) {
        return dichVu.dsSuatChieu(principal.getName(), trang, kichThuoc);
    }

    @GetMapping("/showtimes/timeline")
    public List<DanhMuc.SuatChieu> lichChieu(
        @RequestParam("date") LocalDate ngay,
        @RequestParam(name = "roomId", required = false) @Positive Long maPhong,
        @RequestParam(name = "status", defaultValue = "") @Pattern(
            regexp = "|SAP_CHIEU|DANG_CHIEU|DA_CHIEU|HUY"
        ) String trangThai,
        Principal principal
    ) {
        return dichVu.lichChieu(principal.getName(), ngay, maPhong, trangThai);
    }

    @GetMapping("/showtimes/availability")
    public List<DanhMucQuanTri.KhungGioTrong> gioTrong(
        @RequestParam("movieId") @Positive long maPhim,
        @RequestParam("roomId") @Positive long maPhong,
        @RequestParam("date") LocalDate ngay,
        Principal principal
    ) {
        return dichVu.gioTrong(maPhim, maPhong, ngay, principal.getName());
    }

    @PostMapping("/showtimes/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<DanhMuc.SuatChieu> taoNhieuSuat(
        @Valid @RequestBody DanhMucQuanTri.YeuCauLoatSuatChieu yeuCau,
        Principal principal
    ) {
        return dichVu.taoNhieuSuat(yeuCau.dsSuat(), principal.getName());
    }

    @PostMapping("/showtimes")
    @ResponseStatus(HttpStatus.CREATED)
    public DanhMuc.SuatChieu taoSuatChieu(
        @Valid @RequestBody DanhMucQuanTri.YeuCauSuatChieu yeuCau,
        Principal principal
    ) {
        return dichVu.luuSuatChieu(null, yeuCau, principal.getName());
    }

    @PutMapping("/showtimes/{id}")
    public DanhMuc.SuatChieu capNhatSuatChieu(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody DanhMucQuanTri.YeuCauSuatChieu yeuCau,
        Principal principal
    ) {
        return dichVu.luuSuatChieu(maSo, yeuCau, principal.getName());
    }

    @DeleteMapping("/showtimes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaSuatChieu(@PathVariable("id") @Positive long maSo, Principal principal) {
        dichVu.xoaSuatChieu(maSo, principal.getName());
    }

    @GetMapping("/rooms")
    public List<DanhMucQuanTri.Phong> dsPhong(Principal principal) {
        return dichVu.dsPhong(principal.getName());
    }
}

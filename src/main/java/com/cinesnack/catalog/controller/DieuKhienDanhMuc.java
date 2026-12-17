package com.cinesnack.catalog.controller;

import com.cinesnack.booking.service.DichVuHetHanDon;
import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.service.DichVuDanhMuc;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api")
public class DieuKhienDanhMuc {

    private final DichVuDanhMuc danhMuc;
    private final DichVuHetHanDon hetHan;

    public DieuKhienDanhMuc(DichVuDanhMuc danhMuc, DichVuHetHanDon hetHan) {
        this.danhMuc = danhMuc;
        this.hetHan = hetHan;
    }

    @GetMapping("/movies")
    public List<DanhMuc.Phim> layPhim(
        @RequestParam(name = "q", defaultValue = "") @Size(max = 100) String tu,
        @RequestParam(name = "status", defaultValue = "") @Pattern(
            regexp = "|DANG_CHIEU|SAP_CHIEU"
        ) String trangThai,
        @RequestParam(name = "page", defaultValue = "0") @Min(0) @Max(1000000) int trang,
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(100) int soLuong
    ) {
        return danhMuc.layPhim(tu, trangThai, trang, soLuong);
    }

    @GetMapping("/movies/{id}")
    public DanhMuc.Phim layPhimTheoMa(@PathVariable("id") @Positive long maPhim) {
        return danhMuc.layPhimTheoMa(maPhim);
    }

    @GetMapping("/showtimes")
    public List<DanhMuc.SuatChieu> laySuat(
        @RequestParam(name = "movieId", required = false) @Positive Long maPhim
    ) {
        return danhMuc.laySuat(maPhim);
    }

    @GetMapping("/showtimes/{id}/seats")
    public List<DanhMuc.Ghe> layGhe(@PathVariable("id") @Positive long maSuat) {
        hetHan.xuLyHetHan();
        return danhMuc.layGhe(maSuat);
    }

    @GetMapping("/snacks")
    public DanhMuc.BapNuoc layBapNuoc() {
        return danhMuc.layBapNuoc();
    }
}

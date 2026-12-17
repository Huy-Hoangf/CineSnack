package com.cinesnack.payment.controller;

import com.cinesnack.payment.dto.YeuCauThanhToanTienMat;
import com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan;
import com.cinesnack.payment.entity.ThanhToan;
import com.cinesnack.payment.service.DichVuThanhToan;
import com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/{code}/payments")
@Validated
public class DieuKhienThanhToan {

    private final DichVuThanhToan dichVuThanhToan;

    private final DichVuXacMinhChuyenKhoan dichVuXacMinh;

    public DieuKhienThanhToan(
        DichVuThanhToan dichVuThanhToan,
        DichVuXacMinhChuyenKhoan dichVuXacMinh
    ) {
        this.dichVuXacMinh = dichVuXacMinh;
        this.dichVuThanhToan = dichVuThanhToan;
    }

    @PostMapping("/cash")
    public DichVuThanhToan.BienLai thanhToanTaiQuay(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        @Valid @RequestBody YeuCauThanhToanTienMat yeuCau,
        Principal nguoiDung
    ) {
        return dichVuThanhToan.thanhToanTaiQuay(
            maDonHang,
            yeuCau.tienKhachDua(),
            nguoiDung.getName()
        );
    }

    @PostMapping("/transfer")
    public ThanhToan xacNhanChuyenKhoan(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        @Valid @RequestBody YeuCauXacMinhChuyenKhoan yeuCau,
        Principal nguoiDung
    ) {
        return dichVuXacMinh.xacNhan(maDonHang, yeuCau, nguoiDung.getName());
    }

    @GetMapping
    public List<ThanhToan> layDanhSach(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDonHang,
        Principal nguoiDung
    ) {
        return dichVuThanhToan.layDanhSach(maDonHang, nguoiDung.getName());
    }
}

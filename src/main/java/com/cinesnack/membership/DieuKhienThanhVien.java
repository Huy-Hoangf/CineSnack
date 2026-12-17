package com.cinesnack.membership;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/membership")
public class DieuKhienThanhVien {

    private final KhoDonHang khoDonHang;
    private final DichVuNguoiDung dichVuNguoiDung;

    public DieuKhienThanhVien(KhoDonHang khoDonHang, DichVuNguoiDung dichVuNguoiDung) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    @GetMapping("/me")
    public KhoDonHang.HangThanhVien layHangCuaToi(Principal nguoiDung) {
        var taiKhoan = dichVuNguoiDung.layTaiKhoanHoatDong(nguoiDung.getName());
        return khoDonHang.layHangThanhVien(taiKhoan.maSo());
    }
}

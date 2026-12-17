package com.cinesnack.account.controller;

import com.cinesnack.account.service.DichVuNguoiDung;
import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class DieuKhienNguoiDung {

    private final DichVuNguoiDung nguoiDung;

    public DieuKhienNguoiDung(DichVuNguoiDung nguoiDung) {
        this.nguoiDung = nguoiDung;
    }

    @GetMapping("/api/auth/me")
    public Map<String, Object> layTaiKhoan(Principal principal) {
        var u = nguoiDung.layTaiKhoanHoatDong(principal.getName());
        return Map.of("id", u.maSo(), "email", u.thuDienTu(), "role", u.vaiTro());
    }
}

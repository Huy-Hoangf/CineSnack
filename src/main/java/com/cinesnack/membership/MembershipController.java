package com.cinesnack.membership;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.repository.OrderRepository;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/membership")
public class MembershipController {
    private final OrderRepository khoDonHang;
    private final UserService dichVuNguoiDung;

    public MembershipController(OrderRepository khoDonHang, UserService dichVuNguoiDung) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    @GetMapping("/me")
    public OrderRepository.HangThanhVien layHangCuaToi(Principal nguoiDung) {
        var taiKhoan = dichVuNguoiDung.layTaiKhoanHoatDong(nguoiDung.getName());
        return khoDonHang.layHangThanhVien(taiKhoan.maSo());
    }
}

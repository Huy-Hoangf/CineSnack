package com.cinesnack.booking.service;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.OrderRepository;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SnackPickupService {
    private final OrderRepository khoDonHang;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final OrderQueryService query;

    public SnackPickupService(OrderRepository khoDonHang, UserService dichVuNguoiDung, Clock dongHo, OrderQueryService query) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.query = query;
    }

    @org.springframework.transaction.annotation.Transactional
    public OrderService.Details giaoBapNuoc(
        String maDon,
        long chiTietId,
        String emailNhanVien
    ) {
        User nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được giao bắp nước"
        );
        khoDonHang.timVaKhoa(maDon);
        LocalDateTime luc = LocalDateTime.now(dongHo).truncatedTo(
            ChronoUnit.SECONDS
        );
        if (
            khoDonHang.giaoBapNuoc(maDon, chiTietId, nhanVien.maSo(), luc) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Món không hợp lệ, chưa thanh toán hoặc đã giao"
        );
        return query.chiTiet(khoDonHang.timTheoMa(maDon));
    }

    public List<OrderRepository.Pickup> choNhanBapNuoc(String emailNhanVien) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được xem món chờ nhận"
        );
        return khoDonHang.choNhanBapNuoc();
    }

    @org.springframework.transaction.annotation.Transactional
    public int giaoTheoHoaDon(String code, String email) {
        User staff = dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if (!staff.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN, "Chỉ nhân viên được giao bắp nước"
        );
        int count = khoDonHang.giaoTheoHoaDon(code.trim(), staff.maSo(),
            LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS));
        if (count == 0) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Hóa đơn không hợp lệ, chưa thanh toán hoặc đã nhận hết");
        return count;
    }
}

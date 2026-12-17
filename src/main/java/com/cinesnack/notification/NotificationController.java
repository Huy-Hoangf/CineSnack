package com.cinesnack.notification;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.repository.OrderRepository;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository khoThongBao;
    private final OrderRepository khoDonHang;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;

    public NotificationController(NotificationRepository khoThongBao, OrderRepository khoDonHang,
            UserService dichVuNguoiDung, Clock dongHo) {
        this.khoThongBao = khoThongBao;
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
    }

    @GetMapping
    public List<NotificationRepository.ThongBao> layThongBao(Principal nguoiDung) {
        long maNguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(nguoiDung.getName()).maSo();
        var hang = khoDonHang.layHangThanhVien(maNguoiDung);
        return khoThongBao.layThongBao(maNguoiDung, hang.tongChiTieu(), LocalDateTime.now(dongHo));
    }

    @PostMapping("/{ma}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void danhDauDaDoc(@PathVariable("ma") String maGiamGia, Principal nguoiDung) {
        long maNguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(nguoiDung.getName()).maSo();
        var hang = khoDonHang.layHangThanhVien(maNguoiDung);
        var hienTai = LocalDateTime.now(dongHo);
        if (khoThongBao.layThongBao(maNguoiDung, hang.tongChiTieu(), hienTai).stream()
                .noneMatch(thongBao -> thongBao.maGiamGia().equals(maGiamGia)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo đang áp dụng.");
        khoThongBao.danhDauDaDoc(maGiamGia, maNguoiDung, hienTai);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void danhDauTatCa(Principal nguoiDung) {
        long ma = dichVuNguoiDung.layTaiKhoanHoatDong(nguoiDung.getName()).maSo();
        khoThongBao.danhDauTatCa(ma, khoDonHang.layHangThanhVien(ma).tongChiTieu(), LocalDateTime.now(dongHo));
    }
}

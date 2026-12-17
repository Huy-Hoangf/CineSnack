package com.cinesnack.booking.service;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.KhoDonHang;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuGiaoBapNuoc {

    private final KhoDonHang khoDonHang;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuTraCuuDon dichVuTraCuu;

    public DichVuGiaoBapNuoc(
        KhoDonHang khoDonHang,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuTraCuuDon dichVuTraCuu
    ) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.dichVuTraCuu = dichVuTraCuu;
    }

    @org.springframework.transaction.annotation.Transactional
    public DichVuDonHang.ChiTiet giaoBapNuoc(String maDon, long chiTietId, String emailNhanVien) {
        NguoiDung nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được giao bắp nước"
        );
        khoDonHang.timVaKhoa(maDon);
        LocalDateTime luc = LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS);
        if (
            khoDonHang.giaoBapNuoc(maDon, chiTietId, nhanVien.maSo(), luc) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Món không hợp lệ, chưa thanh toán hoặc đã giao"
        );
        return dichVuTraCuu.chiTiet(khoDonHang.timTheoMa(maDon));
    }

    public List<KhoDonHang.MonChoNhan> choNhanBapNuoc(String emailNhanVien) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được xem món chờ nhận"
        );
        return khoDonHang.choNhanBapNuoc();
    }

    @org.springframework.transaction.annotation.Transactional
    public int giaoTheoHoaDon(String ma, String thuDienTu) {
        NguoiDung nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được giao bắp nước"
        );
        int dem = khoDonHang.giaoTheoHoaDon(
            ma.trim(),
            nhanVien.maSo(),
            LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS)
        );
        if (dem == 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Hóa đơn không hợp lệ, chưa thanh toán hoặc đã nhận hết"
        );
        return dem;
    }
}

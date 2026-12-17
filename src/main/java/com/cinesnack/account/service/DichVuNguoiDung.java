package com.cinesnack.account.service;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuNguoiDung {

    private final KhoNguoiDung khoNguoiDung;

    public DichVuNguoiDung(KhoNguoiDung khoNguoiDung) {
        this.khoNguoiDung = khoNguoiDung;
    }

    public NguoiDung layTaiKhoanHoatDong(String thuDienTu) {
        NguoiDung nguoiDung = khoNguoiDung.timTheoThuDienTu(thuDienTu);
        if (nguoiDung == null || !"HOAT_DONG".equals(nguoiDung.trangThai())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản không hoạt động");
        }
        return nguoiDung;
    }

    public void kiemTraQuyenTruyCapDon(NguoiDung nguoiDung, DonHang donHang) {
        if (donHang == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy đơn hàng"
        );
        if (
            !nguoiDung.laNhanVien() && !Long.valueOf(nguoiDung.maSo()).equals(donHang.maNguoiDung())
        ) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Bạn không có quyền truy cập đơn hàng này"
            );
        }
    }
}

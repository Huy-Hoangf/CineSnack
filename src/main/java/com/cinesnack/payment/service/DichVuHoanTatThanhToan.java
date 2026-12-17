package com.cinesnack.payment.service;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import com.cinesnack.invoice.service.DichVuHoaDon;
import com.cinesnack.payment.repository.KhoThanhToan;
import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuHoanTatThanhToan {

    private final KhoDonHang khoDonHang;
    private final KhoThanhToan khoThanhToan;
    private final DichVuHoaDon dichVuHoaDon;
    private final ApplicationEventPublisher suKien;
    private final DichVuTokenDonKhach tokenDonKhach;

    public DichVuHoanTatThanhToan(
        KhoDonHang khoDonHang,
        KhoThanhToan khoThanhToan,
        DichVuHoaDon dichVuHoaDon,
        ApplicationEventPublisher suKien,
        DichVuTokenDonKhach tokenDonKhach
    ) {
        this.khoDonHang = khoDonHang;
        this.khoThanhToan = khoThanhToan;
        this.dichVuHoaDon = dichVuHoaDon;
        this.suKien = suKien;
        this.tokenDonKhach = tokenDonKhach;
    }

    private ThanhToanDaXacNhan suKienThu(DonHang donHang) {
        return new ThanhToanDaXacNhan(
            donHang.ma(),
            donHang.thuDienTu(),
            donHang.tongTien(),
            tokenDonKhach == null ? null : tokenDonKhach.tao(donHang)
        );
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void hoanTatThanhToan(DonHang donHang, LocalDateTime hienTai) {
        if (khoDonHang.doiTrangThai(donHang.maSo(), "CHO_THANH_TOAN", "DA_THANH_TOAN") != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn hàng đã thay đổi");
        }
        khoDonHang.xacNhanChiTietDaThanhToan(donHang.maSo());
        dichVuHoaDon.phatHanh(donHang, hienTai);
        if (donHang.thuDienTu() != null && !donHang.thuDienTu().isBlank()) {
            khoThanhToan.choGuiHoaDon(donHang.maSo(), hienTai);
            suKien.publishEvent(suKienThu(donHang));
        }
    }
}

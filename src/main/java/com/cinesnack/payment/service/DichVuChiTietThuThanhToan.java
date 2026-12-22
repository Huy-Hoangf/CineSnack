package com.cinesnack.payment.service;

import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.invoice.repository.KhoHoaDon;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DichVuChiTietThuThanhToan {

    private final KhoDonHang khoDonHang;
    private final KhoHoaDon cacHoaDon;

    public DichVuChiTietThuThanhToan(KhoDonHang khoDonHang, KhoHoaDon cacHoaDon) {
        this.khoDonHang = khoDonHang;
        this.cacHoaDon = cacHoaDon;
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public ChiTietThuThanhToan taiDonDaThanhToan(String ma) {
        var donHang = khoDonHang.timTheoMa(ma);
        if (donHang == null || !"DA_THANH_TOAN".equals(donHang.trangThai())) {
            throw new IllegalStateException("Không tìm thấy đơn đã thanh toán");
        }
        var daPhatHanh = cacHoaDon.timTheoDonHang(donHang.maSo());
        if (daPhatHanh.isEmpty()) throw new IllegalStateException("Đơn chưa có hóa đơn");
        return new ChiTietThuThanhToan(
            daPhatHanh,
            khoDonHang.layVe(donHang.maSo()),
            donHang.maNguoiDung() != null
        );
    }
}

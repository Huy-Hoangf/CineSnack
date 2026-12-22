package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.payment.repository.KhoThanhToan;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuThanhToanSePay {

    private final KhoDonHang khoDonHang;
    private final KhoThanhToan khoThanhToan;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuHoanTatThanhToan dichVuHoanTat;

    public DichVuThanhToanSePay(
        KhoDonHang khoDonHang,
        KhoThanhToan khoThanhToan,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuHoanTatThanhToan dichVuHoanTat
    ) {
        this.khoDonHang = khoDonHang;
        this.khoThanhToan = khoThanhToan;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.dichVuHoanTat = dichVuHoanTat;
    }

    @Transactional
    public boolean xacNhanSePay(String maDon, long idSePay, BigDecimal soTienNhan) {
        DonHang don = khoDonHang.timVaKhoa(maDon);
        LocalDateTime luc = LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS);
        if (khoThanhToan.daNhanSePay(idSePay)) return true;
        // Một giao dịch đã vào đối soát giữ nguyên bằng chứng ban đầu, kể cả sau hoàn tiền.
        if (khoThanhToan.daDoiSoatSePay(idSePay)) return false;
        String lyDo = lyDoDoiSoat(don, soTienNhan, luc);
        if (lyDo != null) {
            khoThanhToan.luuDoiSoatSePay(
                idSePay,
                maDon,
                soTienNhan,
                don == null ? null : don.tongTien(),
                lyDo,
                luc
            );
            return false;
        }

        khoThanhToan.taoThanhToanSePay(don.maSo(), soTienNhan, idSePay, luc);
        dichVuHoanTat.hoanTatThanhToan(don, luc);
        return true;
    }

    private String lyDoDoiSoat(DonHang don, BigDecimal daNhan, LocalDateTime hienTai) {
        if (don == null) return "KHONG_TIM_THAY_DON";
        if ("DA_THANH_TOAN".equals(don.trangThai())) return "DON_DA_THANH_TOAN";
        if (don.hetHanLuc() != null && !don.hetHanLuc().isAfter(hienTai)) return "HET_HAN";
        if (!"CHO_THANH_TOAN".equals(don.trangThai())) return "DON_KHONG_CHO_THANH_TOAN";
        if (daNhan.compareTo(don.tongTien()) != 0) return "SAI_SO_TIEN";
        if (
            !khoDonHang.coTheThanhToan(don.maSo(), hienTai) ||
            khoDonHang.tinhTongChiTiet(don.maSo()).compareTo(don.tongTien()) != 0
        ) {
            return "CHI_TIET_KHONG_KHOP";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<KhoThanhToan.DoiSoatSePay> layDoiSoat(
        int trang,
        int kichThuoc,
        String tuKhoaTim,
        String thuDienTu
    ) {
        if (!dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).laNhanVien()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return khoThanhToan.layDoiSoatSePay(trang, kichThuoc, tuKhoaTim.trim());
    }
}

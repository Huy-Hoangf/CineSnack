package com.cinesnack.payment.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.payment.repository.PaymentRepository;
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
public class SepayPaymentService {
    private final OrderRepository khoDonHang;
    private final PaymentRepository khoThanhToan;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final PaymentCompletionService completion;

    public SepayPaymentService(
        OrderRepository khoDonHang,
        PaymentRepository khoThanhToan,
        UserService dichVuNguoiDung,
        Clock dongHo,
        PaymentCompletionService completion
    ) {
        this.khoDonHang = khoDonHang;
        this.khoThanhToan = khoThanhToan;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.completion = completion;
    }

    @Transactional
    public boolean xacNhanSePay(String maDon, long idSePay, BigDecimal soTienNhan) {
        Order don = khoDonHang.timVaKhoa(maDon);
        LocalDateTime luc = LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS);
        if (khoThanhToan.daNhanSePay(idSePay)) return true;
        // Một giao dịch đã vào đối soát giữ nguyên bằng chứng ban đầu, kể cả sau hoàn tiền.
        if (khoThanhToan.daDoiSoatSePay(idSePay)) return false;
        String lyDo = lyDoDoiSoat(don, soTienNhan, luc);
        if (lyDo != null) {
            khoThanhToan.luuDoiSoatSePay(idSePay, maDon, soTienNhan, don == null ? null : don.tongTien(), lyDo, luc);
            return false;
        }

        khoThanhToan.taoThanhToanSePay(don.maSo(), soTienNhan, idSePay, luc);
        completion.hoanTatThanhToan(don, luc);
        return true;
    }

    private String lyDoDoiSoat(Order don, BigDecimal received, LocalDateTime now) {
        if (don == null) return "KHONG_TIM_THAY_DON";
        if ("DA_THANH_TOAN".equals(don.trangThai())) return "DON_DA_THANH_TOAN";
        if (don.hetHanLuc() != null && !don.hetHanLuc().isAfter(now)) return "HET_HAN";
        if (!"CHO_THANH_TOAN".equals(don.trangThai())) return "DON_KHONG_CHO_THANH_TOAN";
        if (received.compareTo(don.tongTien()) != 0) return "SAI_SO_TIEN";
        if (!khoDonHang.coTheThanhToan(don.maSo(), now)
            || khoDonHang.tinhTongChiTiet(don.maSo()).compareTo(don.tongTien()) != 0) {
            return "CHI_TIET_KHONG_KHOP";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public List<PaymentRepository.SepayReview> layDoiSoat(int page, int size, String search, String email) {
        if (!dichVuNguoiDung.layTaiKhoanHoatDong(email).laNhanVien()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return khoThanhToan.layDoiSoatSePay(page, size, search.trim());
    }
}

package com.cinesnack.payment.service;

import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.repository.PaymentRepository;
import java.time.LocalDateTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentCompletionService {
    private final OrderRepository khoDonHang;
    private final PaymentRepository khoThanhToan;
    private final InvoiceService dichVuHoaDon;
    private final ApplicationEventPublisher events;
    private final GuestOrderTokenService guestTokens;

    public PaymentCompletionService(
        OrderRepository khoDonHang,
        PaymentRepository khoThanhToan,
        InvoiceService dichVuHoaDon,
        ApplicationEventPublisher events,
        GuestOrderTokenService guestTokens
    ) {
        this.khoDonHang = khoDonHang;
        this.khoThanhToan = khoThanhToan;
        this.dichVuHoaDon = dichVuHoaDon;
        this.events = events;
        this.guestTokens = guestTokens;
    }

    private PaymentConfirmed emailEvent(Order order) {
        return new PaymentConfirmed(
            order.ma(),
            order.thuDienTu(),
            order.tongTien(),
            guestTokens == null ? null : guestTokens.tao(order)
        );
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void hoanTatThanhToan(Order donHang, LocalDateTime hienTai) {
        if (
            khoDonHang.doiTrangThai(
                donHang.maSo(),
                "CHO_THANH_TOAN",
                "DA_THANH_TOAN"
            ) != 1
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Đơn hàng đã thay đổi"
            );
        }
        khoDonHang.xacNhanChiTietDaThanhToan(donHang.maSo());
        dichVuHoaDon.phatHanh(donHang, hienTai);
        if (
            donHang.thuDienTu() != null && !donHang.thuDienTu().isBlank()
        ) {
            khoThanhToan.choGuiHoaDon(donHang.maSo(), hienTai);
            events.publishEvent(emailEvent(donHang));
        }
    }
}

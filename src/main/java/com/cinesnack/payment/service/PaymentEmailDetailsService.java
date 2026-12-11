package com.cinesnack.payment.service;

import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.invoice.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentEmailDetailsService {

    private final OrderRepository orders;
    private final InvoiceRepository invoices;

    public PaymentEmailDetailsService(OrderRepository orders, InvoiceRepository invoices) {
        this.orders = orders;
        this.invoices = invoices;
    }

    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public PaymentEmailDetails taiDonDaThanhToan(String code) {
        var order = orders.timTheoMa(code);
        if (order == null || !"DA_THANH_TOAN".equals(order.trangThai())) {
            throw new IllegalStateException("Không tìm thấy đơn đã thanh toán");
        }
        var issued = invoices.timTheoDonHang(order.maSo());
        if (issued.isEmpty()) throw new IllegalStateException("Đơn chưa có hóa đơn");
        return new PaymentEmailDetails(issued, orders.layVe(order.maSo()), order.maNguoiDung() != null);
    }
}

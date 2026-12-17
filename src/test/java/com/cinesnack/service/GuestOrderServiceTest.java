package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.repository.UserRepository;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.service.OrderService;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.entity.Payment;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.service.PaymentService;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class GuestOrderServiceTest {

    @Test
    void nhanVienDocVaThuTienDonKhachNhungNguoiDungCungThuDienTuKhongDocDuoc() {
        var orders = mock(OrderRepository.class);
        var userRepository = mock(UserRepository.class);
        var dichVuNguoiDung = new UserService(userRepository);
        var payments = mock(PaymentRepository.class);
        var invoices = mock(InvoiceService.class);
        var dongHo = Clock.fixed(
            Instant.parse("2026-10-15T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh")
        );
        var now = LocalDateTime.now(dongHo);
        var guestOrder = new Order(
            7,
            null,
            "DHGUEST",
            "guest@example.com",
            new BigDecimal("75000"),
            "CHO_THANH_TOAN",
            now.plusMinutes(15),
            now
        );
        when(orders.timTheoMa("DHGUEST")).thenReturn(guestOrder);
        when(orders.timVaKhoa("DHGUEST")).thenReturn(guestOrder);
        when(userRepository.timTheoThuDienTu("staff@example.com")).thenReturn(
            new User(2, "staff@example.com", "unused", "NHAN_VIEN", "HOAT_DONG")
        );
        when(userRepository.timTheoThuDienTu("guest@example.com")).thenReturn(
            new User(
                3,
                "guest@example.com",
                "unused",
                "KHACH_HANG",
                "HOAT_DONG"
            )
        );
        var dichVu = new OrderService(
            orders,
            mock(BookingCatalogRepository.class),
            dichVuNguoiDung,
            dongHo, mock(com.cinesnack.discount.DiscountRepository.class)
        );

        assertEquals(
            guestOrder,
            dichVu.layChiTiet("DHGUEST", "staff@example.com").donHang()
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.layChiTiet("DHGUEST", "guest@example.com")
            )
                .getStatusCode()
                .value()
        );

        when(orders.laDonTaiQuay(7L)).thenReturn(true);
        when(orders.coTheThanhToan(7, now)).thenReturn(true);
        when(orders.tinhTongChiTiet(7)).thenReturn(new BigDecimal("75000"));
        when(
            orders.doiTrangThai(7, "CHO_THANH_TOAN", "DA_THANH_TOAN")
        ).thenReturn(1);
        var payment = new Payment(
            8,
            7,
            "TM01",
            "TIEN_MAT",
            new BigDecimal("75000"),
            "THANH_CONG",
            now
        );
        when(payments.taoThanhToanTienMat(eq(7L), any(), eq(now), anyLong(), any(), any())).thenReturn(
            payment
        );
        var receipt = new PaymentService(
            orders,
            payments,
            invoices,
            dichVuNguoiDung,
            dongHo,
            event -> {}
        ).thanhToanTaiQuay(
            "DHGUEST",
            new BigDecimal("100000"),
            "staff@example.com"
        );
        assertEquals(payment, receipt.giaoDich());
        assertEquals(0, new BigDecimal("25000").compareTo(receipt.tienThua()));
        verify(invoices).phatHanh(guestOrder, now);
    }
}

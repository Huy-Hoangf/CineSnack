package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.service.PaymentService;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ThanhToanThuCongTest {
    @Test
    void nhanVienKhongDuocXacNhanChiBangMaNhapTay() {
        var nguoiDung = mock(UserService.class);
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new User(7, "staff", "", "NHAN_VIEN", "HOAT_DONG"));
        var dichVu = new PaymentService(mock(OrderRepository.class), mock(PaymentRepository.class),
            mock(InvoiceService.class), nguoiDung, Clock.systemUTC(), suKien -> {});
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> dichVu.xacNhanChuyenKhoan("DH1", "BANK123", BigDecimal.TEN, "staff")).getStatusCode().value());
    }
}

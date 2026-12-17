package com.cinesnack.service;

import com.cinesnack.payment.service.*;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.account.service.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SepayReplayTest {
    @Test void giaoDichDaDoiSoatKhongDuocPhatHanhVeKhiReplay() {
        var kho = mock(PaymentRepository.class);
        var don = mock(OrderRepository.class);
        var hoanTat = mock(PaymentCompletionService.class);
        when(kho.daDoiSoatSePay(123)).thenReturn(true);
        var dichVu = new SepayPaymentService(don,kho,mock(UserService.class),Clock.systemUTC(),hoanTat);
        assertFalse(dichVu.xacNhanSePay("DH01",123,BigDecimal.TEN));
        verify(kho,never()).luuDoiSoatSePay(anyLong(),any(),any(),any(),any(),any());
        verifyNoInteractions(hoanTat);
    }
}

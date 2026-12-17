package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.service.*;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class GuiLaiWebhookSePayKiemThu {

    @Test
    void giaoDichDaDoiSoatKhongDuocPhatHanhVeKhiReplay() {
        var kho = mock(KhoThanhToan.class);
        var don = mock(KhoDonHang.class);
        var hoanTat = mock(DichVuHoanTatThanhToan.class);
        when(kho.daDoiSoatSePay(123)).thenReturn(true);
        var dichVu = new DichVuThanhToanSePay(
            don,
            kho,
            mock(DichVuNguoiDung.class),
            Clock.systemUTC(),
            hoanTat
        );
        assertFalse(dichVu.xacNhanSePay("DH01", 123, BigDecimal.TEN));
        verify(kho, never()).luuDoiSoatSePay(anyLong(), any(), any(), any(), any(), any());
        verifyNoInteractions(hoanTat);
    }
}

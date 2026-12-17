package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.invoice.service.DichVuHoaDon;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.service.DichVuThanhToan;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ThanhToanThuCongKiemThu {

    @Test
    void nhanVienKhongDuocXacNhanChiBangMaNhapTay() {
        var nguoiDung = mock(DichVuNguoiDung.class);
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        var dichVu = new DichVuThanhToan(
            mock(KhoDonHang.class),
            mock(KhoThanhToan.class),
            mock(DichVuHoaDon.class),
            nguoiDung,
            Clock.systemUTC(),
            suKien -> {}
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.xacNhanChuyenKhoan("DH1", "BANK123", BigDecimal.TEN, "staff")
            )
                .getStatusCode()
                .value()
        );
    }
}

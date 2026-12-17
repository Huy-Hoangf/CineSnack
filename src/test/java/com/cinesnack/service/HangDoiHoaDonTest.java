package com.cinesnack.service;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

class HangDoiHoaDonTest {
    @Test
    void khoiDongLaiDocDonDangChoVaKhongGuiLapKhiKhongLayDuocQuyen() throws Exception {
        var kho = mock(PaymentRepository.class);
        var don = mock(OrderRepository.class);
        var gmail = mock(GmailEmailClient.class);
        var chiTiet = mock(PaymentEmailDetailsService.class);
        var pdf = mock(PaymentInvoicePdf.class);
        var maKhach = mock(GuestOrderTokenService.class);
        Clock dongHo = Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"), ZoneOffset.UTC);
        var hienTai = LocalDateTime.now(dongHo);
        var daTra = new Order(1, null, "DH01", "khach@example.test", BigDecimal.TEN,
            "DA_THANH_TOAN", hienTai.minusMinutes(1), hienTai.minusMinutes(10));
        when(kho.layMaDonChoGui(5)).thenReturn(List.of("DH01"));
        when(don.timTheoMa("DH01")).thenReturn(daTra);
        when(kho.batDauGuiHoaDon("DH01", hienTai)).thenReturn(1L, (Long) null);
        var noiDung = new PaymentEmailDetails(List.of(), List.of(), false);
        when(chiTiet.taiDonDaThanhToan("DH01")).thenReturn(noiDung);
        when(pdf.taoPdf(any(), eq(noiDung))).thenReturn(new byte[] {1});
        when(gmail.guiThu(any(), eq(noiDung), any())).thenReturn(GmailEmailClient.Result.UNKNOWN);
        var dichVu = new InvoiceEmailDelivery(kho, don, mock(UserService.class), maKhach,
            gmail, chiTiet, pdf, mock(PlatformTransactionManager.class), dongHo);
        dichVu.xuLyHangDoi();
        dichVu.xuLyHangDoi();
        verify(gmail, times(1)).guiThu(any(), any(), any());
        verify(kho).ketThucGuiHoaDon(1L, "UNKNOWN", hienTai);
        verify(kho, times(2)).danhDauGuiChuaXacDinh(hienTai.minusMinutes(5), hienTai);
    }

    @Test
    void hangDoiRongKhongGoiGmail() {
        var kho = mock(PaymentRepository.class);
        var gmail = mock(GmailEmailClient.class);
        var dichVu = new InvoiceEmailDelivery(kho, mock(OrderRepository.class), mock(UserService.class),
            mock(GuestOrderTokenService.class), gmail, mock(PaymentEmailDetailsService.class),
            mock(PaymentInvoicePdf.class), mock(PlatformTransactionManager.class), Clock.systemUTC());
        dichVu.xuLyHangDoi();
        verifyNoInteractions(gmail);
    }
}

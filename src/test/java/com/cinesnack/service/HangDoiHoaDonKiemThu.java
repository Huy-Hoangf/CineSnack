package com.cinesnack.service;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.service.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

class HangDoiHoaDonKiemThu {

    @Test
    void khoiDongLaiDocDonDangChoVaKhongGuiLapKhiKhongLayDuocQuyen() throws Exception {
        var kho = mock(KhoThanhToan.class);
        var don = mock(KhoDonHang.class);
        var gmail = mock(DichVuGuiThuGmail.class);
        var chiTiet = mock(DichVuChiTietThuThanhToan.class);
        var pdf = mock(BoTaoPdfHoaDon.class);
        var maKhach = mock(DichVuTokenDonKhach.class);
        Clock dongHo = Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"), ZoneOffset.UTC);
        var hienTai = LocalDateTime.now(dongHo);
        var daTra = new DonHang(
            1,
            null,
            "DH01",
            "khach@example.test",
            BigDecimal.TEN,
            "DA_THANH_TOAN",
            hienTai.minusMinutes(1),
            hienTai.minusMinutes(10)
        );
        when(kho.layMaDonChoGui(5)).thenReturn(List.of("DH01"));
        when(don.timTheoMa("DH01")).thenReturn(daTra);
        when(kho.batDauGuiHoaDon("DH01", hienTai)).thenReturn(1L, (Long) null);
        var noiDung = new ChiTietThuThanhToan(List.of(), List.of(), false);
        when(chiTiet.taiDonDaThanhToan("DH01")).thenReturn(noiDung);
        when(pdf.taoPdf(any(), eq(noiDung))).thenReturn(new byte[] { 1 });
        when(gmail.guiThu(any(), eq(noiDung), any())).thenReturn(DichVuGuiThuGmail.KetQua.UNKNOWN);
        var dichVu = new DichVuGuiHoaDon(
            kho,
            don,
            mock(DichVuNguoiDung.class),
            maKhach,
            gmail,
            chiTiet,
            pdf,
            mock(PlatformTransactionManager.class),
            dongHo
        );
        dichVu.xuLyHangDoi();
        dichVu.xuLyHangDoi();
        verify(gmail, times(1)).guiThu(any(), any(), any());
        verify(kho).ketThucGuiHoaDon(1L, "UNKNOWN", hienTai);
        verify(kho, times(2)).danhDauGuiChuaXacDinh(hienTai.minusMinutes(5), hienTai);
    }

    @Test
    void hangDoiRongKhongGoiGmail() {
        var kho = mock(KhoThanhToan.class);
        var gmail = mock(DichVuGuiThuGmail.class);
        var dichVu = new DichVuGuiHoaDon(
            kho,
            mock(KhoDonHang.class),
            mock(DichVuNguoiDung.class),
            mock(DichVuTokenDonKhach.class),
            gmail,
            mock(DichVuChiTietThuThanhToan.class),
            mock(BoTaoPdfHoaDon.class),
            mock(PlatformTransactionManager.class),
            Clock.systemUTC()
        );
        dichVu.xuLyHangDoi();
        verifyNoInteractions(gmail);
    }
}

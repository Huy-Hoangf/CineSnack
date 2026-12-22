package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.catalog.repository.KhoHuySuat;
import com.cinesnack.catalog.service.DichVuHuySuat;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuHuySuatKiemThu {

    final KhoHuySuat kho = mock(KhoHuySuat.class);
    final KhoDonHang don = mock(KhoDonHang.class);
    final DichVuNguoiDung users = mock(DichVuNguoiDung.class);
    final Clock clock = Clock.fixed(
        Instant.parse("2026-10-13T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    final LocalDateTime hienTai = LocalDateTime.now(clock);
    final com.cinesnack.payment.service.DichVuHoanTien hoan =
        mock(com.cinesnack.payment.service.DichVuHoanTien.class);
    final DichVuHuySuat service = new DichVuHuySuat(kho, don, users, clock, hoan);

    KhoHuySuat.XemTruoc preview(long scanned) {
        return new KhoHuySuat.XemTruoc(
            3, List.of(),
            hienTai.plusHours(2), "Phim", "P1",
            hienTai.plusHours(1),
            "SAP_CHIEU",
            false,
            1,
            0,
            2,
            scanned,
            new BigDecimal("75000"),
            1,
            List.of()
        );
    }

    @Test
    void dungKhanCapKhiDaSoatVaDaNhan() {
        prepare();
        var suat = spy(preview(2));
        when(suat.batDau()).thenReturn(hienTai.minusMinutes(5));
        when(kho.xemTruoc(3)).thenReturn(suat);
        when(kho.coBapNuocDaNhan(3)).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> service.huy(3, "Mất điện", true, "admin"));
        service.dungKhanCap(3, "Mất điện", true, "admin");
        verify(kho).ghiNhanHuy(3, 9, "Mất điện", hienTai, true);
        verify(kho).taoYeuCauHoan(3);
    }

    @Test
    void chanDungKhiHetGioHoacThieuXacNhan() {
        prepare();
        var suat = spy(preview(1));
        when(suat.ketThuc()).thenReturn(hienTai);
        when(kho.xemTruoc(3)).thenReturn(suat);
        assertThrows(ResponseStatusException.class, () -> service.dungKhanCap(3, "Lỗi", true, "admin"));
        assertThrows(ResponseStatusException.class, () -> service.dungKhanCap(3, "Lỗi", false, "admin"));
        verify(kho, never()).taoYeuCauHoan(3);
    }

    void prepare() {
        when(users.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(9, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        when(kho.xemTruoc(3)).thenReturn(preview(0));
        when(kho.maDonAnhHuong(3)).thenReturn(List.of("DH1"));
        when(don.timVaKhoa("DH1")).thenReturn(
            new DonHang(1, 2L, "DH1", null, new BigDecimal("75000"), "DA_THANH_TOAN", null, hienTai)
        );
        when(kho.khoaSuat(3)).thenReturn(true);
        when(kho.coDonChuaTraHonHop(3)).thenReturn(false);
    }

    @Test
    void huyPaidChiTaoYeuCauHoanKhongGhiHoanThanhCong() {
        prepare();
        when(kho.maHoanToanBo(3)).thenReturn(List.of(71L));
        service.huy(3, "Mất điện", true, "admin");
        verify(hoan).chuanBi(71L, "admin");
        var thuTu = inOrder(don, kho);
        thuTu.verify(don).timVaKhoa("DH1");
        thuTu.verify(kho).khoaSuat(3);
        thuTu.verify(kho).khoaVe(3);
        verify(kho).ghiNhanHuy(eq(3L), eq(9L), eq("Mất điện"), eq(hienTai), eq(false));
        verify(kho).taoYeuCauHoan(3);
        verify(kho).voHieuHoaVeVaDonChuaTra(3);
    }

    @Test
    void chanHuyKhiKhachDaNhanBapNuoc() {
        prepare();
        when(kho.coBapNuocDaNhan(3)).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> service.huy(3, "Mất điện", true, "admin"));
        verify(kho, never()).ghiNhanHuy(anyLong(), anyLong(), anyString(), any(), anyBoolean());
        verifyNoInteractions(hoan);
    }

    @Test
    void veDaSoatBiChanTruocKhiGhi() {
        prepare();
        when(kho.xemTruoc(3)).thenReturn(preview(1));
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                service.huy(3, "Mất điện", true, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(kho, never()).ghiNhanHuy(anyLong(), anyLong(), anyString(), any(), anyBoolean());
    }

    @Test
    void donMoiChenGiuaDanhSachVaKhoaSuatBuocThuLaiAnToan() {
        prepare();
        when(kho.maDonAnhHuong(3)).thenReturn(List.of("DH1"), List.of("DH1", "DH2"));
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                service.huy(3, "Mất điện", true, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(kho, never()).ghiNhanHuy(anyLong(), anyLong(), anyString(), any(), anyBoolean());
    }

    @Test
    void nhanVienKhongDuocHuy() {
        when(users.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(2, "staff", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                service.huy(3, "Mất điện", true, "staff")
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(kho, don);
    }
}

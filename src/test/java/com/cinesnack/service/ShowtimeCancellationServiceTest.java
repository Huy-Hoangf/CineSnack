package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.catalog.repository.ShowtimeCancellationRepository;
import com.cinesnack.catalog.service.ShowtimeCancellationService;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ShowtimeCancellationServiceTest {
    final ShowtimeCancellationRepository kho = mock(ShowtimeCancellationRepository.class);
    final OrderRepository don = mock(OrderRepository.class);
    final UserService users = mock(UserService.class);
    final Clock clock = Clock.fixed(Instant.parse("2026-10-13T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
    final LocalDateTime now = LocalDateTime.now(clock);
    final ShowtimeCancellationService service = new ShowtimeCancellationService(kho, don, users, clock);
    ShowtimeCancellationRepository.Preview preview(long scanned) {
        return new ShowtimeCancellationRepository.Preview(3, now.plusHours(1), "SAP_CHIEU", false,
            1, 0, 2, scanned, new BigDecimal("75000"), 1, List.of());
    }
    void prepare() {
        when(users.layTaiKhoanHoatDong("admin")).thenReturn(new User(9,"admin","hash","QUAN_TRI","HOAT_DONG"));
        when(kho.xemTruoc(3)).thenReturn(preview(0));
        when(kho.maDonAnhHuong(3)).thenReturn(List.of("DH1"));
        when(don.timVaKhoa("DH1")).thenReturn(new Order(1,2L,"DH1",null,new BigDecimal("75000"),"DA_THANH_TOAN",null,now));
        when(kho.khoaSuat(3)).thenReturn(true);
        when(kho.coDonChuaTraHonHop(3)).thenReturn(false);
    }
    @Test void huyPaidChiTaoYeuCauHoanKhongGhiHoanThanhCong() {
        prepare(); service.huy(3,"Mất điện",true,"admin");
        var thuTu = inOrder(don,kho);
        thuTu.verify(don).timVaKhoa("DH1");
        thuTu.verify(kho).khoaSuat(3);
        thuTu.verify(kho).khoaVe(3);
        verify(kho).ghiNhanHuy(eq(3L),eq(9L),eq("Mất điện"),eq(now));
        verify(kho).taoYeuCauHoan(3);
        verify(kho).voHieuHoaVeVaDonChuaTra(3);
    }
    @Test void veDaSoatBiChanTruocKhiGhi() {
        prepare(); when(kho.xemTruoc(3)).thenReturn(preview(1));
        assertEquals(409, assertThrows(ResponseStatusException.class,()->service.huy(3,"Mất điện",true,"admin")).getStatusCode().value());
        verify(kho,never()).ghiNhanHuy(anyLong(),anyLong(),anyString(),any());
    }
    @Test void donMoiChenGiuaDanhSachVaKhoaSuatBuocThuLaiAnToan() {
        prepare(); when(kho.maDonAnhHuong(3)).thenReturn(List.of("DH1"),List.of("DH1","DH2"));
        assertEquals(409, assertThrows(ResponseStatusException.class,()->service.huy(3,"Mất điện",true,"admin")).getStatusCode().value());
        verify(kho,never()).ghiNhanHuy(anyLong(),anyLong(),anyString(),any());
    }
    @Test void nhanVienKhongDuocHuy() {
        when(users.layTaiKhoanHoatDong("staff")).thenReturn(new User(2,"staff","hash","NHAN_VIEN","HOAT_DONG"));
        assertEquals(403, assertThrows(ResponseStatusException.class,()->service.huy(3,"Mất điện",true,"staff")).getStatusCode().value());
        verifyNoInteractions(kho,don);
    }
}

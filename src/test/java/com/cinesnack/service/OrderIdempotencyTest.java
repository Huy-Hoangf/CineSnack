package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.service.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class OrderIdempotencyTest {
    private final OrderRepository khoDon = mock(OrderRepository.class);
    private final UserService nguoiDung = mock(UserService.class);
    private final OrderPricingService tinhGia = mock(OrderPricingService.class);
    private final OrderService dichVu = new OrderService(khoDon, nguoiDung, tinhGia,
        mock(OrderQueryService.class), mock(SnackPickupService.class));
    private final CreateOrderRequest yeuCau = new CreateOrderRequest("test@example.com",null,List.of(),
        List.of(new CreateOrderRequest.SnackChoice(1L,1)),List.of(),null,"retry-1");
    private final Order donCu = new Order(1,7L,"DHOLD","test@example.com",BigDecimal.TEN,"HUY",
        LocalDateTime.of(2026,1,1,10,0),LocalDateTime.of(2026,1,1,9,45));

    @Test
    void retryTraDungDonCuKeCaDaHetHanKhongTinhGiaHayGiuVoucherLanHai() {
        when(nguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(new User(7,"customer","hash","KHACH_HANG","HOAT_DONG"));
        when(khoDon.timYeuCauDaKhoa("KHACH:7","retry-1")).thenReturn(
            new OrderRepository.YeuCauDaTao(donCu,OrderService.dauVanTayYeuCau(yeuCau)));
        assertSame(donCu,dichVu.taoDonHang(yeuCau,"customer"));
        verifyNoInteractions(tinhGia);
        verify(khoDon,never()).themVe(anyLong(),anyLong(),anyLong(),any());
    }

    @Test
    void cungMaKhacPayloadBiTuChoiTruocTinhGia() {
        when(nguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(new User(7,"customer","hash","KHACH_HANG","HOAT_DONG"));
        when(khoDon.timYeuCauDaKhoa("KHACH:7","retry-1")).thenReturn(new OrderRepository.YeuCauDaTao(donCu,"khac"));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->dichVu.taoDonHang(yeuCau,"customer")).getStatusCode().value());
        verifyNoInteractions(tinhGia);
    }

    @Test
    void guestPhaiCoPhamViPhienKhongDuocDungRequestIdLamQuyen() {
        assertEquals(400,assertThrows(ResponseStatusException.class,()->dichVu.taoDonKhach(yeuCau)).getStatusCode().value());
        verifyNoInteractions(khoDon,tinhGia);
    }

    @Test
    void guestVaNhanVienCoPhamViRieng() {
        when(khoDon.timYeuCauDaKhoa("KHACH_VANG:abc","retry-1")).thenReturn(
            new OrderRepository.YeuCauDaTao(donCu,OrderService.dauVanTayYeuCau(yeuCau)));
        assertSame(donCu,dichVu.taoDonKhach(yeuCau,"abc"));
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(new User(8,"staff","hash","NHAN_VIEN","HOAT_DONG"));
        when(khoDon.timYeuCauDaKhoa("QUAY:8","retry-1")).thenReturn(
            new OrderRepository.YeuCauDaTao(donCu,OrderService.dauVanTayYeuCau(yeuCau)));
        assertSame(donCu,dichVu.taoDonTaiQuay(yeuCau,"staff"));
        verifyNoInteractions(tinhGia);
    }
}

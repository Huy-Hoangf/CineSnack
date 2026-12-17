package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ChongTaoDonTrungKiemThu {

    private final KhoDonHang khoDon = mock(KhoDonHang.class);
    private final DichVuNguoiDung nguoiDung = mock(DichVuNguoiDung.class);
    private final DichVuTinhGiaDonHang tinhGia = mock(DichVuTinhGiaDonHang.class);
    private final DichVuDonHang dichVu = new DichVuDonHang(
        khoDon,
        nguoiDung,
        tinhGia,
        mock(DichVuTraCuuDon.class),
        mock(DichVuGiaoBapNuoc.class)
    );
    private final YeuCauTaoDon yeuCau = new YeuCauTaoDon(
        "test@example.com",
        null,
        List.of(),
        List.of(new YeuCauTaoDon.LuaChonSanPham(1L, 1)),
        List.of(),
        null,
        "retry-1"
    );
    private final DonHang donCu = new DonHang(
        1,
        7L,
        "DHOLD",
        "test@example.com",
        BigDecimal.TEN,
        "HUY",
        LocalDateTime.of(2026, 1, 1, 10, 0),
        LocalDateTime.of(2026, 1, 1, 9, 45)
    );

    @Test
    void retryTraDungDonCuKeCaDaHetHanKhongTinhGiaHayGiuVoucherLanHai() {
        when(nguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(
            new NguoiDung(7, "customer", "hash", "KHACH_HANG", "HOAT_DONG")
        );
        when(khoDon.timYeuCauDaKhoa("KHACH:7", "retry-1")).thenReturn(
            new KhoDonHang.YeuCauDaTao(donCu, DichVuDonHang.dauVanTayYeuCau(yeuCau))
        );
        assertSame(donCu, dichVu.taoDonHang(yeuCau, "customer"));
        verifyNoInteractions(tinhGia);
        verify(khoDon, never()).themVe(anyLong(), anyLong(), anyLong(), any());
    }

    @Test
    void cungMaKhacPayloadBiTuChoiTruocTinhGia() {
        when(nguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(
            new NguoiDung(7, "customer", "hash", "KHACH_HANG", "HOAT_DONG")
        );
        when(khoDon.timYeuCauDaKhoa("KHACH:7", "retry-1")).thenReturn(
            new KhoDonHang.YeuCauDaTao(donCu, "khac")
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.taoDonHang(yeuCau, "customer"))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(tinhGia);
    }

    @Test
    void guestPhaiCoPhamViPhienKhongDuocDungRequestIdLamQuyen() {
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () -> dichVu.taoDonKhach(yeuCau))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(khoDon, tinhGia);
    }

    @Test
    void guestVaNhanVienCoPhamViRieng() {
        when(khoDon.timYeuCauDaKhoa("KHACH_VANG:abc", "retry-1")).thenReturn(
            new KhoDonHang.YeuCauDaTao(donCu, DichVuDonHang.dauVanTayYeuCau(yeuCau))
        );
        assertSame(donCu, dichVu.taoDonKhach(yeuCau, "abc"));
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(8, "staff", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDon.timYeuCauDaKhoa("QUAY:8", "retry-1")).thenReturn(
            new KhoDonHang.YeuCauDaTao(donCu, DichVuDonHang.dauVanTayYeuCau(yeuCau))
        );
        assertSame(donCu, dichVu.taoDonTaiQuay(yeuCau, "staff"));
        verifyNoInteractions(tinhGia);
    }
    @Test
    void thieuMaYeuCauBiChanTrongCaBaLuongDichVu() {
        var thieuMa=new YeuCauTaoDon("khach@example.test",null,List.of(),List.of(),List.of(),null,null);
        when(nguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(new NguoiDung(7,"customer","hash","KHACH_HANG","HOAT_DONG"));
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(new NguoiDung(8,"staff","hash","NHAN_VIEN","HOAT_DONG"));
        assertThrows(ResponseStatusException.class,()->dichVu.taoDonHang(thieuMa,"customer"));
        assertThrows(ResponseStatusException.class,()->dichVu.taoDonKhach(thieuMa,"phien"));
        assertThrows(ResponseStatusException.class,()->dichVu.taoDonTaiQuay(thieuMa,"staff"));
        verifyNoInteractions(khoDon,tinhGia);
    }
}

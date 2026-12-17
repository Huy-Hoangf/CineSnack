package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.repository.KhoBaoCaoVanHanh;
import com.cinesnack.catalog.service.DichVuBaoCaoVanHanh;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class BaoCaoVanHanhKiemThu {
    @Test void gheCoTheDatTruGheDaBanVaDangGiuNhungTyLeChiTinhDaBan() {
        var kho = mock(KhoBaoCaoVanHanh.class);
        var nguoiDung = mock(DichVuNguoiDung.class);
        var ngay = LocalDate.of(2026,12,17);
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(new NguoiDung(1,"admin","hash","QUAN_TRI","HOAT_DONG"));
        when(kho.cacSuat(ngay,ngay)).thenReturn(List.of(new KhoBaoCaoVanHanh.Suat(1,2,"Phòng",3,"Phim",10,4,3)));
        var baoCao = new DichVuBaoCaoVanHanh(kho,nguoiDung).xem(ngay,ngay,"admin");
        assertEquals(3,baoCao.lapDay().size());
        for(var dong:baoCao.lapDay()) {
            assertEquals(3L,dong.conTrong());
            assertEquals(4L,dong.daBan());
            assertEquals(3L,dong.dangGiu());
            assertEquals(0,new java.math.BigDecimal("40.00").compareTo(dong.tyLe()));
        }
    }
}

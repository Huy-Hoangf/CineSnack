package com.cinesnack.booking.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;

class TaoDonKhongTrungKiemThu {

    @Test
    void taoDonBapNuocMotLanVaKhongChiaSeDonSangPhienGuestKhac() {
        var khoDon = mock(KhoDonHang.class);
        var tinhGia = mock(DichVuTinhGiaDonHang.class);
        var dichVu = new DichVuDonHang(
            khoDon,
            mock(DichVuNguoiDung.class),
            tinhGia,
            mock(DichVuTraCuuDon.class),
            mock(DichVuGiaoBapNuoc.class)
        );
        var yeuCau = new YeuCauTaoDon(
            "guest@example.test",
            null,
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonSanPham(1L, 1)),
            List.of(),
            null,
            "yeu-cau-1"
        );
        var hienTai = LocalDateTime.of(2026, 12, 11, 10, 0);
        when(tinhGia.tinhGiaGioHang(yeuCau)).thenReturn(
            new DichVuTinhGiaDonHang.GioHangDaTinhGia(
                Map.of(),
                List.of(
                    new DichVuTinhGiaDonHang.DongBapNuoc(
                        1L,
                        null,
                        new KhoDanhMucDatVe.MonAn(1, "Nước", BigDecimal.TEN, "HOAT_DONG"),
                        1
                    )
                ),
                hienTai,
                hienTai.plusMinutes(15),
                BigDecimal.TEN
            )
        );
        when(tinhGia.tinhUuDai(eq(yeuCau), any(), eq(true), isNull())).thenReturn(
            new DichVuDonHang.BaoGia(BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN)
        );
        when(khoDon.taoDonHang(isNull(), anyString(), anyString(), any(), any(), any())).thenReturn(
            1L,
            2L
        );
        var daTao = new HashMap<String, KhoDonHang.YeuCauDaTao>();
        var dsDon = new HashMap<Long, DonHang>();
        when(khoDon.timYeuCauDaKhoa(anyString(), eq("yeu-cau-1"))).thenAnswer(lanGoi ->
            daTao.get(lanGoi.getArgument(0))
        );
        doAnswer(lanGoi -> {
            long maDon = lanGoi.getArgument(0);
            var don = new DonHang(
                maDon,
                null,
                "DH" + maDon,
                "guest@example.test",
                BigDecimal.TEN,
                "CHO_THANH_TOAN",
                hienTai.plusMinutes(15),
                hienTai
            );
            dsDon.put(maDon, don);
            daTao.put(
                lanGoi.getArgument(1),
                new KhoDonHang.YeuCauDaTao(don, lanGoi.getArgument(3))
            );
            return null;
        })
            .when(khoDon)
            .luuMaYeuCau(anyLong(), anyString(), anyString(), anyString());

        assertEquals(1, dichVu.taoDonKhach(yeuCau, "phien-a").maSo());
        assertSame(dsDon.get(1L), dichVu.taoDonKhach(yeuCau, "phien-a"));
        verify(tinhGia, times(1)).tinhGiaGioHang(yeuCau);
        verify(khoDon, times(1)).themBapNuoc(
            anyLong(),
            eq(1L),
            isNull(),
            eq("Nước"),
            eq(1),
            eq(BigDecimal.TEN)
        );
        assertEquals(2, dichVu.taoDonKhach(yeuCau, "phien-b").maSo());
        verify(tinhGia, times(2)).tinhGiaGioHang(yeuCau);
    }

    @Test
    void dauVanTayKhongPhuThuocThuTuGheVaNhanRaThayDoiSoLuong() {
        var dau = new YeuCauTaoDon(
            "a@example.test",
            1L,
            List.of(3L, 2L),
            List.of(new YeuCauTaoDon.LuaChonSanPham(1L, 1)),
            List.of(),
            "save",
            "key-a"
        );
        var daoGhe = new YeuCauTaoDon(
            "a@example.test",
            1L,
            List.of(2L, 3L),
            dau.dsBapNuoc(),
            List.of(),
            "SAVE",
            "key-b"
        );
        assertEquals(DichVuDonHang.dauVanTayYeuCau(dau), DichVuDonHang.dauVanTayYeuCau(daoGhe));
        var themNuoc = new YeuCauTaoDon(
            "a@example.test",
            1L,
            List.of(2L, 3L),
            List.of(new YeuCauTaoDon.LuaChonSanPham(1L, 2)),
            List.of(),
            "SAVE",
            "key-a"
        );
        assertNotEquals(
            DichVuDonHang.dauVanTayYeuCau(dau),
            DichVuDonHang.dauVanTayYeuCau(themNuoc)
        );
    }
}

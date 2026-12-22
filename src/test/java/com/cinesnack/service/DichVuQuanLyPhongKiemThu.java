package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.QuanLyPhong;
import com.cinesnack.catalog.repository.KhoQuanLyPhong;
import com.cinesnack.catalog.service.DichVuQuanLyPhong;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuQuanLyPhongKiemThu {

    final KhoQuanLyPhong khoDuLieu = mock(KhoQuanLyPhong.class);
    final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    final com.cinesnack.catalog.service.DichVuHuySuat huy = mock(com.cinesnack.catalog.service.DichVuHuySuat.class);

    @Test
    void loiMotSuatKhongChanSuatKhac() {
        dichVu.tamNgung(1, "Mất điện", true, "admin");
        verify(khoDuLieu).doiTrangThai(eq(1L), eq(1L), any(), eq(true), eq("Mất điện"));
        doThrow(new IllegalStateException()).when(huy).dungTrongPhong(1, 2, "Mất điện", "admin");
        var kq = dichVu.dungCacSuat(1, java.util.List.of(2L, 2L, 3L), "Mất điện", "admin");
        assertEquals(2, kq.size());
        assertFalse(kq.get(0).thanhCong());
        assertTrue(kq.get(1).thanhCong());
    }

    final DichVuQuanLyPhong dichVu = new DichVuQuanLyPhong(
        khoDuLieu,
        dichVuNguoiDung,
        huy, Clock.fixed(Instant.parse("2026-11-03T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    );

    @Test
    void choPhepMoLaiKhiConSuatChieuTuongLai() {
        when(khoDuLieu.khoaPhong(1)).thenReturn(
            new QuanLyPhong.Phong(1, "P1", "2D", "NGUNG_HOAT_DONG", 1)
        );
        when(khoDuLieu.dangSuCo(1)).thenReturn(true);
        when(khoDuLieu.coSuatChieuSapToi(eq(1L), any())).thenReturn(true);
        when(khoDuLieu.coSuatDangChieu(eq(1L), any())).thenReturn(false);
        when(khoDuLieu.suatQuaGioCoVe(eq(1L), any())).thenReturn(java.util.List.of());

        assertDoesNotThrow(() ->
            dichVu.moLai(1, true, java.util.List.of(), "admin")
        );

        verify(khoDuLieu).coSuatDangChieu(eq(1L), any());
        verify(khoDuLieu, never()).coSuatChieuSapToi(anyLong(), any());
        verify(khoDuLieu).doiTrangThai(
            eq(1L), eq(1L), any(), eq(false), anyString()
        );
        verifyNoInteractions(huy);
    }

    @Test
    void chanMoLaiKhiConSuatDangChieu() {
        when(khoDuLieu.khoaPhong(1)).thenReturn(
            new QuanLyPhong.Phong(1, "P1", "2D", "NGUNG_HOAT_DONG", 1)
        );
        when(khoDuLieu.dangSuCo(1)).thenReturn(true);
        when(khoDuLieu.coSuatDangChieu(eq(1L), any())).thenReturn(true);

        var loi = assertThrows(
            ResponseStatusException.class,
            () -> dichVu.moLai(1, true, java.util.List.of(), "admin")
        );

        assertEquals(409, loi.getStatusCode().value());

        verify(khoDuLieu, never()).doiTrangThai(
            anyLong(), anyLong(), any(), anyBoolean(), anyString()
        );
        verifyNoInteractions(huy);
    }

    @Test
    void chanMoLaiKhiChuaXacNhan() {
        when(khoDuLieu.khoaPhong(1)).thenReturn(
            new QuanLyPhong.Phong(1, "P1", "2D", "NGUNG_HOAT_DONG", 1)
        );
        when(khoDuLieu.dangSuCo(1)).thenReturn(true);

        var loi = assertThrows(
            ResponseStatusException.class,
            () -> dichVu.moLai(1, false, java.util.List.of(), "admin")
        );

        assertEquals(409, loi.getStatusCode().value());

        verify(khoDuLieu, never()).doiTrangThai(
            anyLong(), anyLong(), any(), anyBoolean(), anyString()
        );
        verifyNoInteractions(huy);
    }

    @Test
    void nhanVienKhongDuocKhoiPhucPhong() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(2, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );

        var loi = assertThrows(
            ResponseStatusException.class,
            () -> dichVu.moLai(1, true, java.util.List.of(), "staff")
        );

        assertEquals(403, loi.getStatusCode().value());

        verifyNoInteractions(khoDuLieu, huy);
    }

    @Test
    void chanMoLaiKhiChuaDoiChieuSuatQuaGio() {
        when(khoDuLieu.khoaPhong(1)).thenReturn(new QuanLyPhong.Phong(1,"P1","2D","NGUNG_HOAT_DONG",1));
        when(khoDuLieu.dangSuCo(1)).thenReturn(true);
        when(khoDuLieu.suatQuaGioCoVe(eq(1L),any())).thenReturn(java.util.List.of(7L));
        assertThrows(ResponseStatusException.class, () -> dichVu.moLai(1,true,java.util.List.of(),"admin"));
        dichVu.moLai(1,true,java.util.List.of(7L),"admin");
        verify(khoDuLieu).doiTrangThai(eq(1L),eq(1L),any(),eq(false),anyString());
    }

    @BeforeEach
    void chuanBi() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "", "QUAN_TRI", "HOAT_DONG")
        );
        when(khoDuLieu.khoaPhong(1)).thenReturn(
            new QuanLyPhong.Phong(1, "Phòng 1", "2D", "HOAT_DONG", 0)
        );
    }

    @Test
    void nhanVienKhongDuocTaoSoDoGhe() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(2, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoSoDoGhe(1, new QuanLyPhong.YeuCauSoDo(2, 3, "THUONG"), "staff")
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void taoMotMaRiengChoMoiGhe() {
        dichVu.taoSoDoGhe(1, new QuanLyPhong.YeuCauSoDo(2, 3, "THUONG"), "admin");
        for (String ma : new String[] { "A1", "A2", "A3", "B1", "B2", "B3" })
            verify(khoDuLieu).themGhe(1, ma, "THUONG");
    }

    @Test
    void taoSoDoHonHopVaChuaLoiDi() {
        var soDo = new QuanLyPhong.YeuCauSoDo(1, 5, null,
            java.util.List.of(java.util.List.of("THUONG", "VIP", "COUPLE", "COUPLE", "LOI_DI")));
        dichVu.taoSoDoGhe(1, soDo, "admin");
        verify(khoDuLieu).themGhe(1, "A1", "THUONG");
        verify(khoDuLieu).themGhe(1, "A2", "VIP");
        verify(khoDuLieu).themGhe(1, "A3", "COUPLE");
        verify(khoDuLieu).themGhe(1, "A4", "COUPLE");
        verify(khoDuLieu, org.mockito.Mockito.times(4)).themGhe(
            org.mockito.Mockito.eq(1L), org.mockito.Mockito.anyString(), org.mockito.Mockito.anyString());
    }

    @Test
    void taoHangCoupleCoLoiDiHaiBen() {
        var soDo = new QuanLyPhong.YeuCauSoDo(2, 6, null, java.util.List.of(
            java.util.List.of("LOI_DI", "THUONG", "THUONG", "THUONG", "THUONG", "LOI_DI"),
            java.util.List.of("LOI_DI", "COUPLE", "COUPLE", "COUPLE", "COUPLE", "LOI_DI")));
        dichVu.taoSoDoGhe(1, soDo, "admin");
        for (String ma : java.util.List.of("B2", "B3", "B4", "B5"))
            verify(khoDuLieu).themGhe(1, ma, "COUPLE");
        verify(khoDuLieu, never()).themGhe(1, "B1", "LOI_DI");
        verify(khoDuLieu, never()).themGhe(1, "B6", "LOI_DI");
    }

    @Test
    void khongGhepCoupleQuaLoiDi() {
        var soDo = new QuanLyPhong.YeuCauSoDo(1, 5, null, java.util.List.of(
            java.util.List.of("LOI_DI", "COUPLE", "LOI_DI", "COUPLE", "LOI_DI")));
        assertThrows(ResponseStatusException.class, () -> dichVu.taoSoDoGhe(1, soDo, "admin"));
        verify(khoDuLieu, never()).themGhe(anyLong(), anyString(), anyString());
    }

    @Test
    void suaCoupleLechCotPhaiDoiDungHaiGhe() {
        var gheTrai = new QuanLyPhong.Ghe(2, "B2", "COUPLE", "HOAT_DONG");
        var ghePhai = new QuanLyPhong.Ghe(3, "B3", "COUPLE", "HOAT_DONG");
        when(khoDuLieu.timGhe(1, 2)).thenReturn(gheTrai);
        when(khoDuLieu.dsGhe(1)).thenReturn(java.util.List.of(gheTrai, ghePhai));
        dichVu.luuGhe(1, 2, new QuanLyPhong.YeuCauGhe("B2", "THUONG", "HOAT_DONG"), "admin");
        verify(khoDuLieu).capNhatGhe(1, 3, new QuanLyPhong.YeuCauGhe("B3", "THUONG", "HOAT_DONG"));
    }

    @Test
    void tuChoiSoDoSaiTruocKhiGhi() {
        for (var hang : java.util.List.of(java.util.List.of("VIP", "COUPLE"),
            java.util.List.of("LOI_DI", "LOI_DI"), java.util.List.of("VIP"), java.util.List.of("VIP", "SAI"))) {
            assertThrows(ResponseStatusException.class, () -> dichVu.taoSoDoGhe(1,
                new QuanLyPhong.YeuCauSoDo(1, 2, null, java.util.List.of(hang)), "admin"));
        }
        verify(khoDuLieu, org.mockito.Mockito.never()).themGhe(
            org.mockito.Mockito.eq(1L), org.mockito.Mockito.anyString(), org.mockito.Mockito.anyString());
    }

    @Test
    void coupleRequiresAdjacentPairsAndUpdatesBothSeats() {
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoSoDoGhe(1, new QuanLyPhong.YeuCauSoDo(1, 3, "COUPLE"), "admin")
            )
                .getStatusCode()
                .value()
        );
        when(khoDuLieu.timGhe(1, 2)).thenReturn(
            new QuanLyPhong.Ghe(2, "A1", "THUONG", "HOAT_DONG")
        );
        when(khoDuLieu.dsGhe(1)).thenReturn(
            java.util.List.of(new QuanLyPhong.Ghe(3, "A2", "THUONG", "HOAT_DONG"))
        );
        dichVu.luuGhe(1, 2, new QuanLyPhong.YeuCauGhe("A1", "COUPLE", "HOAT_DONG"), "admin");
        verify(khoDuLieu).capNhatGhe(1, 2, new QuanLyPhong.YeuCauGhe("A1", "COUPLE", "HOAT_DONG"));
        verify(khoDuLieu).capNhatGhe(1, 3, new QuanLyPhong.YeuCauGhe("A2", "COUPLE", "HOAT_DONG"));
    }

    @Test
    void cannotOverwriteAnExistingLayout() {
        when(khoDuLieu.demGhe(1)).thenReturn(6);
        assertThrows(ResponseStatusException.class, () ->
            dichVu.taoSoDoGhe(1, new QuanLyPhong.YeuCauSoDo(2, 3, "THUONG"), "admin")
        );
        verify(khoDuLieu, never()).themGhe(anyLong(), anyString(), anyString());
    }

    @Test
    void cannotDisableRoomWithUpcomingShows() {
        when(khoDuLieu.coSuatChieuSapToi(eq(1L), any())).thenReturn(true);
        assertThrows(ResponseStatusException.class, () ->
            dichVu.luuPhong(
                1L,
                new QuanLyPhong.YeuCauPhong("Phòng 1", "2D", "NGUNG_HOAT_DONG"),
                "admin"
            )
        );
        verify(khoDuLieu, never()).capNhatPhong(anyLong(), any());
    }

    @Test
    void cannotDeleteRoomWithUpcomingShows() {
        when(khoDuLieu.coSuatChieuSapToi(eq(1L), any())).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.xoaPhong(1, "admin"))
                .getStatusCode()
                .value()
        );
        verify(khoDuLieu, never()).luuTruPhong(anyLong());
        verify(khoDuLieu, never()).xoaPhong(anyLong());
    }

    @Test
    void luuTruPhongCoSuatCuDeGiuLichSuVe() {
        when(khoDuLieu.phongCoSuatChieu(1)).thenReturn(true);
        dichVu.xoaPhong(1, "admin");
        verify(khoDuLieu).luuTruPhong(1);
        verify(khoDuLieu, never()).xoaPhong(anyLong());
    }

    @Test
    void xoaPhongVaGheKhiKhongCoSuat() {
        dichVu.xoaPhong(1, "admin");
        verify(khoDuLieu).xoaGhe(1);
        verify(khoDuLieu).xoaPhong(1);
    }

    @Test
    void khoiPhucPhongLuuTruOVangTrangThaiNgung() {
        when(khoDuLieu.khoiPhucPhong(1)).thenReturn(1);
        dichVu.khoiPhucPhong(1, "admin");
        verify(khoDuLieu).khoiPhucPhong(1);
        assertEquals(
            404,
            assertThrows(ResponseStatusException.class, () -> dichVu.khoiPhucPhong(2, "admin"))
                .getStatusCode()
                .value()
        );
    }

    @Test
    void khongDoiMaGheDaCoLichSuVe() {
        when(khoDuLieu.timGhe(1, 2)).thenReturn(
            new QuanLyPhong.Ghe(2, "A1", "THUONG", "HOAT_DONG")
        );
        when(khoDuLieu.gheCoVe(2)).thenReturn(true);
        assertThrows(ResponseStatusException.class, () ->
            dichVu.luuGhe(1, 2, new QuanLyPhong.YeuCauGhe("B1", "VIP", "HOAT_DONG"), "admin")
        );
        verify(khoDuLieu, never()).capNhatGhe(anyLong(), anyLong(), any());
    }
}

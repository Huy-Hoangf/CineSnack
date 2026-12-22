package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoSoatVe;
import com.cinesnack.booking.service.DichVuSoatVe;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuSoatVeKiemThu {

    @Test
    void nhanVienKhongDuocTuDuyetYeuCauInLai() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG"));
        assertEquals(403, assertThrows(ResponseStatusException.class, () ->
            dichVu.quyetDinhInLai(1, true, "Da kiem tra", "staff")).getStatusCode().value());
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void inLaiGiuNguyenMaVeVaTruyenLyDoCungMaYeuCau() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(
            khoDuLieu.ghiNhanYeuCauIn(
                eq("VE1"),
                eq(7L),
                any(),
                eq("Het giay"),
                eq("123e4567-e89b-12d3-a456-426614174000")
            )
        ).thenReturn(true);
        var ketQua = dichVu.phatHanhVe(
            " VE1 ",
            "staff",
            " Het giay ",
            "123e4567-e89b-12d3-a456-426614174000"
        );
        assertEquals(7, ketQua.maNhanVien());
        verify(khoDuLieu).timThongTinVe("VE1");
        verify(khoDuLieu, never()).danhDauDaIn(anyString(), anyLong(), any());
    }

    @Test
    void tuChoiMaYeuCauInKhongHopLeTruocKhiGhiDuLieu() {
        assertThrows(ResponseStatusException.class, () ->
            dichVu.phatHanhVe("VE1", "staff", "Het giay", "bad")
        );
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void inLoatNhanQuyenTungVeVaTuChoiTrung() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDuLieu.danhDauDaIn(anyString(), eq(7L), any())).thenReturn(1);
        assertEquals(2, dichVu.phatHanhLoat(java.util.List.of("VE1", "VE2"), "staff").size());
        verify(khoDuLieu).danhDauDaIn(eq("VE1"), eq(7L), any());
        verify(khoDuLieu).danhDauDaIn(eq("VE2"), eq(7L), any());
        assertThrows(ResponseStatusException.class, () ->
            dichVu.phatHanhLoat(java.util.List.of("VE1", "ve1"), "staff")
        );
    }

    final KhoSoatVe khoDuLieu = mock(KhoSoatVe.class);
    final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    final com.cinesnack.catalog.service.DichVuChinhSachRap chinhSach = mock(
        com.cinesnack.catalog.service.DichVuChinhSachRap.class
    );
    final DichVuSoatVe dichVu = new DichVuSoatVe(
        khoDuLieu,
        dichVuNguoiDung,
        Clock.fixed(Instant.parse("2026-11-03T12:00:00Z"), ZoneOffset.UTC),
        chinhSach
    );

    @org.junit.jupiter.api.BeforeEach
    void chuanBiChinhSach() {
        when(chinhSach.chinhSachHienTai()).thenReturn(
            new com.cinesnack.catalog.dto.ChinhSachRap.CauHinh(null)
        );
    }

    @Test
    void kiemTraLaiQuyenHienTaiTruocKhiXuLyVe() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "KHACH_HANG", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () -> dichVu.kiemVe("VE1", "staff"))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void ghiNhanGioVietNamDuDongHoDungUtc() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDuLieu.kiemVe(eq("VE1"), eq(7L), any(), isNull())).thenReturn(1);
        var ketQua = dichVu.kiemVe(" VE1 ", "staff");
        assertEquals(OffsetDateTime.parse("2026-11-03T19:00:00+07:00"), ketQua.soatLuc());
        assertEquals(7, ketQua.maNhanVien());
    }

    @Test
    void truyenGioiHanMuonDaCauHinhChoCapNhatNguyenTu() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(chinhSach.chinhSachHienTai()).thenReturn(
            new com.cinesnack.catalog.dto.ChinhSachRap.CauHinh(15)
        );
        when(khoDuLieu.kiemVe(eq("VE1"), eq(7L), any(), eq(15))).thenReturn(1);
        dichVu.kiemVe("VE1", "staff");
        verify(khoDuLieu).kiemVe("VE1", 7, LocalDateTime.parse("2026-11-03T19:00:00"), 15);
    }

    @Test
    void veBiTuChoiKhongTraChiTiet() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.kiemVe("VE1", "staff"))
                .getStatusCode()
                .value()
        );
        verify(khoDuLieu, never()).timThongTinVe(anyString());
    }

    @Test
    void chiNhanVienDuocNhanQuyenIn() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(9, "admin", "", "QUAN_TRI", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () -> dichVu.phatHanhVe("VE1", "admin"))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void nhanQuyenInTruocKhiTraChiTietVe() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDuLieu.danhDauDaIn(eq("VE1"), eq(7L), any())).thenReturn(1);
        var ketQua = dichVu.phatHanhVe(" VE1 ", "staff");
        assertEquals(OffsetDateTime.parse("2026-11-03T19:00:00+07:00"), ketQua.inLuc());
        verify(khoDuLieu).timThongTinVe("VE1");
    }
}

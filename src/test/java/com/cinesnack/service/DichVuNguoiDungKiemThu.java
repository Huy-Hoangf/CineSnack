package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuNguoiDungKiemThu {

    private final KhoNguoiDung khoDuLieu = mock(KhoNguoiDung.class);
    private final DichVuNguoiDung dichVuNguoiDung = new DichVuNguoiDung(khoDuLieu);
    private final DonHang donHang = new DonHang(
        1,
        1L,
        "DH01",
        "customer@example.com",
        BigDecimal.TEN,
        "CHO_THANH_TOAN",
        LocalDateTime.now(),
        LocalDateTime.now()
    );

    @Test
    void traCuuTaiQuayChiChapNhanKhachHangHoatDong() {
        String email = "member@example.test";
        when(khoDuLieu.timTheoThuDienTu(email)).thenReturn(
            new NguoiDung(1L, email, "", "KHACH_HANG", "HOAT_DONG"),
            new NguoiDung(1L, email, "", "KHACH_HANG", "KHOA"),
            new NguoiDung(1L, email, "", "NHAN_VIEN", "HOAT_DONG"),
            new NguoiDung(1L, email, "", "QUAN_TRI", "HOAT_DONG"),
            null);
        assertEquals(1L, dichVuNguoiDung.timThanhVienTaiQuay(email).maSo());
        for (int i = 0; i < 4; i++)
            assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> dichVuNguoiDung.timThanhVienTaiQuay(email)).getStatusCode().value());
    }

    @Test
    void khachChiXemDonCuaMinh() {
        assertDoesNotThrow(() ->
            dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung(1, "KHACH_HANG"), donHang)
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung(2, "KHACH_HANG"), donHang)
            )
                .getStatusCode()
                .value()
        );
    }

    @Test
    void nhanVienDuocXemDonVaBaoDonKhongTonTai() {
        assertDoesNotThrow(() ->
            dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung(2, "NHAN_VIEN"), donHang)
        );
        assertEquals(
            404,
            assertThrows(ResponseStatusException.class, () ->
                dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung(1, "KHACH_HANG"), null)
            )
                .getStatusCode()
                .value()
        );
    }

    @Test
    void tuChoiTaiKhoanBiKhoa() {
        when(khoDuLieu.timTheoThuDienTu("user@example.com")).thenReturn(
            new NguoiDung(1, "user@example.com", "hash", "KHACH_HANG", "KHOA")
        );
        assertEquals(
            401,
            assertThrows(ResponseStatusException.class, () ->
                dichVuNguoiDung.layTaiKhoanHoatDong("user@example.com")
            )
                .getStatusCode()
                .value()
        );
    }

    private NguoiDung nguoiDung(long maSo, String vaiTro) {
        return new NguoiDung(maSo, "user@example.com", "hash", vaiTro, "HOAT_DONG");
    }
}

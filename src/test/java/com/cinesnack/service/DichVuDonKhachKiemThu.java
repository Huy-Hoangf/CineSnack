package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import com.cinesnack.invoice.service.DichVuHoaDon;
import com.cinesnack.payment.entity.ThanhToan;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.service.DichVuThanhToan;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuDonKhachKiemThu {

    @Test
    void nhanVienDocVaThuTienDonKhachNhungNguoiDungCungThuDienTuKhongDocDuoc() {
        var khoDonHang = mock(KhoDonHang.class);
        var userRepository = mock(KhoNguoiDung.class);
        var dichVuNguoiDung = new DichVuNguoiDung(userRepository);
        var khoThanhToan = mock(KhoThanhToan.class);
        var cacHoaDon = mock(DichVuHoaDon.class);
        var dongHo = Clock.fixed(
            Instant.parse("2026-10-15T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh")
        );
        var hienTai = LocalDateTime.now(dongHo);
        var guestOrder = new DonHang(
            7,
            null,
            "DHGUEST",
            "guest@example.com",
            new BigDecimal("75000"),
            "CHO_THANH_TOAN",
            hienTai.plusMinutes(15),
            hienTai
        );
        when(khoDonHang.timTheoMa("DHGUEST")).thenReturn(guestOrder);
        when(khoDonHang.timVaKhoa("DHGUEST")).thenReturn(guestOrder);
        when(userRepository.timTheoThuDienTu("staff@example.com")).thenReturn(
            new NguoiDung(2, "staff@example.com", "unused", "NHAN_VIEN", "HOAT_DONG")
        );
        when(userRepository.timTheoThuDienTu("guest@example.com")).thenReturn(
            new NguoiDung(3, "guest@example.com", "unused", "KHACH_HANG", "HOAT_DONG")
        );
        var dichVu = new DichVuDonHang(
            khoDonHang,
            mock(KhoDanhMucDatVe.class),
            dichVuNguoiDung,
            dongHo,
            mock(com.cinesnack.discount.KhoUuDai.class)
        );

        assertEquals(guestOrder, dichVu.layChiTiet("DHGUEST", "staff@example.com").donHang());
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.layChiTiet("DHGUEST", "guest@example.com")
            )
                .getStatusCode()
                .value()
        );

        when(khoDonHang.laDonTaiQuay(7L)).thenReturn(true);
        when(khoDonHang.coTheThanhToan(7, hienTai)).thenReturn(true);
        when(khoDonHang.tinhTongChiTiet(7)).thenReturn(new BigDecimal("75000"));
        when(khoDonHang.doiTrangThai(7, "CHO_THANH_TOAN", "DA_THANH_TOAN")).thenReturn(1);
        var thanhToan = new ThanhToan(
            8,
            7,
            "TM01",
            "TIEN_MAT",
            new BigDecimal("75000"),
            "THANH_CONG",
            hienTai
        );
        when(
            khoThanhToan.taoThanhToanTienMat(eq(7L), any(), eq(hienTai), anyLong(), any(), any())
        ).thenReturn(thanhToan);
        var receipt = new DichVuThanhToan(
            khoDonHang,
            khoThanhToan,
            cacHoaDon,
            dichVuNguoiDung,
            dongHo,
            event -> {}
        ).thanhToanTaiQuay("DHGUEST", new BigDecimal("100000"), "staff@example.com");
        assertEquals(thanhToan, receipt.giaoDich());
        assertEquals(0, new BigDecimal("25000").compareTo(receipt.tienThua()));
        verify(cacHoaDon).phatHanh(guestOrder, hienTai);
    }
}

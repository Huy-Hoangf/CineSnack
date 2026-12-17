package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.entity.Payment;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.service.PaymentConfirmed;
import com.cinesnack.payment.service.PaymentService;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

class PaymentServiceTest {

    private final OrderRepository khoDonHang = mock(OrderRepository.class);
    private final PaymentRepository khoThanhToan = mock(
        PaymentRepository.class
    );
    private final InvoiceService dichVuHoaDon = mock(InvoiceService.class);
    private final UserService dichVuNguoiDung = mock(UserService.class);
    private final ApplicationEventPublisher events = mock(
        ApplicationEventPublisher.class
    );
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-13T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final LocalDateTime hienTai = LocalDateTime.now(dongHo);
    private PaymentService dichVu;

    @BeforeEach
    void chuanBi() {
        dichVu = new PaymentService(
            khoDonHang,
            khoThanhToan,
            dichVuHoaDon,
            dichVuNguoiDung,
            dongHo,
            events
        );
        when(
            dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")
        ).thenReturn(
            new User(2L, "staff@example.com", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("CHO_THANH_TOAN", hienTai.plusMinutes(10))
        );
        when(khoDonHang.laDonTaiQuay(1L)).thenReturn(true);
        when(khoDonHang.coTheThanhToan(1L, hienTai)).thenReturn(true);
        when(khoDonHang.tinhTongChiTiet(1L)).thenReturn(
            new BigDecimal("229000.00")
        );
        when(
            khoDonHang.doiTrangThai(1L, "CHO_THANH_TOAN", "DA_THANH_TOAN")
        ).thenReturn(1);
        when(
            khoThanhToan.taoThanhToanTienMat(eq(1L), any(), eq(hienTai), eq(2L), any(), any())
        ).thenReturn(giaoDich());
    }

    @Test
    void khongThuTienMatChoDonOnline() {
        when(khoDonHang.laDonTaiQuay(1L)).thenReturn(false);
        var loi = assertThrows(ResponseStatusException.class,
            () -> dichVu.thanhToanTaiQuay("DH01", new BigDecimal("250000"), "staff@example.com"));
        assertEquals(409, loi.getStatusCode().value());
        verifyNoInteractions(dichVuHoaDon, events);
        verify(khoThanhToan, never()).taoThanhToanTienMat(anyLong(), any(), any(), anyLong(), any(), any());
    }

    @Test
    void thuTienMatLuuNhanVienVaTienDuaTienThua() {
        dichVu.thanhToanTaiQuay("DH01", new BigDecimal("250000"), "staff@example.com");
        verify(khoThanhToan).taoThanhToanTienMat(
            1L, new BigDecimal("229000.00"), hienTai, 2L,
            new BigDecimal("250000"), new BigDecimal("21000.00"));
    }

    @Test
    void thuLaiTienMatTraBienLaiDaLuuKhongTinhTheoPayloadMoi() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("DA_THANH_TOAN", hienTai.minusMinutes(1)));
        var daCo = new Payment(1L, 1L, "TM01", "TIEN_MAT", new BigDecimal("229000.00"),
            "THANH_CONG", hienTai, 2L, new BigDecimal("250000"), new BigDecimal("21000"));
        when(khoThanhToan.timThanhToanThanhCong(1L)).thenReturn(daCo);
        var ketQua = dichVu.thanhToanTaiQuay("DH01", new BigDecimal("300000"), "staff@example.com");
        assertEquals(daCo, ketQua.giaoDich());
        assertEquals(new BigDecimal("21000"), ketQua.tienThua());
        verifyNoInteractions(dichVuHoaDon, events);
    }

    @Test
    void sePayXacNhanVaPhatHanhHoaDon() {
        var soTien = new BigDecimal("229000");
        assertTrue(dichVu.xacNhanSePay("DH01", 123L, soTien));
        verify(khoThanhToan).taoThanhToanSePay(1L, soTien, 123L, hienTai);
        verify(khoDonHang).xacNhanChiTietDaThanhToan(1L);
        verify(dichVuHoaDon).phatHanh(any(Order.class), eq(hienTai));
        verify(events).publishEvent(any(PaymentConfirmed.class));
    }

    @Test
    void sePayGhiDoiSoatSaiSoTienVaDonHetHan() {
        assertFalse(dichVu.xacNhanSePay("DH01", 123L, new BigDecimal("230000")));
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("CHO_THANH_TOAN", hienTai)
        );
        assertFalse(dichVu.xacNhanSePay("DH01", 124L, new BigDecimal("229000")));
        verify(khoThanhToan).luuDoiSoatSePay(123L, "DH01", new BigDecimal("230000"),
            new BigDecimal("229000.00"), "SAI_SO_TIEN", hienTai);
        verify(khoThanhToan).luuDoiSoatSePay(124L, "DH01", new BigDecimal("229000"),
            new BigDecimal("229000.00"), "HET_HAN", hienTai);
        verify(khoThanhToan, never()).taoThanhToanSePay(anyLong(), any(), anyLong(), any());
        verifyNoInteractions(dichVuHoaDon, events);
    }

    @Test
    void sePayGuiLaiKhongPhatHanhThemHoaDon() {
        var soTien = new BigDecimal("229000");
        when(khoThanhToan.daNhanSePay(123L)).thenReturn(true);
        assertTrue(dichVu.xacNhanSePay("DH01", 123L, soTien));
        verify(khoThanhToan, never()).taoThanhToanSePay(anyLong(), any(), anyLong(), any());
        verifyNoInteractions(dichVuHoaDon, events);
    }

    @Test
    void thuDungTongTienVaTraTienThua() {
        var ketQua = dichVu.thanhToanTaiQuay(
            "DH01",
            new BigDecimal("250000"),
            "staff@example.com"
        );
        assertEquals(0, ketQua.tienThua().compareTo(new BigDecimal("21000")));
        verify(khoThanhToan).taoThanhToanTienMat(
            1L,
            new BigDecimal("229000.00"),
            hienTai, 2L, new BigDecimal("250000"), new BigDecimal("21000.00")
        );
        verify(khoDonHang).xacNhanChiTietDaThanhToan(1L);
        verify(dichVuHoaDon).phatHanh(
            donHang("CHO_THANH_TOAN", hienTai.plusMinutes(10)),
            hienTai
        );
        verify(events).publishEvent(
            new PaymentConfirmed(
                "DH01",
                "customer@example.com",
                new BigDecimal("229000.00")
            )
        );
    }

    @Test
    void thanhToanDonKhongEmailKhongGuiThongBao() {
        Order taiQuay = new Order(
            1L,
            null,
            "DH01",
            null,
            new BigDecimal("229000.00"),
            "CHO_THANH_TOAN",
            hienTai.plusMinutes(10),
            hienTai.minusMinutes(5)
        );
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(taiQuay);
        dichVu.thanhToanTaiQuay(
            "DH01",
            new BigDecimal("229000"),
            "staff@example.com"
        );
        verify(dichVuHoaDon).phatHanh(taiQuay, hienTai);
        verifyNoInteractions(events);
    }

    @Test
    void thuKhachDaThanhToanCoTokenChiDoc() {
        var tokens = mock(GuestOrderTokenService.class);
        Order guest = new Order(
            1L,
            null,
            "DH01",
            "guest@example.com",
            new BigDecimal("229000.00"),
            "CHO_THANH_TOAN",
            hienTai.plusMinutes(10),
            hienTai
        );
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(guest);
        when(tokens.tao(guest)).thenReturn("signed-token");
        var dichVu = new PaymentService(
            khoDonHang,
            khoThanhToan,
            dichVuHoaDon,
            dichVuNguoiDung,
            dongHo,
            events,
            tokens
        );
        dichVu.thanhToanTaiQuay(
            "DH01",
            new BigDecimal("229000"),
            "staff@example.com"
        );
        verify(events).publishEvent(
            new PaymentConfirmed(
                "DH01",
                "guest@example.com",
                new BigDecimal("229000.00"),
                "signed-token"
            )
        );
    }

    @Test
    void nhanVienXacNhanChuyenKhoanDungTongTienTheoChinhSachAdmin() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> dichVu.xacNhanChuyenKhoan("DH01", "BANK123", new BigDecimal("229000"), "staff@example.com"))
            .getStatusCode().value());
        verifyNoInteractions(dichVuHoaDon, events);
        verify(khoThanhToan, never()).taoThanhToanChuyenKhoan(anyLong(), any(), anyString(), any());
    }

    @Test
    void tuChoiChuyenKhoanKhacTongTienTheoChinhSachAdmin() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> dichVu.xacNhanChuyenKhoan("DH01", "BANK123", new BigDecimal("229000"), "staff@example.com"))
            .getStatusCode().value());
        verifyNoInteractions(dichVuHoaDon, events);
        verify(khoThanhToan, never()).taoThanhToanChuyenKhoan(anyLong(), any(), anyString(), any());
    }

    @Test
    void khachKhongTheXacNhanChuyenKhoan() {
        when(
            dichVuNguoiDung.layTaiKhoanHoatDong("customer@example.com")
        ).thenReturn(
            new User(
                3L,
                "customer@example.com",
                "hash",
                "KHACH_HANG",
                "HOAT_DONG"
            )
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.xacNhanChuyenKhoan(
                    "DH01",
                    "BANK124",
                    new BigDecimal("229000"),
                    "customer@example.com"
                )
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, never()).timVaKhoa(anyString());
    }

    @Test
    void tuChoiXacNhanTienMatLapDeKhongTinhLaiTienThua() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("DA_THANH_TOAN", hienTai.minusMinutes(1))
        );
        kiemTraMaTrangThai(409, new BigDecimal("300000"));
        verify(khoThanhToan).timThanhToanThanhCong(1L);
        verifyNoInteractions(dichVuHoaDon);
    }

    @Test
    void chuyenKhoanLapChiTraGiaoDichDungPhuongThucMaVaSoTienTheoChinhSachAdmin() {
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> dichVu.xacNhanChuyenKhoan("DH01", "BANK123", new BigDecimal("229000"), "staff@example.com"))
            .getStatusCode().value());
        verifyNoInteractions(dichVuHoaDon, events);
        verify(khoThanhToan, never()).taoThanhToanChuyenKhoan(anyLong(), any(), anyString(), any());
    }

    @Test
    void khongTraBienLaiTienMatChoDonDaChuyenKhoan() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("DA_THANH_TOAN", hienTai.minusMinutes(1))
        );
        when(khoThanhToan.timThanhToanThanhCong(1L)).thenReturn(
            new Payment(
                2L,
                1L,
                "BANK123",
                "CHUYEN_KHOAN",
                new BigDecimal("229000"),
                "THANH_CONG",
                hienTai
            )
        );
        kiemTraMaTrangThai(409, new BigDecimal("250000"));
    }

    @Test
    void tuChoiDungThoiDiemHetHan() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("CHO_THANH_TOAN", hienTai)
        );
        kiemTraMaTrangThai(409, new BigDecimal("250000"));
        verifyNoInteractions(khoThanhToan, dichVuHoaDon);
    }

    @Test
    void tuChoiDonDaHuy() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            donHang("HUY", hienTai.plusMinutes(1))
        );
        kiemTraMaTrangThai(409, new BigDecimal("250000"));
    }

    @Test
    void tuChoiTienKhongDu() {
        kiemTraMaTrangThai(400, new BigDecimal("228999"));
        verifyNoInteractions(khoThanhToan, dichVuHoaDon);
    }

    @Test
    void tuChoiTienLeVaThieuTien() {
        kiemTraMaTrangThai(400, new BigDecimal("250000.50"));
        kiemTraMaTrangThai(400, null);
    }

    @Test
    void khachKhongDuocXacNhanTienMat() {
        when(
            dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")
        ).thenReturn(
            new User(2L, "staff@example.com", "hash", "KHACH_HANG", "HOAT_DONG")
        );
        kiemTraMaTrangThai(403, new BigDecimal("250000"));
        verifyNoInteractions(khoDonHang, khoThanhToan, dichVuHoaDon);
    }

    @Test
    void tuChoiTongTienSaiHoacSuatKhongHopLe() {
        when(khoDonHang.tinhTongChiTiet(1L)).thenReturn(BigDecimal.ONE);
        kiemTraMaTrangThai(409, new BigDecimal("250000"));
        when(khoDonHang.tinhTongChiTiet(1L)).thenReturn(
            new BigDecimal("229000.00")
        );
        when(khoDonHang.coTheThanhToan(1L, hienTai)).thenReturn(false);
        kiemTraMaTrangThai(409, new BigDecimal("250000"));
    }

    @Test
    void loiHoaDonDuocTruyenDeHoanTac() {
        doThrow(new IllegalStateException("invoice failed"))
            .when(dichVuHoaDon)
            .phatHanh(any(), any());
        assertThrows(IllegalStateException.class, () ->
            dichVu.thanhToanTaiQuay(
                "DH01",
                new BigDecimal("250000"),
                "staff@example.com"
            )
        );
        verifyNoInteractions(events);
    }

    private void kiemTraMaTrangThai(int trangThai, BigDecimal soTien) {
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.thanhToanTaiQuay("DH01", soTien, "staff@example.com")
        );
        assertEquals(trangThai, loi.getStatusCode().value());
    }

    private Order donHang(String trangThai, LocalDateTime hetHan) {
        return new Order(
            1L,
            1L,
            "DH01",
            "customer@example.com",
            new BigDecimal("229000.00"),
            trangThai,
            hetHan,
            hienTai.minusMinutes(5)
        );
    }

    private Payment giaoDich() {
        return new Payment(
            1L,
            1L,
            "TM01",
            "TIEN_MAT",
            new BigDecimal("229000.00"),
            "THANH_CONG",
            hienTai
        );
    }
}

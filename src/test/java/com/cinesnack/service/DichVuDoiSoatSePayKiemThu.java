package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.payment.repository.KhoDoiSoatSePay;
import com.cinesnack.payment.service.DichVuDoiSoatSePay;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuDoiSoatSePayKiemThu {

    final DichVuNguoiDung nguoiDung = mock(DichVuNguoiDung.class);
    final KhoDoiSoatSePay kho = mock(KhoDoiSoatSePay.class);
    final DichVuDoiSoatSePay dichVu = new DichVuDoiSoatSePay(
        kho,
        nguoiDung,
        Clock.systemUTC(),
        mock(com.cinesnack.payment.repository.KhoChungTuGiaoDich.class),
        mock(com.cinesnack.payment.repository.KhoHoanTien.class)
    );

    @Test
    void nhanVienKhongDuocXuLyTien() {
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(2, "staff", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.xuLy(
                    1,
                    new DichVuDoiSoatSePay.KetQua("DA_XU_LY", "Da doi chieu", null, null, true),
                    "staff"
                )
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(kho);
    }

    @Test
    void hoanTienPhaiCoThamChieuVaXacNhan() {
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        assertThrows(ResponseStatusException.class, () ->
            dichVu.xuLy(
                1,
                new DichVuDoiSoatSePay.KetQua(
                    "DA_HOAN_TIEN",
                    "Hoan chuyen nham",
                    "",
                    BigDecimal.TEN,
                    true
                ),
                "admin"
            )
        );
        assertThrows(ResponseStatusException.class, () ->
            dichVu.xuLy(
                1,
                new DichVuDoiSoatSePay.KetQua(
                    "DA_HOAN_TIEN",
                    "Hoan chuyen nham",
                    "REF1",
                    BigDecimal.TEN,
                    false
                ),
                "admin"
            )
        );
        verifyNoInteractions(kho);
    }
}

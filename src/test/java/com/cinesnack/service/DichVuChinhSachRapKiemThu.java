package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.ChinhSachRap;
import com.cinesnack.catalog.repository.KhoChinhSachRap;
import com.cinesnack.catalog.service.DichVuChinhSachRap;
import jakarta.validation.Validation;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuChinhSachRapKiemThu {

    final KhoChinhSachRap khoDuLieu = mock(KhoChinhSachRap.class);
    final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    final DichVuChinhSachRap dichVu = new DichVuChinhSachRap(khoDuLieu, dichVuNguoiDung);
    final ChinhSachRap.BangGiaPhong prices = new ChinhSachRap.BangGiaPhong(
        new BigDecimal("70000"),
        new BigDecimal("90000"),
        new BigDecimal("100000"),
        new BigDecimal("130000"), new BigDecimal("150000"), new BigDecimal("220000")
    );

    @Test
    void chonThuSauVaThuBayVietNamQuaRanhNgayUtc() {
        when(khoDuLieu.bangGia(2)).thenReturn(prices);
        assertEquals(150000, dichVu.giaChoSuatChieu(2, OffsetDateTime.parse("2026-11-12T18:00:00Z")).giaCouple().intValueExact());
        assertEquals(220000, dichVu.giaChoSuatChieu(2, OffsetDateTime.parse("2026-11-13T18:00:00Z")).giaCouple().intValueExact());
        assertEquals(
            new BigDecimal("70000"),
            dichVu.giaChoSuatChieu(2, OffsetDateTime.parse("2026-11-12T18:00:00Z")).giaThuong()
        );
        assertEquals(
            new BigDecimal("100000"),
            dichVu.giaChoSuatChieu(2, OffsetDateTime.parse("2026-11-13T18:00:00Z")).giaThuong()
        );
        assertEquals(
            new BigDecimal("130000"),
            dichVu.giaChoSuatChieu(2, OffsetDateTime.parse("2026-11-13T18:00:00Z")).giaVip()
        );
    }

    @Test
    void thieuChinhSachBaoXungDotThayViGiaKhong() {
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.giaChoSuatChieu(2, OffsetDateTime.now())
            )
                .getStatusCode()
                .value()
        );
    }

    @Test
    void nhanVienHienTaiKhongDocHayGhiChinhSachQuanTri() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("oldAdmin")).thenReturn(
            new NguoiDung(1, "oldAdmin", "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuBangGia(2, prices, "oldAdmin")
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () -> dichVu.chinhSach("oldAdmin"))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(khoDuLieu);
    }

    @Test
    void tuChoiGiaVaGioiHanMuonKhongHopLe() {
        try (var boTao = Validation.buildDefaultValidatorFactory()) {
            var v = boTao.getValidator();
            for (String soTien : new String[] { "0", "1.5", "-1", "10000000000" })
                assertFalse(
                    v
                        .validate(
                            new ChinhSachRap.BangGiaPhong(
                                new BigDecimal(soTien),
                                new BigDecimal("9999999999"),
                                BigDecimal.ONE,
                                BigDecimal.ONE
                            )
                        )
                        .isEmpty()
                );
            assertFalse(
                v
                    .validate(
                        new ChinhSachRap.BangGiaPhong(
                            BigDecimal.TEN,
                            BigDecimal.ONE,
                            BigDecimal.ONE,
                            BigDecimal.ONE
                        )
                    )
                    .isEmpty()
            );
            assertFalse(v.validate(new ChinhSachRap.CauHinh(-1)).isEmpty());
            assertFalse(v.validate(new ChinhSachRap.CauHinh(601)).isEmpty());
            assertTrue(v.validate(new ChinhSachRap.CauHinh(null)).isEmpty());
        }
    }
}

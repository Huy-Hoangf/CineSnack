package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class HoiQuyThoiGianDatVeKiemThu {

    @Test
    void tuChoiSuatDaBatDauTrongLucChoKhoa() {
        var khoDon = mock(KhoDonHang.class);
        var danhMuc = mock(KhoDanhMucDatVe.class);
        var nguoiDung = mock(DichVuNguoiDung.class);
        var dongHo = new MutableClock(Instant.parse("2026-10-14T03:00:00Z"));
        var batDau = LocalDateTime.now(dongHo).plusSeconds(5);
        when(nguoiDung.layTaiKhoanHoatDong("customer@example.com")).thenReturn(
            new NguoiDung(1, "customer@example.com", "hash", "KHACH_HANG", "HOAT_DONG")
        );
        when(danhMuc.timVaKhoaSuatChieu(1L)).thenAnswer(lanGoi -> {
            // Simulate time spent waiting for another transaction's show lock.
            dongHo.tienThem(Duration.ofSeconds(10));
            return new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                batDau,
                "SAP_CHIEU"
            );
        });
        when(danhMuc.timGhe(1L)).thenReturn(new KhoDanhMucDatVe.Ghe(1, 2, "HOAT_DONG"));
        var dichVu = new DichVuDonHang(
            khoDon,
            danhMuc,
            nguoiDung,
            dongHo,
            mock(com.cinesnack.discount.KhoUuDai.class)
        );
        var yeuCau = new YeuCauTaoDon(
            "customer@example.com",
            1L,
            List.of(1L),
            List.of(),
            List.of()
        , null, java.util.UUID.randomUUID().toString());

        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.taoDonHang(yeuCau, "customer@example.com")
        );

        assertEquals(409, loi.getStatusCode().value());
        verify(khoDon, never()).taoDonHang(
            anyLong(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    private static final class MutableClock extends Clock {

        private Instant thoiDiem;
        private final ZoneId muiGio;

        MutableClock(Instant thoiDiem) {
            this(thoiDiem, ZoneId.of("Asia/Ho_Chi_Minh"));
        }

        private MutableClock(Instant thoiDiem, ZoneId muiGio) {
            this.thoiDiem = thoiDiem;
            this.muiGio = muiGio;
        }

        void tienThem(Duration khoangThoiGian) {
            thoiDiem = thoiDiem.plus(khoangThoiGian);
        }

        @Override
        public ZoneId getZone() {
            return muiGio;
        }

        @Override
        public Clock withZone(ZoneId muiGio) {
            return new MutableClock(thoiDiem, muiGio);
        }

        @Override
        public Instant instant() {
            return thoiDiem;
        }
    }
}

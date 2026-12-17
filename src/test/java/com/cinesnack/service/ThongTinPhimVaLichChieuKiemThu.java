package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.repository.KhoQuanLyPhim;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import jakarta.validation.Validation;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ThongTinPhimVaLichChieuKiemThu {

    private final KhoQuanLyPhim dsPhim = mock(KhoQuanLyPhim.class);
    private final KhoQuanLySuatChieu khoSuatChieu = mock(KhoQuanLySuatChieu.class);
    private final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    private final DichVuQuanLyDanhMuc dichVu = new DichVuQuanLyDanhMuc(
        dsPhim,
        khoSuatChieu,
        dichVuNguoiDung,
        Clock.systemUTC(),
        mock(com.cinesnack.catalog.service.DichVuChinhSachRap.class)
    );

    private DanhMucQuanTri.YeuCauPhim edit(
        String ten,
        String theLoai,
        int thoiLuong,
        String rating,
        String trangThai,
        String daoDien,
        String trailer
    ) {
        return new DanhMucQuanTri.YeuCauPhim(
            ten,
            theLoai,
            "New description",
            "New actors",
            thoiLuong,
            rating,
            "/new.png",
            trangThai,
            daoDien,
            trailer
        );
    }

    @Test
    void trailerMustBeHttpsWithHostAndWithoutCredentials() {
        try (var boTao = Validation.buildDefaultValidatorFactory()) {
            var boKiemTra = boTao.getValidator();
            for (String trailer : new String[] {
                "http://example.com/a",
                "javascript:alert(1)",
                "https://user:pass@example.com/a",
                "https:/nohost",
                "https://example.com/" + "x".repeat(500),
            }) {
                assertFalse(
                    boKiemTra
                        .validate(edit("Phim", "Hài", 90, "P", "DANG_CHIEU", "Đạo diễn", trailer))
                        .isEmpty(),
                    trailer
                );
            }
            for (String trailer : new String[] { null, "", "https://example.com/watch?v=1" }) {
                assertTrue(
                    boKiemTra
                        .validate(edit("Phim", "Hài", 90, "P", "DANG_CHIEU", null, trailer))
                        .isEmpty()
                );
            }
            assertFalse(
                boKiemTra
                    .validate(edit("Phim", "Hài", 90, "P", "DANG_CHIEU", "x".repeat(201), null))
                    .isEmpty()
            );
        }
    }

    @Test
    void soldMovieAllowsMetadataButProtectsHistoricalAttributes() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "", "QUAN_TRI", "HOAT_DONG")
        );
        var cu = new DanhMuc.Phim(
            1,
            "Phim",
            "Hài",
            "Old",
            "Old actors",
            90,
            "P",
            null,
            "DANG_CHIEU"
        );
        when(dsPhim.khoaPhim(1)).thenReturn(cu);
        when(dsPhim.phimCoVe(1)).thenReturn(true);
        var metadata = edit(
            "Phim",
            "Hài",
            90,
            "P",
            "DANG_CHIEU",
            "Đạo diễn",
            "https://example.com/trailer"
        );
        when(dsPhim.timPhim(1)).thenReturn(cu);
        assertDoesNotThrow(() -> dichVu.luuPhim(1L, metadata, "admin"));
        verify(dsPhim).capNhatPhim(1, metadata);
        for (var protectedEdit : List.of(
            edit("Other", "Hài", 90, "P", "DANG_CHIEU", null, null),
            edit("Phim", "Other", 90, "P", "DANG_CHIEU", null, null),
            edit("Phim", "Hài", 91, "P", "DANG_CHIEU", null, null),
            edit("Phim", "Hài", 90, "T18", "DANG_CHIEU", null, null),
            edit("Phim", "Hài", 90, "P", "NGUNG_CHIEU", null, null)
        )) {
            assertEquals(
                409,
                assertThrows(ResponseStatusException.class, () ->
                    dichVu.luuPhim(1L, protectedEdit, "admin")
                )
                    .getStatusCode()
                    .value()
            );
        }
    }

    @Test
    void lichChieuDungRanhGioiNgayVietNamVaQuyenQuanTriHienTai() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "", "QUAN_TRI", "HOAT_DONG")
        );
        dichVu.lichChieu("admin", LocalDate.of(2026, 11, 9), 2L, "HUY");
        verify(khoSuatChieu).lichChieu(
            LocalDateTime.parse("2026-11-09T00:00:00"),
            LocalDateTime.parse("2026-11-10T00:00:00"),
            2L,
            "HUY"
        );
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.lichChieu("admin", LocalDate.now(), 2L, "UNKNOWN")
            )
                .getStatusCode()
                .value()
        );
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.lichChieu("admin", LocalDate.now(), null, "")
            )
                .getStatusCode()
                .value()
        );
    }
}

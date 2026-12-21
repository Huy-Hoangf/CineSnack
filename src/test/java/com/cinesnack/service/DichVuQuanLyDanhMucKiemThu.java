package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.repository.KhoQuanLyPhim;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuQuanLyDanhMucKiemThu {

    private final KhoQuanLyPhim dsPhim = mock(KhoQuanLyPhim.class);
    private final KhoQuanLySuatChieu khoSuatChieu = mock(KhoQuanLySuatChieu.class);
    private final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-14T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final com.cinesnack.catalog.service.DichVuChinhSachRap chinhSach = mock(
        com.cinesnack.catalog.service.DichVuChinhSachRap.class
    );
    private final DichVuQuanLyDanhMuc dichVu = new DichVuQuanLyDanhMuc(
        dsPhim,
        khoSuatChieu,
        dichVuNguoiDung,
        dongHo,
        chinhSach
    );
    private final DanhMuc.Phim phim = new DanhMuc.Phim(
        1,
        "Phim",
        "Hành động",
        "Nội dung",
        "Diễn viên",
        120,
        "T13",
        "",
        "DANG_CHIEU",
        null,
        null,
        "2D"
    );
    private final DanhMucQuanTri.YeuCauSuatChieu yeuCau = new DanhMucQuanTri.YeuCauSuatChieu(
        1L,
        2L,
        OffsetDateTime.parse("2026-10-15T10:00:00+07:00"),
        new BigDecimal("80000"),
        "SAP_CHIEU"
    );

    @BeforeEach
    void chuanBi() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        when(dsPhim.khoaPhim(1)).thenReturn(phim);
        when(khoSuatChieu.khoaLoaiPhongHoatDong(2)).thenReturn("2D");
        when(khoSuatChieu.coGheHoatDong(2)).thenReturn(true);
    }

    @Test
    void suatDaGhiNhanHuyKhongDuocSuaHoacXoaLichSu() {
        when(khoSuatChieu.khoaSuatChieu(3)).thenReturn(
            new DanhMuc.SuatChieu(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.batDau(),
                yeuCau.batDau().plusHours(2),
                yeuCau.gia(),
                "HUY"
            )
        );
        when(khoSuatChieu.suatChieuCoLichSuHuy(3)).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.xoaSuatChieu(3, "admin"))
                .getStatusCode()
                .value()
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(3L, yeuCau, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(khoSuatChieu, never()).xoaSuatChieu(anyLong());
        verify(khoSuatChieu, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void gioTrongTinhTheoThoiLuongPhimVaGioDonPhongThucTe() {
        var ngay = LocalDate.parse("2026-10-15");
        var batDau = OffsetDateTime.parse("2026-10-15T11:42:00+07:00");
        when(dsPhim.timPhim(1)).thenReturn(phim);
        when(khoSuatChieu.dsPhong()).thenReturn(
            List.of(new DanhMucQuanTri.Phong(2, "Phòng", "2D"))
        );
        when(khoSuatChieu.lichChieu(any(), any(), eq(2L), eq(""))).thenReturn(
            List.of(
                new DanhMuc.SuatChieu(
                    7,
                    1,
                    "Phim",
                    2,
                    "Phòng",
                    batDau,
                    batDau.plusHours(2),
                    BigDecimal.ZERO,
                    "SAP_CHIEU"
                ),
                new DanhMuc.SuatChieu(
                    8,
                    1,
                    "Phim",
                    2,
                    "Phòng",
                    batDau.plusHours(4),
                    batDau.plusHours(6),
                    BigDecimal.ZERO,
                    "HUY"
                )
            )
        );
        assertEquals(
            List.of(
                new DanhMucQuanTri.KhungGioTrong("2026-10-15T09:00", "2026-10-15T09:27"),
                new DanhMucQuanTri.KhungGioTrong("2026-10-15T13:57", "2026-10-15T22:00")
            ),
            dichVu.gioTrong(1, 2, ngay, "admin")
        );
    }

    @Test
    void cannotOpenSalesInRoomWithoutActiveSeats() {
        when(khoSuatChieu.coGheHoatDong(2)).thenReturn(false);
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.luuSuatChieu(null, yeuCau, "admin")
        );
        assertEquals(409, loi.getStatusCode().value());
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void khongTheDoiTrangThaiQuaFormSuaSuat() {
        for (var trangThai : List.of("DA_CHIEU", "DANG_CHIEU", "HUY")) {
            var sua = new DanhMucQuanTri.YeuCauSuatChieu(
                1L, 2L, yeuCau.batDau(), yeuCau.gia(), trangThai
            );
            assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> dichVu.luuSuatChieu(3L, sua, "admin")).getStatusCode().value());
        }
        verify(khoSuatChieu, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void khongMoBanGiaKhongTuBangGiaCu() {
        when(chinhSach.giaChoSuatChieu(2L, yeuCau.batDau())).thenReturn(
            new com.cinesnack.catalog.dto.ChinhSachRap.GiaSuatChieu(BigDecimal.ZERO, BigDecimal.TEN)
        );
        var theoBangGia = new DanhMucQuanTri.YeuCauSuatChieu(
            1L, 2L, yeuCau.batDau(), null, null, "SAP_CHIEU", "POLICY"
        );
        assertEquals(400, assertThrows(ResponseStatusException.class,
            () -> dichVu.luuSuatChieu(null, theoBangGia, "admin")).getStatusCode().value());
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void nhanVienKhongDocDuocDanhMucQuanLyDuConPhienQuanTriCu() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(1, "admin", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () -> dichVu.dsPhim("admin", 0, 20))
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(dsPhim, khoSuatChieu);
    }

    @Test
    void tinhGioKetThucTuPhimVaChuanHoaGioVietNam() {
        dichVu.luuSuatChieu(null, yeuCau, "admin");
        verify(khoSuatChieu).themSuatChieu(
            yeuCau,
            LocalDateTime.parse("2026-10-15T10:00:00"),
            LocalDateTime.parse("2026-10-15T12:00:00")
        );
    }

    @Test
    void chinhSachChupGiaMayChuVaBaoVeSuatDaBan() {
        when(chinhSach.giaChoSuatChieu(2, yeuCau.batDau())).thenReturn(
            new com.cinesnack.catalog.dto.ChinhSachRap.GiaSuatChieu(
                new BigDecimal("100000"),
                new BigDecimal("130000")
            )
        );
        var fromPolicy = new DanhMucQuanTri.YeuCauSuatChieu(
            1L,
            2L,
            yeuCau.batDau(),
            BigDecimal.ONE,
            BigDecimal.ONE,
            "SAP_CHIEU",
            "POLICY"
        );
        dichVu.luuSuatChieu(null, fromPolicy, "admin");
        var captured = org.mockito.ArgumentCaptor.forClass(DanhMucQuanTri.YeuCauSuatChieu.class);
        verify(khoSuatChieu).themSuatChieu(captured.capture(), any(), any());
        assertEquals(new BigDecimal("100000"), captured.getValue().gia());
        assertEquals(new BigDecimal("30000"), captured.getValue().phuThuVip());
        assertEquals("POLICY", captured.getValue().cheDoGia());

        when(khoSuatChieu.khoaSuatChieu(3)).thenReturn(
            new DanhMuc.SuatChieu(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.batDau(),
                yeuCau.batDau().plusHours(2),
                yeuCau.gia(),
                "SAP_CHIEU"
            )
        );
        when(khoSuatChieu.suatChieuCoVe(3)).thenReturn(true);
        clearInvocations(chinhSach);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(3L, fromPolicy, "admin")
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(chinhSach);
        verify(khoSuatChieu, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void tuChoiSuatKhongDuMuoiLamPhutDonPhongTruocKhiGhi() {
        when(
            khoSuatChieu.trungLichChieu(
                2,
                LocalDateTime.parse("2026-10-15T09:45:00"),
                LocalDateTime.parse("2026-10-15T12:15:00"),
                0
            )
        ).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(null, yeuCau, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void cannotScheduleMovieInRoomWithDifferentFormat() {
        when(khoSuatChieu.khoaLoaiPhongHoatDong(2)).thenReturn("3D");
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.luuSuatChieu(null, yeuCau, "admin")
        );
        assertEquals(409, loi.getStatusCode().value());
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void cannotScheduleMovieBeforeChoosingFormat() {
        when(dsPhim.khoaPhim(1)).thenReturn(
            new DanhMuc.Phim(
                1,
                "Phim cũ",
                "Hành động",
                "Nội dung",
                "Diễn viên",
                120,
                "T13",
                "",
                "DANG_CHIEU"
            )
        );
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.luuSuatChieu(null, yeuCau, "admin")
        );
        assertEquals(409, loi.getStatusCode().value());
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void suaChiGiaGiuKhoangDonPhongCu() {
        when(khoSuatChieu.khoaSuatChieu(3)).thenReturn(
            new DanhMuc.SuatChieu(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.batDau(),
                yeuCau.batDau().plusHours(2),
                new BigDecimal("70000"),
                "SAP_CHIEU"
            )
        );
        dichVu.luuSuatChieu(3L, yeuCau, "admin");
        verify(khoSuatChieu, never()).trungLichChieu(anyLong(), any(), any(), anyLong());
        verify(khoSuatChieu).capNhatSuatChieu(eq(3L), eq(yeuCau), any(), any());
    }

    @Test
    void khongMoLaiSuatDaHuyDuChuaCoLichSuHuy() {
        when(khoSuatChieu.khoaSuatChieu(3)).thenReturn(
            new DanhMuc.SuatChieu(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.batDau(),
                yeuCau.batDau().plusHours(2),
                yeuCau.gia(),
                "HUY"
            )
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(3L, yeuCau, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(khoSuatChieu, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void cannotChangeMovieFormatWhenUpcomingRoomWouldConflict() {
        when(dsPhim.phimCoSuatToiKhacDinhDangPhong(1, "3D", LocalDateTime.now(dongHo))).thenReturn(
            true
        );
        var edit = new DanhMucQuanTri.YeuCauPhim(
            "Phim",
            "Hành động",
            "Nội dung",
            "Diễn viên",
            120,
            "T13",
            "",
            "DANG_CHIEU",
            null,
            null,
            "3D"
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.luuPhim(1L, edit, "admin"))
                .getStatusCode()
                .value()
        );
        verify(dsPhim, never()).capNhatPhim(anyLong(), any());
    }

    @Test
    void cannotMoveShowWithAnyTicketHistory() {
        when(khoSuatChieu.khoaSuatChieu(3)).thenReturn(
            new DanhMuc.SuatChieu(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.batDau(),
                yeuCau.batDau().plusHours(2),
                yeuCau.gia(),
                "SAP_CHIEU"
            )
        );
        when(khoSuatChieu.suatChieuCoVe(3)).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(3L, yeuCau, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(khoSuatChieu, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void phimCoLichDuocLuuTruDeGiuKhoaNgoai() {
        when(dsPhim.phimCoSuatChieu(1)).thenReturn(true);
        dichVu.xoaPhim(1, "admin");
        verify(dsPhim).luuTruPhim(1);
        verify(dsPhim, never()).xoaPhim(anyLong());
    }

    @Test
    void cannotArchiveMovieWithPendingTickets() {
        when(dsPhim.phimCoVeChoThanhToan(1)).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.xoaPhim(1, "admin"))
                .getStatusCode()
                .value()
        );
        verify(dsPhim, never()).luuTruPhim(anyLong());
        verify(dsPhim, never()).xoaPhim(anyLong());
    }

    @Test
    void cannotChangeDurationOfScheduledMovie() {
        when(dsPhim.phimCoSuatChieu(1)).thenReturn(true);
        var edit = new DanhMucQuanTri.YeuCauPhim(
            "Phim",
            "Hành động",
            "Nội dung",
            "Diễn viên",
            130,
            "T13",
            "",
            "DANG_CHIEU"
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () -> dichVu.luuPhim(1L, edit, "admin"))
                .getStatusCode()
                .value()
        );
        verify(dsPhim, never()).capNhatPhim(anyLong(), any());
    }

    @Test
    void cannotCreatePastShow() {
        var past = new DanhMucQuanTri.YeuCauSuatChieu(
            1L,
            2L,
            OffsetDateTime.parse("2026-10-13T10:00:00+07:00"),
            yeuCau.gia(),
            "SAP_CHIEU"
        );
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(null, past, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(khoSuatChieu, never()).themSuatChieu(any(), any(), any());
    }
}

package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.catalog.repository.AdminMovieRepository;
import com.cinesnack.catalog.repository.AdminShowtimeRepository;
import com.cinesnack.catalog.service.AdminCatalogService;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class AdminCatalogServiceTest {

    private final AdminMovieRepository dsPhim = mock(AdminMovieRepository.class);
    private final AdminShowtimeRepository showtimes = mock(AdminShowtimeRepository.class);
    private final UserService dichVuNguoiDung = mock(UserService.class);
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-14T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final com.cinesnack.catalog.service.TheaterPolicyService chinhSach = mock(com.cinesnack.catalog.service.TheaterPolicyService.class);
    private final AdminCatalogService dichVu = new AdminCatalogService(
        dsPhim,
        showtimes,
        dichVuNguoiDung,
        dongHo,
        chinhSach
    );
    private final Catalog.Movie movie = new Catalog.Movie(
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
    private final AdminCatalog.ShowRequest yeuCau =
        new AdminCatalog.ShowRequest(
            1L,
            2L,
            OffsetDateTime.parse("2026-10-15T10:00:00+07:00"),
            new BigDecimal("80000"),
            "SAP_CHIEU"
        );

    @BeforeEach
    void chuanBi() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new User(1, "admin", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        when(dsPhim.khoaPhim(1)).thenReturn(movie);
        when(showtimes.khoaLoaiPhongHoatDong(2)).thenReturn("2D");
        when(showtimes.coGheHoatDong(2)).thenReturn(true);
    }

    @Test
    void suatDaGhiNhanHuyKhongDuocSuaHoacXoaLichSu() {
        when(showtimes.khoaSuatChieu(3)).thenReturn(new Catalog.Show(3,1,"Phim",2,"Phòng",
            yeuCau.startsAt(),yeuCau.startsAt().plusHours(2),yeuCau.price(),"HUY"));
        when(showtimes.suatChieuCoLichSuHuy(3)).thenReturn(true);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->dichVu.xoaSuatChieu(3,"admin")).getStatusCode().value());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->dichVu.luuSuatChieu(3L,yeuCau,"admin")).getStatusCode().value());
        verify(showtimes,never()).xoaSuatChieu(anyLong());
        verify(showtimes,never()).capNhatSuatChieu(anyLong(),any(),any(),any());
    }

    @Test
    void gioTrongTinhTheoThoiLuongPhimVaGioDonPhongThucTe() {
        var ngay = LocalDate.parse("2026-10-15");
        var batDau = OffsetDateTime.parse("2026-10-15T11:42:00+07:00");
        when(dsPhim.timPhim(1)).thenReturn(movie);
        when(showtimes.dsPhong()).thenReturn(List.of(new AdminCatalog.Room(2, "Phòng", "2D")));
        when(showtimes.lichChieu(any(), any(), eq(2L), eq(""))).thenReturn(List.of(
            new Catalog.Show(7, 1, "Phim", 2, "Phòng", batDau, batDau.plusHours(2),
                BigDecimal.ZERO, "SAP_CHIEU"),
            new Catalog.Show(8, 1, "Phim", 2, "Phòng", batDau.plusHours(4), batDau.plusHours(6),
                BigDecimal.ZERO, "HUY")
        ));
        assertEquals(List.of(
            new AdminCatalog.KhungGioTrong("2026-10-15T09:00", "2026-10-15T09:27"),
            new AdminCatalog.KhungGioTrong("2026-10-15T13:57", "2026-10-15T22:00")
        ), dichVu.gioTrong(1, 2, ngay, "admin"));
    }

    @Test
    void cannotOpenSalesInRoomWithoutActiveSeats() {
        when(showtimes.coGheHoatDong(2)).thenReturn(false);
        var error = assertThrows(ResponseStatusException.class, () ->
            dichVu.luuSuatChieu(null, yeuCau, "admin")
        );
        assertEquals(409, error.getStatusCode().value());
        verify(showtimes, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void suatCoSanTrongPhongKhongCoGheHoatDongVanHuyDuoc() {
        when(showtimes.coGheHoatDong(2)).thenReturn(false);
        when(showtimes.khoaSuatChieu(3)).thenReturn(new Catalog.Show(
            3, 1, "Phim", 2, "Phòng", yeuCau.startsAt(), yeuCau.startsAt().plusHours(2),
            yeuCau.price(), "SAP_CHIEU"
        ));
        var cancel = new AdminCatalog.ShowRequest(
            1L, 2L, yeuCau.startsAt(), yeuCau.price(), "HUY"
        );
        dichVu.luuSuatChieu(3L, cancel, "admin");
        verify(showtimes).capNhatSuatChieu(eq(3L), eq(cancel), any(), any());
    }

    @Test
    void nhanVienKhongDocDuocDanhMucQuanLyDuConPhienQuanTriCu() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new User(1, "admin", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.dsPhim("admin", 0, 20)
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(dsPhim, showtimes);
    }

    @Test
    void tinhGioKetThucTuPhimVaChuanHoaGioVietNam() {
        dichVu.luuSuatChieu(null, yeuCau, "admin");
        verify(showtimes).themSuatChieu(
            yeuCau,
            LocalDateTime.parse("2026-10-15T10:00:00"),
            LocalDateTime.parse("2026-10-15T12:00:00")
        );
    }

    @Test
    void chinhSachChupGiaMayChuVaBaoVeSuatDaBan() {
        when(chinhSach.giaChoSuatChieu(2, yeuCau.startsAt())).thenReturn(
            new com.cinesnack.catalog.dto.TheaterPolicy.ShowPrices(new BigDecimal("100000"), new BigDecimal("130000")));
        var fromPolicy = new AdminCatalog.ShowRequest(1L, 2L, yeuCau.startsAt(), BigDecimal.ONE, BigDecimal.ONE, "SAP_CHIEU", "POLICY");
        dichVu.luuSuatChieu(null, fromPolicy, "admin");
        var captured = org.mockito.ArgumentCaptor.forClass(AdminCatalog.ShowRequest.class);
        verify(showtimes).themSuatChieu(captured.capture(), any(), any());
        assertEquals(new BigDecimal("100000"), captured.getValue().price());
        assertEquals(new BigDecimal("30000"), captured.getValue().vipSurcharge());
        assertEquals("POLICY", captured.getValue().pricingMode());

        when(showtimes.khoaSuatChieu(3)).thenReturn(new Catalog.Show(3, 1, "Phim", 2, "Phòng", yeuCau.startsAt(), yeuCau.startsAt().plusHours(2), yeuCau.price(), "SAP_CHIEU"));
        when(showtimes.suatChieuCoVe(3)).thenReturn(true);
        clearInvocations(chinhSach);
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> dichVu.luuSuatChieu(3L, fromPolicy, "admin")).getStatusCode().value());
        verifyNoInteractions(chinhSach);
        verify(showtimes, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void tuChoiSuatKhongDuMuoiLamPhutDonPhongTruocKhiGhi() {
        when(
            showtimes.trungLichChieu(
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
        verify(showtimes, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void cannotScheduleMovieInRoomWithDifferentFormat() {
        when(showtimes.khoaLoaiPhongHoatDong(2)).thenReturn("3D");
        var error = assertThrows(ResponseStatusException.class, () -> dichVu.luuSuatChieu(null, yeuCau, "admin"));
        assertEquals(409, error.getStatusCode().value());
        verify(showtimes, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void cannotScheduleMovieBeforeChoosingFormat() {
        when(dsPhim.khoaPhim(1)).thenReturn(new Catalog.Movie(
            1, "Phim cũ", "Hành động", "Nội dung", "Diễn viên", 120, "T13", "", "DANG_CHIEU"
        ));
        var error = assertThrows(ResponseStatusException.class, () -> dichVu.luuSuatChieu(null, yeuCau, "admin"));
        assertEquals(409, error.getStatusCode().value());
        verify(showtimes, never()).themSuatChieu(any(), any(), any());
    }

    @Test
    void suaChiGiaGiuKhoangDonPhongCu() {
        when(showtimes.khoaSuatChieu(3)).thenReturn(new Catalog.Show(
            3, 1, "Phim", 2, "Phòng", yeuCau.startsAt(), yeuCau.startsAt().plusHours(2),
            new BigDecimal("70000"), "SAP_CHIEU"
        ));
        dichVu.luuSuatChieu(3L, yeuCau, "admin");
        verify(showtimes, never()).trungLichChieu(anyLong(), any(), any(), anyLong());
        verify(showtimes).capNhatSuatChieu(eq(3L), eq(yeuCau), any(), any());
    }

    @Test
    void khoiPhucSuatDaHuyCanKhoangDonPhong() {
        when(showtimes.khoaSuatChieu(3)).thenReturn(new Catalog.Show(
            3, 1, "Phim", 2, "Phòng", yeuCau.startsAt(), yeuCau.startsAt().plusHours(2),
            yeuCau.price(), "HUY"
        ));
        when(showtimes.trungLichChieu(
            2, LocalDateTime.parse("2026-10-15T09:45:00"), LocalDateTime.parse("2026-10-15T12:15:00"), 3
        )).thenReturn(true);
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> dichVu.luuSuatChieu(3L, yeuCau, "admin"))
            .getStatusCode().value());
        verify(showtimes, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
    }

    @Test
    void cannotChangeMovieFormatWhenUpcomingRoomWouldConflict() {
        when(dsPhim.phimCoSuatToiKhacDinhDangPhong(1, "3D", LocalDateTime.now(dongHo))).thenReturn(true);
        var edit = new AdminCatalog.MovieRequest(
            "Phim", "Hành động", "Nội dung", "Diễn viên", 120, "T13", "", "DANG_CHIEU", null, null, "3D"
        );
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> dichVu.luuPhim(1L, edit, "admin"))
            .getStatusCode().value());
        verify(dsPhim, never()).capNhatPhim(anyLong(), any());
    }

    @Test
    void cannotMoveShowWithAnyTicketHistory() {
        when(showtimes.khoaSuatChieu(3)).thenReturn(
            new Catalog.Show(
                3,
                1,
                "Phim",
                2,
                "Phòng",
                yeuCau.startsAt(),
                yeuCau.startsAt().plusHours(2),
                yeuCau.price(),
                "SAP_CHIEU"
            )
        );
        when(showtimes.suatChieuCoVe(3)).thenReturn(true);
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuSuatChieu(3L, yeuCau, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(showtimes, never()).capNhatSuatChieu(anyLong(), any(), any(), any());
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
            assertThrows(ResponseStatusException.class, () ->
                dichVu.xoaPhim(1, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(dsPhim, never()).luuTruPhim(anyLong());
        verify(dsPhim, never()).xoaPhim(anyLong());
    }

    @Test
    void cannotChangeDurationOfScheduledMovie() {
        when(dsPhim.phimCoSuatChieu(1)).thenReturn(true);
        var edit = new AdminCatalog.MovieRequest(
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
            assertThrows(ResponseStatusException.class, () ->
                dichVu.luuPhim(1L, edit, "admin")
            )
                .getStatusCode()
                .value()
        );
        verify(dsPhim, never()).capNhatPhim(anyLong(), any());
    }

    @Test
    void cannotCreatePastShow() {
        var past = new AdminCatalog.ShowRequest(
            1L,
            2L,
            OffsetDateTime.parse("2026-10-13T10:00:00+07:00"),
            yeuCau.price(),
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
        verify(showtimes, never()).themSuatChieu(any(), any(), any());
    }
}

package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.web.server.ResponseStatusException;

class DichVuDonHangKiemThu {

    @Test
    void nhanVienVaQuanTriKhongTaoDonOnlineDuQuaDichVu() {
        for (String vaiTro : List.of("NHAN_VIEN", "QUAN_TRI")) {
            when(dichVuNguoiDung.layTaiKhoanHoatDong("worker")).thenReturn(
                new NguoiDung(7, "worker", "", vaiTro, "HOAT_DONG")
            );
            assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () ->
                    dichVu.taoDonHang(taoYeuCau(List.of(1L)), "worker")
                )
                    .getStatusCode()
                    .value()
            );
        }
        verify(danhMucDatVe, never()).timVaKhoaSuatChieu(anyLong());
    }

    @Test
    void maVachBapNuocChiGiaoMonChoVaTuChoiDungLai() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(7, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        when(khoDonHang.giaoTheoHoaDon(eq("HDB1"), eq(7L), any())).thenReturn(2, 0);
        assertEquals(2, dichVu.giaoTheoHoaDon("HDB1", "staff"));
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.giaoTheoHoaDon("HDB1", "staff")
            )
                .getStatusCode()
                .value()
        );
    }

    @Test
    void khachKhongDuocDungMaVachNhanBapNuoc() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("customer")).thenReturn(
            new NguoiDung(8, "customer", "", "KHACH_HANG", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.giaoTheoHoaDon("HDB1", "customer")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, never()).giaoTheoHoaDon(anyString(), anyLong(), any());
    }

    private final KhoDonHang khoDonHang = mock(KhoDonHang.class);
    private final KhoDanhMucDatVe danhMucDatVe = mock(KhoDanhMucDatVe.class);
    private final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-13T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final LocalDateTime hienTai = LocalDateTime.now(dongHo);
    private DichVuDonHang dichVu;

    @BeforeEach
    void chuanBi() {
        dichVu = new DichVuDonHang(
            khoDonHang,
            danhMucDatVe,
            dichVuNguoiDung,
            dongHo,
            mock(com.cinesnack.discount.KhoUuDai.class)
        );
        when(dichVuNguoiDung.layTaiKhoanHoatDong("customer@example.com")).thenReturn(
            new NguoiDung(1L, "customer@example.com", "hash", "KHACH_HANG", "HOAT_DONG")
        );
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                hienTai.plusHours(1),
                "SAP_CHIEU"
            )
        );
        when(danhMucDatVe.timGhe(anyLong())).thenAnswer(lanGoi ->
            new KhoDanhMucDatVe.Ghe(lanGoi.getArgument(0), 2, "HOAT_DONG")
        );
        when(danhMucDatVe.timCombo(1L)).thenReturn(
            new KhoDanhMucDatVe.MonAn(1, "Combo", new BigDecimal("59000"), "HOAT_DONG")
        );
        when(
            khoDonHang.taoDonHang(anyLong(), anyString(), anyString(), any(), any(), any())
        ).thenReturn(5L);
    }

    @Test
    void tinhGiaTuDanhMucVaGiuChoMuoiLamPhut() {
        var yeuCau = taoYeuCau(List.of(1L, 2L));
        DonHang donHang = dichVu.taoDonHang(yeuCau, "customer@example.com");
        assertEquals(0, donHang.tongTien().compareTo(new BigDecimal("219000")));
        assertEquals(hienTai.plusMinutes(15), donHang.hetHanLuc());
        verify(khoDonHang).luuNguonTaoDon(5L, "ONLINE", null);
        verify(khoDonHang).themVe(5L, 1L, 1L, new BigDecimal("80000"));
        verify(khoDonHang).themBapNuoc(5L, null, 1L, "Combo", 1, new BigDecimal("59000"));
    }

    @ParameterizedTest
    @CsvSource({ "70000, 20000, 90000, 180000,", "100000, 30000, 130000, 260000,", "70000, 20000, 75000, 150000, 150000" })
    void gheCouplePhaiDatHaiChoDungGiaCap(
        BigDecimal giaThuong,
        BigDecimal phuThuVip,
        BigDecimal giaMoiGhe,
        BigDecimal giaCap, BigDecimal giaCauHinh
    ) {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                giaThuong,
                phuThuVip, giaCauHinh,
                hienTai.plusHours(1),
                "SAP_CHIEU"
            )
        );
        when(danhMucDatVe.timGhe(1L)).thenReturn(
            new KhoDanhMucDatVe.Ghe(1, 2, "HOAT_DONG", "COUPLE", "A1")
        );
        when(danhMucDatVe.timGhe(2L)).thenReturn(
            new KhoDanhMucDatVe.Ghe(2, 2, "HOAT_DONG", "COUPLE", "A2")
        );
        when(danhMucDatVe.maGheCoupleTrongPhong(2L)).thenReturn(java.util.Set.of("A1", "A2"));
        assertThrows(ResponseStatusException.class, () ->
            dichVu.taoDonHang(
                new YeuCauTaoDon("customer@example.com", 1L, List.of(1L), List.of(), List.of(), null, java.util.UUID.randomUUID().toString()),
                "customer@example.com"
            )
        );
        assertEquals(
            0,
            giaCap.compareTo(
                dichVu
                    .taoDonHang(
                        new YeuCauTaoDon(
                            "customer@example.com",
                            1L,
                            List.of(1L, 2L),
                            List.of(),
                            List.of()
                        , null, java.util.UUID.randomUUID().toString()),
                        "customer@example.com"
                    )
                    .tongTien()
            )
        );
        verify(khoDonHang).themVe(5L, 1L, 1L, giaMoiGhe);
        verify(khoDonHang).themVe(5L, 1L, 2L, giaMoiGhe);
    }

    @Test
    void datCoupleSauLoiDiKhongGhepNhamHaiCap() {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(1, 2, new BigDecimal("70000"), new BigDecimal("20000"),
                new BigDecimal("150001"), hienTai.plusHours(1), "SAP_CHIEU"));
        when(danhMucDatVe.maGheCoupleTrongPhong(2L)).thenReturn(java.util.Set.of("B2", "B3", "B4", "B5"));
        when(danhMucDatVe.timGhe(1L)).thenReturn(new KhoDanhMucDatVe.Ghe(1, 2, "HOAT_DONG", "COUPLE", "B2"));
        when(danhMucDatVe.timGhe(2L)).thenReturn(new KhoDanhMucDatVe.Ghe(2, 2, "HOAT_DONG", "COUPLE", "B3"));
        when(danhMucDatVe.timGhe(3L)).thenReturn(new KhoDanhMucDatVe.Ghe(3, 2, "HOAT_DONG", "COUPLE", "B4"));
        assertThrows(ResponseStatusException.class, () -> dichVu.taoDonHang(
            new YeuCauTaoDon("customer@example.com", 1L, List.of(2L, 3L), List.of(), List.of(), null, java.util.UUID.randomUUID().toString()),
            "customer@example.com"));
        var don = dichVu.taoDonHang(new YeuCauTaoDon("customer@example.com", 1L, List.of(1L, 2L),
            List.of(), List.of(), null, java.util.UUID.randomUUID().toString()), "customer@example.com");
        assertEquals(150001, don.tongTien().intValueExact());
    }

    @Test
    void gioiHanDatVeToiDaBayNgay() {
        var yeuCau = taoYeuCau(List.of(1L));
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                hienTai.plusDays(7),
                "SAP_CHIEU"
            ),
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                hienTai.plusDays(7).plusSeconds(1),
                "SAP_CHIEU"
            )
        );
        assertEquals(
            "CHO_THANH_TOAN",
            dichVu.taoDonHang(yeuCau, "customer@example.com").trangThai()
        );
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.taoDonHang(yeuCau, "customer@example.com")
        );
        assertEquals(409, loi.getStatusCode().value());
        assertTrue(loi.getReason().contains("7 ngày"));
    }

    @Test
    void giaVipDuocTinhTheoPhuThuCuaSuatVaLuuTrenTungVe() {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                new BigDecimal("20000"),
                hienTai.plusHours(1),
                "SAP_CHIEU"
            )
        );
        when(danhMucDatVe.timGhe(2L)).thenReturn(new KhoDanhMucDatVe.Ghe(2, 2, "HOAT_DONG", "VIP"));
        DonHang don = dichVu.taoDonHang(taoYeuCau(List.of(1L, 2L)), "customer@example.com");
        assertEquals(0, don.tongTien().compareTo(new BigDecimal("239000")));
        verify(khoDonHang).themVe(5L, 1L, 1L, new BigDecimal("80000"));
        verify(khoDonHang).themVe(5L, 1L, 2L, new BigDecimal("100000"));
    }

    @Test
    void choPhepDonChiBapNuoc() {
        var yeuCau = new YeuCauTaoDon(
            "customer@example.com",
            null,
            List.of(),
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
        assertEquals(
            0,
            dichVu
                .taoDonHang(yeuCau, "customer@example.com")
                .tongTien()
                .compareTo(new BigDecimal("59000"))
        );
        verify(danhMucDatVe, never()).timVaKhoaSuatChieu(anyLong());
    }

    @Test
    void nhanVienCoTheTaoDonTaiQuay() {
        when(
            khoDonHang.taoDonHang(isNull(), anyString(), anyString(), any(), any(), any())
        ).thenReturn(6L);
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")).thenReturn(
            new NguoiDung(2L, "staff@example.com", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        DonHang don = dichVu.taoDonTaiQuay(taoYeuCau(List.of(1L)), "staff@example.com");
        assertEquals("CHO_THANH_TOAN", don.trangThai());
        assertNull(don.maNguoiDung());
        verify(khoDonHang).luuNguonTaoDon(6L, "TAI_QUAY", 2L);
    }

    @Test
    void donTaiQuayKhongCanEmail() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")).thenReturn(
            new NguoiDung(2L, "staff@example.com", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        var yeuCau = new YeuCauTaoDon(
            null,
            1L,
            List.of(1L),
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
        assertNull(dichVu.taoDonTaiQuay(yeuCau, "staff@example.com").thuDienTu());
        verify(khoDonHang).taoDonHang(isNull(), anyString(), isNull(), any(), any(), any());
    }

    @Test
    void donOnlineVanBatBuocEmail() {
        var yeuCau = new YeuCauTaoDon(
            null,
            1L,
            List.of(1L),
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonHang(yeuCau, "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () -> dichVu.taoDonKhach(yeuCau, "phien-kiem-thu"))
                .getStatusCode()
                .value()
        );
    }

    @Test
    void khachKhongTheTaoDonTaiQuay() {
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonTaiQuay(taoYeuCau(List.of(1L)), "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, never()).taoDonHang(
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void quanTriKhongTheTaoDonTaiQuay() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("admin@example.com")).thenReturn(
            new NguoiDung(3L, "admin@example.com", "hash", "QUAN_TRI", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonTaiQuay(taoYeuCau(List.of(1L)), "admin@example.com")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, never()).taoDonHang(
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void chiNhanVienMoiGiaoDuocMonChuaGiao() {
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.giaoBapNuoc("DH1", 1, "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")).thenReturn(
            new NguoiDung(2, "staff@example.com", "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.giaoBapNuoc("DH1", 1, "staff@example.com")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang).giaoBapNuoc(eq("DH1"), eq(1L), eq(2L), any());
    }

    @Test
    void giuChoKhongQuaGioChieu() {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                1,
                2,
                new BigDecimal("80000"),
                hienTai.plusMinutes(5),
                "SAP_CHIEU"
            )
        );
        assertEquals(
            hienTai.plusMinutes(5),
            dichVu.taoDonHang(taoYeuCau(List.of(1L)), "customer@example.com").hetHanLuc()
        );
    }

    @Test
    void tuChoiGheTrungVaDonRong() {
        kiemTraMaTrangThai(400, taoYeuCau(List.of(1L, 1L)));
        kiemTraMaTrangThai(
            400,
            new YeuCauTaoDon("customer@example.com", null, List.of(), List.of(), List.of(), null, java.util.UUID.randomUUID().toString())
        );
        verify(khoDonHang, never()).taoDonHang(
            anyLong(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void tuChoiGheSaiPhongHoacDaDat() {
        when(danhMucDatVe.timGhe(1L)).thenReturn(new KhoDanhMucDatVe.Ghe(1, 3, "HOAT_DONG"));
        kiemTraMaTrangThai(400, taoYeuCau(List.of(1L)));
        when(danhMucDatVe.timGhe(1L)).thenReturn(new KhoDanhMucDatVe.Ghe(1, 2, "HOAT_DONG"));
        when(khoDonHang.gheDaDuocDat(1, 1)).thenReturn(true);
        kiemTraMaTrangThai(409, taoYeuCau(List.of(1L)));
    }

    @Test
    void tuChoiSuatDaBatDau() {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(1, 2, BigDecimal.TEN, hienTai, "SAP_CHIEU")
        );
        kiemTraMaTrangThai(409, taoYeuCau(List.of(1L)));
    }

    @Test
    void khongHuyDonDaThanhToan() {
        when(khoDonHang.timVaKhoa("DH01")).thenReturn(
            new DonHang(
                1,
                1L,
                "DH01",
                "customer@example.com",
                BigDecimal.TEN,
                "DA_THANH_TOAN",
                hienTai.plusMinutes(15),
                hienTai
            )
        );
        assertEquals(
            409,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.huyDonHang("DH01", "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, never()).dongChiTiet(anyLong(), anyString());
    }

    @Test
    void tuChoiSanPhamHoacComboThieuMa() {
        kiemTraMaTrangThai(
            400,
            new YeuCauTaoDon(
                "customer@example.com",
                null,
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonSanPham(null, 1)),
                List.of()
            , null, java.util.UUID.randomUUID().toString())
        );
        kiemTraMaTrangThai(
            400,
            new YeuCauTaoDon(
                "customer@example.com",
                null,
                List.of(),
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonCombo(null, 1))
            , null, java.util.UUID.randomUUID().toString())
        );
    }

    @Test
    void tuChoiDonBapNuocOnlineKhongDongCuaKhachVaNguoiDung() {
        when(danhMucDatVe.timCombo(1L)).thenReturn(
            new KhoDanhMucDatVe.MonAn(1, "Combo", BigDecimal.ZERO, "HOAT_DONG")
        );
        var yeuCau = new YeuCauTaoDon(
            "customer@example.com",
            null,
            List.of(),
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
        var guestError = assertThrows(ResponseStatusException.class, () ->
            dichVu.taoDonKhach(yeuCau, "phien-kiem-thu")
        );
        var customerError = assertThrows(ResponseStatusException.class, () ->
            dichVu.taoDonHang(yeuCau, "customer@example.com")
        );
        assertEquals(400, guestError.getStatusCode().value());
        assertEquals(400, customerError.getStatusCode().value());
        verify(khoDonHang).timYeuCauDonKhachDaCapQuyen(eq(yeuCau.maYeuCau()), anySet());
        verify(khoDonHang, times(2)).timYeuCauDaKhoa(anyString(),eq(yeuCau.maYeuCau()));
        verifyNoMoreInteractions(khoDonHang);
    }

    @Test
    void tuChoiVeOnlineKhongDongTruocKhiGhiDonHayGiuGhe() {
        when(danhMucDatVe.timVaKhoaSuatChieu(1L)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(1, 2, BigDecimal.ZERO, hienTai.plusHours(1), "SAP_CHIEU")
        );
        var yeuCau = new YeuCauTaoDon(
            "customer@example.com",
            1L,
            List.of(1L),
            List.of(),
            List.of()
        , null, java.util.UUID.randomUUID().toString());
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () -> dichVu.taoDonKhach(yeuCau, "phien-kiem-thu"))
                .getStatusCode()
                .value()
        );
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonHang(yeuCau, "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
        verify(khoDonHang, atLeastOnce()).gheDaDuocDat(1L, 1L);
        verify(khoDonHang).timYeuCauDonKhachDaCapQuyen(eq(yeuCau.maYeuCau()), anySet());
        verify(khoDonHang, times(2)).timYeuCauDaKhoa(anyString(),eq(yeuCau.maYeuCau()));
        verifyNoMoreInteractions(khoDonHang);
    }

    @Test
    void tuChoiDonTaiQuayKhongDongHoacLeDongTruocKhiGhiDon() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")).thenReturn(
            new NguoiDung(2L, "staff@example.com", "hash", "NHAN_VIEN", "HOAT_DONG")
        );
        var yeuCau = new YeuCauTaoDon(
            null,
            null,
            List.of(),
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
        when(danhMucDatVe.timCombo(1L)).thenReturn(
            new KhoDanhMucDatVe.MonAn(1, "Combo", BigDecimal.ZERO, "HOAT_DONG"),
            new KhoDanhMucDatVe.MonAn(1, "Combo", new BigDecimal("19500.50"), "HOAT_DONG")
        );
        for (int i = 0; i < 2; i++) {
            var loi = assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonTaiQuay(yeuCau, "staff@example.com")
            );
            assertEquals(400, loi.getStatusCode().value());
            assertEquals(i == 0 ? "Tổng thanh toán phải lớn hơn 0 đồng." :
                "Tổng thanh toán phải là số nguyên đồng.", loi.getReason());
        }
        verify(khoDonHang, never()).taoDonHang(any(), any(), any(), any(), any(), any());
    }

    @Test
    void donOnlineCoVeTraTienVaComboMienPhiVanDuocPhep() {
        when(danhMucDatVe.timCombo(1L)).thenReturn(
            new KhoDanhMucDatVe.MonAn(1, "Combo", BigDecimal.ZERO, "HOAT_DONG")
        );
        var donHang = dichVu.taoDonHang(taoYeuCau(List.of(1L)), "customer@example.com");
        assertEquals(0, donHang.tongTien().compareTo(new BigDecimal("80000")));
        verify(khoDonHang).themBapNuoc(5L, null, 1L, "Combo", 1, BigDecimal.ZERO);
    }

    @Test
    void thanhVienTaiQuayDuocGiamGiaVaLuuDungChuDon() {
        var goc = taoYeuCau(List.of(1L));
        var yeuCau = new YeuCauTaoDon(goc.thuDienTu(), goc.maSuatChieu(),
            goc.dsMaGhe(), goc.dsBapNuoc(), goc.dsCombo(), null, goc.maYeuCau(), 1L);
        when(dichVuNguoiDung.layTaiKhoanHoatDong("staff@example.com")).thenReturn(
            new NguoiDung(2L, "staff@example.com", "", "NHAN_VIEN", "HOAT_DONG"));
        when(dichVuNguoiDung.timThanhVienTaiQuay(goc.thuDienTu())).thenReturn(
            new NguoiDung(1L, goc.thuDienTu(), "", "KHACH_HANG", "HOAT_DONG"));
        when(khoDonHang.layHangThanhVien(1L)).thenReturn(new KhoDonHang.HangThanhVien(
            "SILVER", "Bạc", new BigDecimal("1000000"), new BigDecimal("1000000"),
            new BigDecimal("3"), new BigDecimal("50000")));
        var xem = dichVu.xemTruocThanhVienTaiQuay(goc, "staff@example.com");
        assertEquals("1", xem.maThanhVien());
        assertEquals("Bạc", xem.tenHang());
        assertEquals(0, new BigDecimal("4170").compareTo(xem.baoGia().tienGiam()));
        var don = dichVu.taoDonTaiQuay(yeuCau, "staff@example.com");
        assertEquals(1L, don.maNguoiDung());
        assertEquals(0, new BigDecimal("134830").compareTo(don.tongTien()));
        verify(khoDonHang).luuNguonTaoDon(5L, "TAI_QUAY", 2L);
        verify(khoDonHang).luuUuDai(eq(5L), isNull(), any(BigDecimal.class), eq("SILVER"));
        assertNotEquals(DichVuDonHang.dauVanTayYeuCau(goc), DichVuDonHang.dauVanTayYeuCau(yeuCau));
        kiemTraMaTrangThai(400, yeuCau);
        var sai = new YeuCauTaoDon(goc.thuDienTu(), goc.maSuatChieu(), goc.dsMaGhe(),
            goc.dsBapNuoc(), goc.dsCombo(), null, "khac", 99L);
        assertEquals(409, assertThrows(ResponseStatusException.class,
            () -> dichVu.taoDonTaiQuay(sai, "staff@example.com")).getStatusCode().value());
    }

    private YeuCauTaoDon taoYeuCau(List<Long> dsGhe) {
        return new YeuCauTaoDon(
            "customer@example.com",
            1L,
            dsGhe,
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonCombo(1L, 1))
        , null, java.util.UUID.randomUUID().toString());
    }

    private void kiemTraMaTrangThai(int trangThai, YeuCauTaoDon yeuCau) {
        assertEquals(
            trangThai,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taoDonHang(yeuCau, "customer@example.com")
            )
                .getStatusCode()
                .value()
        );
    }
}

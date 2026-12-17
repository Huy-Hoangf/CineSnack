package com.cinesnack.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.controller.DieuKhienDonKhach;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import com.cinesnack.booking.security.QuyenTruyCapDonKhach;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.booking.service.DichVuHetHanDon;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import com.cinesnack.common.controller.XuLyNgoaiLeApi;
import com.cinesnack.invoice.entity.HoaDon;
import com.cinesnack.invoice.repository.KhoHoaDon;
import com.cinesnack.invoice.service.DichVuHoaDon;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DieuKhienDonKhachKiemThu {

    private final KhoDonHang khoDonHang = mock(KhoDonHang.class);
    private final KhoDanhMucDatVe danhMuc = mock(KhoDanhMucDatVe.class);
    private final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    private final KhoHoaDon cacHoaDon = mock(KhoHoaDon.class);
    private final QuyenTruyCapDonKhach access = new QuyenTruyCapDonKhach();
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-15T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final LocalDateTime hienTai = LocalDateTime.now(dongHo);
    private MockMvc mvc;
    private final String yeuCau = """
    {"requestId":"create-test","email":"guest@example.com","showTimeId":null,"seatIds":[],
     "snacks":[],"combos":[{"comboId":1,"quantity":2}]}
    """;

    @BeforeEach
    void chuanBi() {
        var dichVu = new DichVuDonHang(
            khoDonHang,
            danhMuc,
            dichVuNguoiDung,
            dongHo,
            mock(com.cinesnack.discount.KhoUuDai.class)
        );
        mvc = MockMvcBuilders.standaloneSetup(
            new DieuKhienDonKhach(
                dichVu,
                new DichVuHoaDon(cacHoaDon, dichVu),
                mock(DichVuHetHanDon.class),
                access,
                new DichVuTokenDonKhach(
                    "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                    dongHo,
                    khoDonHang
                )
            )
        )
            .setControllerAdvice(new XuLyNgoaiLeApi())
            .build();
        when(danhMuc.timCombo(1)).thenReturn(
            new KhoDanhMucDatVe.MonAn(1, "Combo", new BigDecimal("59000"), "HOAT_DONG")
        );
        when(
            khoDonHang.taoDonHang(isNull(), anyString(), anyString(), any(), any(), any())
        ).thenReturn(7L);
        when(khoDonHang.timTheoMa("DHGUEST")).thenReturn(donHang(null, "CHO_THANH_TOAN"));
        when(khoDonHang.timVaKhoa("DHGUEST")).thenReturn(donHang(null, "CHO_THANH_TOAN"));
        when(khoDonHang.layVe(7)).thenReturn(List.of());
        when(khoDonHang.layBapNuoc(7)).thenReturn(List.of());
    }

    @Test
    void khachTaoDonVaChiSoHuuTrongPhien() throws Exception {
        var session = new MockHttpSession();
        mvc.perform(
            post("/api/guest/orders")
                .session(session)
                .contentType("application/json")
                .content(yeuCau)
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.userId").doesNotExist())
            .andExpect(jsonPath("$.total").value(118000))
            .andExpect(jsonPath("$.email").value("guest@example.com"));
        assertEquals(1, access.layMaDon(session).size());
        verify(khoDonHang).taoDonHang(
            isNull(),
            anyString(),
            eq("guest@example.com"),
            eq(new BigDecimal("118000")),
            eq(hienTai.plusMinutes(15)),
            eq(hienTai)
        );
        verifyNoInteractions(dichVuNguoiDung);
    }

    @Test
    void requestIdChiKhoiPhucDonTrongDungPhamViPhien() throws Exception {
        var session = new MockHttpSession();
        String noiDung = yeuCau.replace("create-test", "retry-guest");
        var dto = new com.cinesnack.booking.dto.YeuCauTaoDon(
            "guest@example.com",
            null,
            List.of(),
            List.of(),
            List.of(new com.cinesnack.booking.dto.YeuCauTaoDon.LuaChonCombo(1L, 2)),
            null,
            "retry-guest"
        );
        String phamVi = "KHACH_VANG:" + DichVuDonHang.bamSha256(session.getId());
        when(khoDonHang.timYeuCauDaKhoa(phamVi, "retry-guest")).thenReturn(
            new KhoDonHang.YeuCauDaTao(donHang(null, "HUY"), DichVuDonHang.dauVanTayYeuCau(dto))
        );
        mvc.perform(
            post("/api/guest/orders")
                .session(session)
                .contentType("application/json")
                .content(noiDung)
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("DHGUEST"))
            .andExpect(jsonPath("$.status").value("HUY"));
        assertTrue(access.layMaDon(session).contains("DHGUEST"));
        verify(khoDonHang, never()).taoDonHang(
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
        mvc.perform(
            post("/api/guest/orders")
                .session(new MockHttpSession())
                .contentType("application/json")
                .content(noiDung)
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.not("DHGUEST")));
        verify(khoDonHang, times(1)).taoDonHang(
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void thuDienTuKhachBatBuocVaDuocKiemTraTruocKhiTaoDon() throws Exception {
        for (String thuDienTu : List.of("", "not-an-email")) {
            mvc.perform(
                post("/api/guest/orders")
                    .contentType("application/json")
                    .content(yeuCau.replace("guest@example.com", thuDienTu))
            ).andExpect(status().isBadRequest());
        }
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
    void veKhachDungGiaDanhMucVaQuyTacKhoaGhe() throws Exception {
        when(danhMuc.timVaKhoaSuatChieu(3)).thenReturn(
            new KhoDanhMucDatVe.SuatChieu(
                3,
                2,
                new BigDecimal("75000"),
                hienTai.plusHours(1),
                "SAP_CHIEU"
            )
        );
        when(danhMuc.timGhe(4)).thenReturn(new KhoDanhMucDatVe.Ghe(4, 2, "HOAT_DONG"));
        String withTicket = yeuCau.replace(
            "\"showTimeId\":null,\"seatIds\":[]",
            "\"showTimeId\":3,\"seatIds\":[4]"
        );
        mvc.perform(
            post("/api/guest/orders")
                .session(new MockHttpSession())
                .contentType("application/json")
                .content(withTicket)
        )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.total").value(193000));
        verify(khoDonHang).themVe(7, 3, 4, new BigDecimal("75000"));
        when(khoDonHang.gheDaDuocDat(3, 4)).thenReturn(true);
        mvc.perform(
            post("/api/guest/orders")
                .session(new MockHttpSession())
                .contentType("application/json")
                .content(withTicket)
        ).andExpect(status().isConflict());
    }

    @Test
    void phienKhacKhongDuocDocHuyDonHayXemHoaDonDuCungThuDienTu() throws Exception {
        var owner = ownedSession();
        mvc.perform(get("/api/guest/orders/DHGUEST").session(owner)).andExpect(status().isOk());
        var stranger = new MockHttpSession();
        mvc.perform(
            get("/api/guest/orders/DHGUEST").session(stranger).param("email", "guest@example.com")
        ).andExpect(status().isForbidden());
        mvc.perform(post("/api/guest/orders/DHGUEST/cancel").session(stranger)).andExpect(
            status().isForbidden()
        );
        mvc.perform(get("/api/guest/orders/DHGUEST/invoices").session(stranger)).andExpect(
            status().isForbidden()
        );
        verify(khoDonHang, never()).timVaKhoa(anyString());
        verifyNoInteractions(cacHoaDon);
    }

    @Test
    void danhSachKhachKhongLoDonCuaKhachKhacHayNguoiDung() throws Exception {
        var owner = ownedSession();
        when(khoDonHang.layDanhSachKhach(anySet(), eq(0), eq(20))).thenAnswer(invocation ->
            invocation.<java.util.Set<String>>getArgument(0).contains("DHGUEST")
                ? List.of(donHang(null, "CHO_THANH_TOAN"))
                : List.of()
        );
        mvc.perform(get("/api/guest/orders").session(owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].code").value("DHGUEST"));
        mvc.perform(get("/api/guest/orders").session(new MockHttpSession()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        when(khoDonHang.timTheoMa("DHGUEST")).thenReturn(donHang(12L, "CHO_THANH_TOAN"));
        mvc.perform(get("/api/guest/orders/DHGUEST").session(owner)).andExpect(
            status().isForbidden()
        );
        mvc.perform(get("/api/guest/orders/DHGUEST/invoices").session(owner)).andExpect(
            status().isForbidden()
        );
        when(khoDonHang.timVaKhoa("DHGUEST")).thenReturn(donHang(12L, "CHO_THANH_TOAN"));
        mvc.perform(post("/api/guest/orders/DHGUEST/cancel").session(owner)).andExpect(
            status().isForbidden()
        );
    }

    @Test
    void chuDonDuocHuyDonChoNhungKhongDuocHuyDonDaThanhToan() throws Exception {
        var owner = ownedSession();
        when(khoDonHang.doiTrangThai(7, "CHO_THANH_TOAN", "HUY")).thenReturn(1);
        mvc.perform(post("/api/guest/orders/DHGUEST/cancel").session(owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("HUY"));
        verify(khoDonHang).dongChiTiet(7, "HUY");
        when(khoDonHang.timVaKhoa("DHGUEST")).thenReturn(donHang(null, "DA_THANH_TOAN"));
        mvc.perform(post("/api/guest/orders/DHGUEST/cancel").session(owner)).andExpect(
            status().isConflict()
        );
    }

    @Test
    void chuDonDuocDocHoaDonSauKhiNhanVienThuTien() throws Exception {
        when(khoDonHang.timTheoMa("DHGUEST")).thenReturn(donHang(null, "DA_THANH_TOAN"));
        when(cacHoaDon.timTheoDonHang(7)).thenReturn(
            List.of(
                new HoaDon(
                    8,
                    7,
                    "HDB01",
                    "BONG_NUOC",
                    "guest@example.com",
                    new BigDecimal("118000"),
                    hienTai,
                    List.of()
                )
            )
        );
        mvc.perform(get("/api/guest/orders/DHGUEST/invoices").session(ownedSession()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("HDB01"));
    }

    @Test
    void khachDaTraTienDocDuocTuPhienKhacBangTokenKyNhungKhongDuocHuy() throws Exception {
        DonHang daThanhToan = donHang(null, "DA_THANH_TOAN");
        when(khoDonHang.timTheoMa("DHGUEST")).thenReturn(daThanhToan);
        String token = new DichVuTokenDonKhach(
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
            dongHo
        ).tao(daThanhToan);
        mvc.perform(
            get("/api/guest/orders/DHGUEST")
                .session(new MockHttpSession())
                .header("X-Guest-Access-Token", token)
        ).andExpect(status().isOk());
        when(cacHoaDon.timTheoDonHang(7)).thenReturn(
            List.of(
                new HoaDon(
                    8,
                    7,
                    "HDB01",
                    "BONG_NUOC",
                    "guest@example.com",
                    new BigDecimal("118000"),
                    hienTai,
                    List.of()
                )
            )
        );
        mvc.perform(
            get("/api/guest/orders/DHGUEST/invoices")
                .session(new MockHttpSession())
                .header("X-Guest-Access-Token", token)
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("HDB01"));
        mvc.perform(
            get("/api/guest/orders/DHGUEST")
                .session(new MockHttpSession())
                .header("X-Guest-Access-Token", token + "x")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/guest/orders/DHGUEST/cancel")
                .session(new MockHttpSession())
                .header("X-Guest-Access-Token", token)
        ).andExpect(status().isForbidden());
    }

    private MockHttpSession ownedSession() {
        var session = new MockHttpSession();
        access.ghiNhanDonDaTao(session, donHang(null, "CHO_THANH_TOAN"));
        return session;
    }

    private DonHang donHang(Long maNguoiDung, String trangThai) {
        return new DonHang(
            7,
            maNguoiDung,
            "DHGUEST",
            "guest@example.com",
            new BigDecimal("118000"),
            trangThai,
            hienTai.plusMinutes(15),
            hienTai
        );
    }
}

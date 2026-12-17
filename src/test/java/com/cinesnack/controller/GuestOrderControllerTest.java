package com.cinesnack.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.controller.GuestOrderController;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderAccess;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.booking.service.OrderExpiryService;
import com.cinesnack.booking.service.OrderService;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import com.cinesnack.common.controller.ApiExceptionHandler;
import com.cinesnack.invoice.entity.Invoice;
import com.cinesnack.invoice.repository.InvoiceRepository;
import com.cinesnack.invoice.service.InvoiceService;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class GuestOrderControllerTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final BookingCatalogRepository catalog = mock(
        BookingCatalogRepository.class
    );
    private final UserService dichVuNguoiDung = mock(UserService.class);
    private final InvoiceRepository invoices = mock(InvoiceRepository.class);
    private final GuestOrderAccess access = new GuestOrderAccess();
    private final Clock dongHo = Clock.fixed(
        Instant.parse("2026-10-15T03:00:00Z"),
        ZoneId.of("Asia/Ho_Chi_Minh")
    );
    private final LocalDateTime now = LocalDateTime.now(dongHo);
    private MockMvc mvc;
    private final String yeuCau = """
    {"requestId":"create-test","email":"guest@example.com","showTimeId":null,"seatIds":[],
     "snacks":[],"combos":[{"comboId":1,"quantity":2}]}
    """;

    @BeforeEach
    void chuanBi() {
        var dichVu = new OrderService(orders, catalog, dichVuNguoiDung, dongHo, mock(com.cinesnack.discount.DiscountRepository.class));
        mvc = MockMvcBuilders.standaloneSetup(
            new GuestOrderController(
                dichVu,
                new InvoiceService(invoices, dichVu),
                mock(OrderExpiryService.class),
                access,
                new GuestOrderTokenService(
                    "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                    dongHo,
                    orders
                )
            )
        )
            .setControllerAdvice(new ApiExceptionHandler())
            .build();
        when(catalog.timCombo(1)).thenReturn(
            new BookingCatalogRepository.Food(
                1,
                "Combo",
                new BigDecimal("59000"),
                "HOAT_DONG"
            )
        );
        when(
            orders.taoDonHang(
                isNull(),
                anyString(),
                anyString(),
                any(),
                any(),
                any()
            )
        ).thenReturn(7L);
        when(orders.timTheoMa("DHGUEST")).thenReturn(
            order(null, "CHO_THANH_TOAN")
        );
        when(orders.timVaKhoa("DHGUEST")).thenReturn(
            order(null, "CHO_THANH_TOAN")
        );
        when(orders.layVe(7)).thenReturn(List.of());
        when(orders.layBapNuoc(7)).thenReturn(List.of());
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
        verify(orders).taoDonHang(
            isNull(),
            anyString(),
            eq("guest@example.com"),
            eq(new BigDecimal("118000")),
            eq(now.plusMinutes(15)),
            eq(now)
        );
        verifyNoInteractions(dichVuNguoiDung);
    }

    @Test
    void requestIdChiKhoiPhucDonTrongDungPhamViPhien() throws Exception {
        var session = new MockHttpSession();
        String noiDung = yeuCau.replace("create-test", "retry-guest");
        var dto = new com.cinesnack.booking.dto.CreateOrderRequest("guest@example.com",null,List.of(),
            List.of(),List.of(new com.cinesnack.booking.dto.CreateOrderRequest.ComboChoice(1L,2)),null,"retry-guest");
        String phamVi = "KHACH_VANG:" + OrderService.bamSha256(session.getId());
        when(orders.timYeuCauDaKhoa(phamVi,"retry-guest")).thenReturn(
            new OrderRepository.YeuCauDaTao(order(null,"HUY"),OrderService.dauVanTayYeuCau(dto)));
        mvc.perform(post("/api/guest/orders").session(session).contentType("application/json").content(noiDung))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value("DHGUEST"))
            .andExpect(jsonPath("$.status").value("HUY"));
        assertTrue(access.layMaDon(session).contains("DHGUEST"));
        verify(orders,never()).taoDonHang(any(),anyString(),anyString(),any(),any(),any());
        mvc.perform(post("/api/guest/orders").session(new MockHttpSession()).contentType("application/json").content(noiDung))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value(org.hamcrest.Matchers.not("DHGUEST")));
        verify(orders,times(1)).taoDonHang(any(),anyString(),anyString(),any(),any(),any());
    }

    @Test
    void thuDienTuKhachBatBuocVaDuocKiemTraTruocKhiTaoDon()
        throws Exception {
        for (String email : List.of("", "not-an-email")) {
            mvc.perform(
                post("/api/guest/orders")
                    .contentType("application/json")
                    .content(yeuCau.replace("guest@example.com", email))
            ).andExpect(status().isBadRequest());
        }
        verify(orders, never()).taoDonHang(
            any(),
            anyString(),
            anyString(),
            any(),
            any(),
            any()
        );
    }

    @Test
    void veKhachDungGiaDanhMucVaQuyTacKhoaGhe()
        throws Exception {
        when(catalog.timVaKhoaSuatChieu(3)).thenReturn(
            new BookingCatalogRepository.Show(
                3,
                2,
                new BigDecimal("75000"),
                now.plusHours(1),
                "SAP_CHIEU"
            )
        );
        when(catalog.timGhe(4)).thenReturn(
            new BookingCatalogRepository.Seat(4, 2, "HOAT_DONG")
        );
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
        verify(orders).themVe(7, 3, 4, new BigDecimal("75000"));
        when(orders.gheDaDuocDat(3, 4)).thenReturn(true);
        mvc.perform(
            post("/api/guest/orders")
                .session(new MockHttpSession())
                .contentType("application/json")
                .content(withTicket)
        ).andExpect(status().isConflict());
    }

    @Test
    void phienKhacKhongDuocDocHuyDonHayXemHoaDonDuCungThuDienTu()
        throws Exception {
        var owner = ownedSession();
        mvc.perform(get("/api/guest/orders/DHGUEST").session(owner)).andExpect(
            status().isOk()
        );
        var stranger = new MockHttpSession();
        mvc.perform(
            get("/api/guest/orders/DHGUEST")
                .session(stranger)
                .param("email", "guest@example.com")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/guest/orders/DHGUEST/cancel").session(stranger)
        ).andExpect(status().isForbidden());
        mvc.perform(
            get("/api/guest/orders/DHGUEST/invoices").session(stranger)
        ).andExpect(status().isForbidden());
        verify(orders, never()).timVaKhoa(anyString());
        verifyNoInteractions(invoices);
    }

    @Test
    void danhSachKhachKhongLoDonCuaKhachKhacHayNguoiDung() throws Exception {
        var owner = ownedSession();
        when(orders.layDanhSachKhach(anySet(), eq(0), eq(20))).thenAnswer(
            invocation ->
                invocation
                    .<java.util.Set<String>>getArgument(0)
                    .contains("DHGUEST")
                    ? List.of(order(null, "CHO_THANH_TOAN"))
                    : List.of()
        );
        mvc.perform(get("/api/guest/orders").session(owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].code").value("DHGUEST"));
        mvc.perform(get("/api/guest/orders").session(new MockHttpSession()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        when(orders.timTheoMa("DHGUEST")).thenReturn(
            order(12L, "CHO_THANH_TOAN")
        );
        mvc.perform(get("/api/guest/orders/DHGUEST").session(owner)).andExpect(
            status().isForbidden()
        );
        mvc.perform(
            get("/api/guest/orders/DHGUEST/invoices").session(owner)
        ).andExpect(status().isForbidden());
        when(orders.timVaKhoa("DHGUEST")).thenReturn(
            order(12L, "CHO_THANH_TOAN")
        );
        mvc.perform(
            post("/api/guest/orders/DHGUEST/cancel").session(owner)
        ).andExpect(status().isForbidden());
    }

    @Test
    void chuDonDuocHuyDonChoNhungKhongDuocHuyDonDaThanhToan() throws Exception {
        var owner = ownedSession();
        when(orders.doiTrangThai(7, "CHO_THANH_TOAN", "HUY")).thenReturn(1);
        mvc.perform(post("/api/guest/orders/DHGUEST/cancel").session(owner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("HUY"));
        verify(orders).dongChiTiet(7, "HUY");
        when(orders.timVaKhoa("DHGUEST")).thenReturn(
            order(null, "DA_THANH_TOAN")
        );
        mvc.perform(
            post("/api/guest/orders/DHGUEST/cancel").session(owner)
        ).andExpect(status().isConflict());
    }

    @Test
    void chuDonDuocDocHoaDonSauKhiNhanVienThuTien() throws Exception {
        when(orders.timTheoMa("DHGUEST")).thenReturn(
            order(null, "DA_THANH_TOAN")
        );
        when(invoices.timTheoDonHang(7)).thenReturn(
            List.of(
                new Invoice(
                    8,
                    7,
                    "HDB01",
                    "BONG_NUOC",
                    "guest@example.com",
                    new BigDecimal("118000"),
                    now,
                    List.of()
                )
            )
        );
        mvc.perform(
            get("/api/guest/orders/DHGUEST/invoices").session(ownedSession())
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("HDB01"));
    }

    @Test
    void khachDaTraTienDocDuocTuPhienKhacBangTokenKyNhungKhongDuocHuy()
        throws Exception {
        Order paid = order(null, "DA_THANH_TOAN");
        when(orders.timTheoMa("DHGUEST")).thenReturn(paid);
        String token = new GuestOrderTokenService(
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
            dongHo
        ).tao(paid);
        mvc.perform(
            get("/api/guest/orders/DHGUEST")
                .session(new MockHttpSession())
                .header("X-Guest-Access-Token", token)
        ).andExpect(status().isOk());
        when(invoices.timTheoDonHang(7)).thenReturn(
            List.of(
                new Invoice(
                    8,
                    7,
                    "HDB01",
                    "BONG_NUOC",
                    "guest@example.com",
                    new BigDecimal("118000"),
                    now,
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
        access.ghiNhanDonDaTao(session, order(null, "CHO_THANH_TOAN"));
        return session;
    }

    private Order order(Long userId, String status) {
        return new Order(
            7,
            userId,
            "DHGUEST",
            "guest@example.com",
            new BigDecimal("118000"),
            status,
            now.plusMinutes(15),
            now
        );
    }
}

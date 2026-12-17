package com.cinesnack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.cinesnack.account.config.ApiSecurityConfig;
import com.cinesnack.account.entity.User;
import com.cinesnack.account.repository.UserRepository;
import com.cinesnack.booking.controller.AdminOrderController;
import com.cinesnack.booking.controller.GuestOrderController;
import com.cinesnack.booking.controller.OrderController;
import com.cinesnack.booking.service.OrderExpiryService;
import com.cinesnack.booking.service.OrderService;
import com.cinesnack.catalog.controller.AdminCatalogController;
import com.cinesnack.catalog.controller.CatalogController;
import com.cinesnack.catalog.controller.MoviePosterController;
import com.cinesnack.catalog.service.AdminCatalogService;
import com.cinesnack.catalog.service.CatalogService;
import com.cinesnack.catalog.service.MoviePosterService;
import com.cinesnack.common.controller.ApiExceptionHandler;
import com.cinesnack.common.controller.CsrfController;
import com.cinesnack.invoice.controller.InvoiceController;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.controller.PaymentController;
import com.cinesnack.payment.controller.SepayWebhookController;
import com.cinesnack.payment.service.PaymentService;
import com.cinesnack.payment.service.SepayWebhookService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

@SpringJUnitConfig(ApiSecurityTest.Config.class)
@WebAppConfiguration
class ApiSecurityTest {

    private static final String SEPAY_TEST_SECRET = "CineSnack-test-only";
    private static final Instant SEPAY_TEST_TIME = Instant.parse("2026-11-26T09:00:00Z");

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({
        ApiSecurityConfig.class,
        com.cinesnack.payment.controller.SepayReviewController.class,
        OrderController.class,
        PaymentController.class,
        com.cinesnack.payment.controller.DieuKhienChungTuGiaoDich.class,
        SepayWebhookController.class,
        InvoiceController.class,
        CsrfController.class,
        CatalogController.class,
        AdminCatalogController.class,
        MoviePosterController.class,
        AdminOrderController.class,
        GuestOrderController.class,
        ApiExceptionHandler.class,
        com.cinesnack.catalog.controller.TheaterPolicyController.class,
    })
    static class Config {
        @Bean com.cinesnack.payment.service.DichVuChungTuGiaoDich dichVuChungTu() {
            return mock(com.cinesnack.payment.service.DichVuChungTuGiaoDich.class);
        }
        @Bean com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan dichVuXacMinh() {
            return mock(com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan.class);
        }

        @Bean com.cinesnack.payment.service.SepayReviewService doiSoat() {
            return mock(com.cinesnack.payment.service.SepayReviewService.class);
        }

        @Bean
        com.cinesnack.catalog.service.TheaterPolicyService theaterPolicyService() {
            return mock(com.cinesnack.catalog.service.TheaterPolicyService.class);
        }

        @Bean
        MoviePosterService moviePosterService() {
            return mock(MoviePosterService.class);
        }

        @Bean
        UserRepository khoNguoiDung() {
            return mock(UserRepository.class);
        }

        @Bean
        OrderService dichVuDonHang() {
            return mock(OrderService.class);
        }

        @Bean
        PaymentService dichVuThanhToan() {
            return mock(PaymentService.class);
        }

        @Bean
        SepayWebhookService sepayWebhook(PaymentService payments) {
            return new SepayWebhookService(payments, new ObjectMapper(),
                Clock.fixed(SEPAY_TEST_TIME, ZoneOffset.UTC), SEPAY_TEST_SECRET, "0000000001");
        }

        @Bean
        InvoiceService dichVuHoaDon() {
            return mock(InvoiceService.class);
        }

        @Bean
        AdminCatalogService quanLyDanhMuc() {
            return mock(AdminCatalogService.class);
        }

        @Bean
        com.cinesnack.booking.security.GuestOrderAccess quyenKhach() {
            return new com.cinesnack.booking.security.GuestOrderAccess();
        }

        @Bean
        com.cinesnack.booking.security.GuestOrderTokenService guestOrderTokens() {
            return mock(
                com.cinesnack.booking.security.GuestOrderTokenService.class
            );
        }

        @Bean
        CatalogService danhMuc() {
            return mock(CatalogService.class);
        }

        @Bean
        OrderExpiryService dichVuDonHetHan() {
            return mock(OrderExpiryService.class);
        }

        @Bean
        static org.springframework.validation.beanvalidation.MethodValidationPostProcessor kiemTraThamSoHam() {
            return new org.springframework.validation.beanvalidation.MethodValidationPostProcessor();
        }
    }

    @Test void doiSoatChiQuanTriVaCanCsrf() throws Exception {
        kiemThuHttp.perform(get("/api/admin/sepay-review")).andExpect(status().isUnauthorized());
        kiemThuHttp.perform(get("/api/admin/sepay-review").with(user("customer").roles("KHACH_HANG"))).andExpect(status().isForbidden());
        kiemThuHttp.perform(get("/api/admin/sepay-review").with(user("staff").roles("NHAN_VIEN"))).andExpect(status().isForbidden());
        kiemThuHttp.perform(get("/api/admin/sepay-review").with(user("admin").roles("QUAN_TRI"))).andExpect(status().isOk());
        kiemThuHttp.perform(post("/api/admin/sepay-review/1").with(user("admin").roles("QUAN_TRI"))
            .contentType("application/json").content("{}")).andExpect(status().isForbidden());
    }

    @Autowired
    WebApplicationContext nguCanh;

    @Autowired
    PaymentService dichVuThanhToan;

    @Autowired
    OrderService dichVuDonHang;

    @Autowired
    UserRepository khoNguoiDung;

    @Autowired
    PasswordEncoder boMaHoa;

    private MockMvc kiemThuHttp;

    @Test
    void sePayChapNhanKiemTraKetNoiCoChuKyMaKhongXacNhanThanhToan() throws Exception {
        long timestamp = SEPAY_TEST_TIME.getEpochSecond();
        byte[] body = new String(sepayBody("DH" + "a".repeat(28), "0000000001", "in"),
            StandardCharsets.UTF_8).replace("\"id\":42", "\"id\":0").getBytes(StandardCharsets.UTF_8);
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON)
            .header("X-SePay-Timestamp", timestamp)
            .header("X-SePay-Signature", kySePay(timestamp, body))
            .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void sePayChapNhanWebhookCoChuKyKhongCanPhienHayCsrf() throws Exception {
        String ma = "DH" + "a".repeat(28);
        byte[] body = sepayBody(ma.toUpperCase(java.util.Locale.ROOT), "0000000001", "in");
        long timestamp = SEPAY_TEST_TIME.getEpochSecond();
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON)
            .header("X-SePay-Timestamp", timestamp)
            .header("X-SePay-Signature", kySePay(timestamp, body))
            .content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
        verify(dichVuThanhToan).xacNhanSePay(ma, 42L, new BigDecimal("150000"));
    }

    @Test
    void sePayTuChoiChuKySaiVaChuKyHetHan() throws Exception {
        long timestamp = SEPAY_TEST_TIME.getEpochSecond();
        String ma = "DH" + "a".repeat(28);
        byte[] body = sepayBody(ma, "0000000001", "in");
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON)
            .header("X-SePay-Timestamp", timestamp)
            .header("X-SePay-Signature", kySePay(timestamp, sepayBody(ma, "0000000002", "in")))
            .content(body))
            .andExpect(status().isUnauthorized());
        long stale = timestamp - 301;
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON)
            .header("X-SePay-Timestamp", stale)
            .header("X-SePay-Signature", kySePay(stale, body))
            .content(body))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void sePayBoQuaTienRaVaGhiNhanSaiTaiKhoan() throws Exception {
        String ma = "DH" + "a".repeat(28);
        long timestamp = SEPAY_TEST_TIME.getEpochSecond();
        for (byte[] body : new byte[][] {
            sepayBody(ma, "0000000002", "in"), sepayBody(ma, "0000000001", "out")
        }) {
            kiemThuHttp.perform(post("/api/webhooks/sepay")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-SePay-Timestamp", timestamp)
                .header("X-SePay-Signature", kySePay(timestamp, body))
                .content(body))
                .andExpect(status().isOk());
        }
        verify(dichVuThanhToan).ghiNhanSePayBatThuong(ma, 42L, new BigDecimal("150000"), "SAI_TAI_KHOAN");
        verify(dichVuThanhToan, never()).xacNhanSePay(anyString(), anyLong(), any());
    }

    private byte[] sepayBody(String ma, String taiKhoan, String loai) {
        return """
            {"id":42,"code":"%s","accountNumber":"%s","transferType":"%s","transferAmount":150000}
            """.formatted(ma, taiKhoan, loai).getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void chiAdminDuocXacMinhVaDocChungTu() throws Exception {
        String ma="123e4567-e89b-12d3-a456-426614174000";
        for (String vaiTro : java.util.List.of("KHACH_HANG","NHAN_VIEN")) {
            kiemThuHttp.perform(get("/api/admin/payment-evidence/"+ma).with(user("test").roles(vaiTro)))
                .andExpect(status().isForbidden());
            kiemThuHttp.perform(post("/api/orders/DH01/payments/transfer").with(user("test").roles(vaiTro)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"transactionCode\":\"BANK123\",\"amountReceived\":100000}"))
                .andExpect(status().isForbidden());
        }
        kiemThuHttp.perform(post("/api/orders/DH01/payments/transfer").with(user("admin").roles("QUAN_TRI"))
            .contentType(MediaType.APPLICATION_JSON).content("{}")) .andExpect(status().isForbidden());
        kiemThuHttp.perform(post("/api/orders/DH01/payments/transfer").with(user("admin").roles("QUAN_TRI")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"transactionCode\":\"BANK123\",\"amountReceived\":100000}"))
            .andExpect(status().isBadRequest());
        kiemThuHttp.perform(get("/api/admin/sepay-review/123").with(user("staff").roles("NHAN_VIEN")))
            .andExpect(status().isForbidden());
        kiemThuHttp.perform(get("/api/admin/sepay-review/123").with(user("admin").roles("QUAN_TRI")))
            .andExpect(status().isOk());
    }

    @Test
    void sePayNhanDienMaDayDuTuNoiDungKhiMaRong() throws Exception {
        String ma = "DH" + "a".repeat(28);
        long timestamp = SEPAY_TEST_TIME.getEpochSecond();
        byte[] body = """
            {"id":43,"code":null,"content":"MB %s chuyen tien","accountNumber":"0000000001","transferType":"in","transferAmount":150000}
            """.formatted(ma).getBytes(StandardCharsets.UTF_8);
        kiemThuHttp.perform(post("/api/webhooks/sepay")
            .contentType(MediaType.APPLICATION_JSON)
            .header("X-SePay-Timestamp", timestamp)
            .header("X-SePay-Signature", kySePay(timestamp, body))
            .content(body))
            .andExpect(status().isOk());
        verify(dichVuThanhToan).xacNhanSePay(ma, 43L, new BigDecimal("150000"));
    }

    private String kySePay(long timestamp, byte[] body) throws Exception {
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(SEPAY_TEST_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        hmac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
        return "sha256=" + HexFormat.of().formatHex(hmac.doFinal(body));
    }

    @Test
    void nhanVienBiChuyenKhoiTrangChuCongKhaiConKhachDuocVao() throws Exception {
        for (String path : new String[] {"/", "/index.html", "/html/index.html"}) {
            for (String role : new String[] {"QUAN_TRI", "NHAN_VIEN"}) {
                kiemThuHttp.perform(get(path).with(user("worker").roles(role)))
                    .andExpect(status().isFound()).andExpect(redirectedUrl("/html/admin.html"));
            }
            // This test context has no static homepage; 404 means security passed it through.
            kiemThuHttp.perform(get(path)).andExpect(status().isNotFound());
            for (String role : new String[] {"KHACH_HANG"}) {
                kiemThuHttp.perform(get(path).with(user("other").roles(role)))
                    .andExpect(status().isNotFound());
            }
        }
    }

    @Test
    void nhanVienKhongDuocTaoDonOnlineHoacDonKhach() throws Exception {
        String body = "{\"requestId\":\"checkout-test\",\"email\":\"buyer@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        for (String role : new String[] {"NHAN_VIEN", "QUAN_TRI"}) {
            for (String path : new String[] {"/api/orders", "/api/guest/orders"}) {
                kiemThuHttp.perform(post(path).with(user("worker").roles(role)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
            }
        }
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void duongDanChinhSachKiemTraDuLieuQuyenQuanTriVaCsrf() throws Exception {
        var policyService = nguCanh.getBean(com.cinesnack.catalog.service.TheaterPolicyService.class);
        reset(policyService);
        String valid = "{\"weekdayRegular\":70000,\"weekdayVip\":90000,\"weekendRegular\":100000,\"weekendVip\":130000}";
        for (String role : new String[] {"NHAN_VIEN", "KHACH_HANG"}) {
            kiemThuHttp.perform(get("/api/admin/theater-policy").with(user("user").roles(role))).andExpect(status().isForbidden());
            kiemThuHttp.perform(put("/api/admin/rooms/1/pricing").with(user("user").roles(role)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(valid)).andExpect(status().isForbidden());
        }
        kiemThuHttp.perform(put("/api/admin/theater-policy").with(user("admin").roles("QUAN_TRI")).contentType(MediaType.APPLICATION_JSON).content("{\"lateCheckInMinutes\":15}")).andExpect(status().isForbidden());
        for (String invalid : new String[] {valid.replace("70000", "0.5"), valid.replace("90000", "1"), valid.replace("70000", "-1"), valid.replace("70000", "10000000000")}) {
            kiemThuHttp.perform(put("/api/admin/rooms/1/pricing").with(user("admin").roles("QUAN_TRI")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(invalid)).andExpect(status().isBadRequest());
        }
        for (String invalid : new String[] {"-1", "601", "0.5", "600.5"}) {
            kiemThuHttp.perform(put("/api/admin/theater-policy").with(user("admin").roles("QUAN_TRI")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"lateCheckInMinutes\":" + invalid + "}")).andExpect(status().isBadRequest());
        }
        verifyNoInteractions(policyService);
        kiemThuHttp.perform(put("/api/admin/rooms/1/pricing").with(user("admin").roles("QUAN_TRI")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(valid)).andExpect(status().isOk());
        verify(policyService).luuBangGia(eq(1L), any(), eq("admin"));
        kiemThuHttp.perform(put("/api/admin/theater-policy").with(user("admin").roles("QUAN_TRI")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"lateCheckInMinutes\":null}")).andExpect(status().isOk());
        verify(policyService).luuChinhSach(new com.cinesnack.catalog.dto.TheaterPolicy.Settings(null), "admin");
    }

    @Test
    void taiPhimNhieuPhanCanQuanTriVaCsrf() throws Exception {
        var movie = new org.springframework.mock.web.MockMultipartFile(
            "movie",
            "",
            "application/json",
            "{\"name\":\"Phim\",\"genre\":\"Drama\",\"duration\":120,\"ageRating\":\"P\",\"status\":\"SAP_CHIEU\"}".getBytes(
                java.nio.charset.StandardCharsets.UTF_8
            )
        );
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies")
                    .file(movie)
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies")
                    .file(movie)
                    .with(user("admin").roles("QUAN_TRI"))
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies")
                    .file(movie)
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
            )
            .andExpect(status().isCreated());
    }

    @BeforeEach
    void chuanBi() {
        reset(dichVuThanhToan, dichVuDonHang, khoNguoiDung);
        kiemThuHttp =
            org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(
                nguCanh
            )
                .apply(springSecurity())
                .build();
    }

    @Test
    void khachLayDonTheoPhienVaCanCsrfKhiTao() throws Exception {
        kiemThuHttp
            .perform(get("/api/guest/orders"))
            .andExpect(status().isOk());
        String body =
            "{\"requestId\":\"checkout-test\",\"email\":\"guest@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        kiemThuHttp
            .perform(
                post("/api/guest/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )
            .andExpect(status().isForbidden());
        when(dichVuDonHang.taoDonKhach(any(),anyString())).thenReturn(
            new com.cinesnack.booking.entity.Order(
                7L,
                null,
                "DHGUEST",
                "guest@example.com",
                java.math.BigDecimal.TEN,
                "CHO_THANH_TOAN",
                null,
                java.time.LocalDateTime.of(2026, 10, 15, 10, 0)
            )
        );
        kiemThuHttp
            .perform(
                post("/api/guest/orders")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("guest@example.com"));
    }

    @Test
    void chiQuanTriDuocQuanLyPhimVaSuatChieu() throws Exception {
        for (String path : new String[] {
            "/api/admin/movies",
            "/api/admin/showtimes",
            "/api/admin/showtimes/timeline?date=2026-11-09",
            "/api/admin/rooms",
        }) {
            kiemThuHttp
                .perform(get(path).with(user("staff").roles("NHAN_VIEN")))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(get(path).with(user("admin").roles("QUAN_TRI")))
                .andExpect(status().isOk());
        }
        for (String path : new String[] {
            "/api/admin/movies/1",
            "/api/admin/showtimes/1",
        }) {
            kiemThuHttp
                .perform(
                    delete(path)
                        .with(user("staff").roles("NHAN_VIEN"))
                        .with(csrf())
                )
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(
                    delete(path)
                        .with(user("admin").roles("QUAN_TRI"))
                        .with(csrf())
                )
                .andExpect(status().isNoContent());
        }
    }

    @Test
    void chiNhanVienDuocTaoDonTaiQuay() throws Exception {
        String body =
            "{\"requestId\":\"checkout-test\",\"email\":\"guest@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        kiemThuHttp
            .perform(
                post("/api/admin/orders")
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                post("/api/admin/orders")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            )
            .andExpect(status().isCreated());
        verify(dichVuDonHang).taoDonTaiQuay(any(), eq("staff"));
    }

    @Test
    void khachDuocXemDanhMucNhungThamSoSaiBiChan() throws Exception {
        kiemThuHttp
            .perform(get("/api/movies"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
        kiemThuHttp
            .perform(get("/api/movies?size=101"))
            .andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(get("/api/showtimes?movieId=0"))
            .andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(
                get("/api/admin/orders").with(
                    user("customer").roles("KHACH_HANG")
                )
            )
            .andExpect(status().isForbidden());
    }

    @Test
    void khachDuocLayPhimTheoMa() throws Exception {
        kiemThuHttp.perform(get("/api/movies/1")).andExpect(status().isOk());
        kiemThuHttp
            .perform(get("/api/movies/0"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void chuaDangNhapKhongDuocXemDon() throws Exception {
        kiemThuHttp
            .perform(get("/api/orders/DH01"))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void khachKhongThuTienDuCoCsrf() throws Exception {
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("customer").roles("KHACH_HANG"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isForbidden());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void thuTienCanMaCsrf() throws Exception {
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isForbidden());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void nhanVienDuocThuTien() throws Exception {
        var thanhToan = new com.cinesnack.payment.entity.Payment(
            1L,
            1L,
            "TM01",
            "TIEN_MAT",
            new java.math.BigDecimal("229000"),
            "THANH_CONG",
            java.time.LocalDateTime.of(2026, 10, 14, 10, 0)
        );
        when(
            dichVuThanhToan.thanhToanTaiQuay(
                "DH01",
                new java.math.BigDecimal("250000"),
                "staff"
            )
        ).thenReturn(
            new PaymentService.Receipt(
                thanhToan,
                new java.math.BigDecimal("21000")
            )
        );
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.payment.amount").value(229000))
            .andExpect(jsonPath("$.change").value(21000));
        verify(dichVuThanhToan).thanhToanTaiQuay(
            "DH01",
            new java.math.BigDecimal("250000"),
            "staff"
        );
    }

    @Test
    void doiTenTiengVietVanGiuHopDongJson() throws Exception {
        var donHang = new com.cinesnack.booking.entity.Order(
            1L,
            1L,
            "DH01",
            "customer@example.com",
            java.math.BigDecimal.TEN,
            "CHO_THANH_TOAN",
            null,
            java.time.LocalDateTime.of(2026, 10, 14, 10, 0)
        );
        when(dichVuDonHang.layChiTiet("DH01", "customer")).thenReturn(
            new OrderService.Details(
                donHang,
                java.util.List.of(),
                java.util.List.of()
            )
        );
        kiemThuHttp
            .perform(
                get("/api/orders/DH01").with(
                    user("customer").roles("KHACH_HANG")
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.order.code").value("DH01"))
            .andExpect(jsonPath("$.order.total").value(10))
            .andExpect(jsonPath("$.tickets").isArray())
            .andExpect(jsonPath("$.snacks").isArray())
            .andExpect(jsonPath("$.donHang").doesNotExist());
    }

    @Test
    void tuChoiTienLeVaJsonSaiTruocXuLy() throws Exception {
        for (String noiDung : new String[] {
            "{\"amountReceived\":0.5}",
            "{}",
            "not json",
        }) {
            kiemThuHttp
                .perform(
                    post("/api/orders/DH01/payments/cash")
                        .with(user("staff").roles("NHAN_VIEN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noiDung)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        }
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void tuChoiSoLuongVaThuDienTuSai() throws Exception {
        for (String noiDung : new String[] {
            "{\"requestId\":\"checkout-test\",\"email\":\"invalid\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}",
            "{\"requestId\":\"checkout-test\",\"email\":\"user@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":11}]}",
        }) {
            kiemThuHttp
                .perform(
                    post("/api/orders")
                        .with(user("customer").roles("KHACH_HANG"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noiDung)
                )
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void tuChoiKichThuocTrangVaMaDonSai() throws Exception {
        kiemThuHttp
            .perform(
                get("/api/orders?size=101").with(
                    user("customer").roles("KHACH_HANG")
                )
            )
            .andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(
                get("/api/orders/bad-code").with(
                    user("customer").roles("KHACH_HANG")
                )
            )
            .andExpect(status().isBadRequest());
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void xacThucKiemTraMatKhauBcrypt() throws Exception {
        String matKhau = "test-only-password";
        when(khoNguoiDung.timTheoThuDienTu("staff@example.com")).thenReturn(
            new User(
                2,
                "staff@example.com",
                boMaHoa.encode(matKhau),
                "NHAN_VIEN",
                "HOAT_DONG"
            )
        );
        kiemThuHttp
            .perform(
                get("/api/csrf").with(httpBasic("staff@example.com", matKhau))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
        kiemThuHttp
            .perform(
                get("/api/csrf").with(httpBasic("staff@example.com", "wrong"))
            )
            .andExpect(status().isUnauthorized());
    }
}
